/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1.serialize.impl

import com.electronwill.nightconfig.core.AbstractConfig
import com.electronwill.nightconfig.core.Config
import com.electronwill.nightconfig.core.ConfigFormat
import com.electronwill.nightconfig.core.InMemoryFormat
import com.electronwill.nightconfig.core.NullObject
import com.electronwill.nightconfig.core.io.ConfigParser
import com.electronwill.nightconfig.core.io.ConfigWriter
import com.electronwill.nightconfig.json.JsonFormat
import com.electronwill.nightconfig.toml.TomlParser
import com.electronwill.nightconfig.toml.TomlWriter
import com.electronwill.nightconfig.yaml.YamlFormat
import com.electronwill.nightconfig.yaml.YamlParser
import com.electronwill.nightconfig.yaml.YamlWriter
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Tree.tree
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.utils.v1.WrappingUtils
import org.yaml.snakeyaml.DumperOptions

public open class NightConfigSerializer public constructor(
    @JvmField internal val writer: ConfigWriter,
    @JvmField internal val reader: ConfigParser<*>,
    vararg formats: String,
) : FileSerializer<String> {
    private val formats: Array<String> = arrayOf(*formats)

    private val finiteOnly = ".json" in formats

    override fun getExtensions(): Array<String> = formats

    override fun serialize(config: Tree): String {
        val cfg = Config.inMemory()
        write(config, cfg, finiteOnly)
        // NightConfig writers/parsers and SnakeYAML keep per-call state in fields, but saves and loads run on several threads
        synchronized(writer) {
            return writer.writeToString(cfg)
        }
    }

    override fun deserialize(src: String): Tree {
        require(src.isNotEmpty()) { "cannot deserialize empty string" }
        val cfg: Config
        synchronized(reader) {
            cfg = reader.parse(src)
        }
        return read(cfg, tree())
    }

    private class BackedConfig(map: MutableMap<String, Any?>) : AbstractConfig(map) {

        override fun clone(): AbstractConfig = BackedConfig(valueMap())

        override fun createSubConfig(): Config = BackedConfig(HashMap<String, Any?>())

        override fun configFormat(): ConfigFormat<*> = InMemoryFormat.withUniversalSupport()
    }

    /**
     * An object from a file. An option it is applied to builds it as its own type, so only somebody who reads this
     * directly gets the class the file names, and only if [ObjectSerializer] builds that without knowing the type.
     */
    private class StoredObject(id: String, saved: Config) : Property<Any>(id, null, null, Any::class.java) {
        private var value: Lazy<Any?> = lazy { read(configsToMaps(saved)) }

        init {
            // adapters may change the map they are given, so each gets its own
            addMetadata(UNBUILT, saved to { configsToMaps(saved) })
            isStoredOnly = true
        }

        override fun get(): Any? = value.value

        override fun set0(value: Any?) {
            this.value = lazyOf(value)
        }

        override fun overwrite(with: Node, preserveMissingOptions: Boolean, skipOverwritten: Boolean, root: Tree?) {
            if (with !is StoredObject || with.unappliedStoredValue == null) return super.overwrite(with, preserveMissingOptions, skipOverwritten, root)
            value = with.value
            addMetadata(with.metadata)
        }

        private fun read(data: Map<String, Any?>): Any? = try {
            ObjectSerializer.INSTANCE.deserialize(data).takeUnless { it === data && ObjectSerializer.runningClass.apply(data["class"] as String) == null }
        } catch (_: Exception) {
            null
        } catch (_: LinkageError) {
            null
        }
    }

    public companion object {
        // read by Property
        private const val UNBUILT = "reserved:unbuilt"

        @JvmField public val TOML: FileSerializer<String> = NightConfigSerializer(TomlWriter(), TomlParser(), ".toml")
        // 90 KB
        @JvmField public val JSON: FileSerializer<String> = NightConfigSerializer(JsonFormat.fancyInstance().createWriter(), JsonFormat.fancyInstance().createParser(), ".json")
        // 55KB
        private val YAML_DUMPER_OPTIONS = DumperOptions()

        init {
            YAML_DUMPER_OPTIONS.isPrettyFlow = true
        }

        @JvmField public val YAML: FileSerializer<String> = NightConfigSerializer(YamlWriter(YAML_DUMPER_OPTIONS), YamlParser(YamlFormat.defaultInstance()), ".yaml", ".yml")
        // 1.2MB
        // public API that mods already use, so it keeps its shape
        @JvmField public val ALL: Array<FileSerializer<*>> = arrayOf<FileSerializer<*>>(TOML, JSON, YAML)

        // serialized config data is untyped
        @Suppress("UNCHECKED_CAST")
        private fun write(c: Tree, cfg: Config, finiteOnly: Boolean) {
            for (e in c.map.entries) {
                val n = e.value
                if (n is Property<*>) {
                    if (n.type === Void::class.java) continue
                    val unapplied = n.unappliedStoredValue
                    if (unapplied is Config) {
                        cfg.add(n.id, unapplied)
                        continue
                    }
                    val o = unapplied ?: n.get()
                    if (o == null) continue
                    val list = TreeList.of(n)
                    val value = if (list != null) {
                        toConfigValue(list.encode(o))
                    } else if (!WrappingUtils.isSimpleObject(o) && ObjectSerializer.isSerializable(o)) {
                        toConfigValue(ObjectSerializer.INSTANCE.serialize(o, true))
                    } else o
                    if (finiteOnly && hasNonFinite(value)) {
                        ConfigManager.LOGGER.warn("Leaving NaN or infinity out of saved option {}", n.id)
                        if (!removeNonFinite(value)) continue
                    }
                    cfg.add(n.id, value)
                } else {
                    val `in` = n as Tree
                    val child = BackedConfig(HashMap<String, Any?>(`in`.map.size, 1f))
                    write(`in`, child, finiteOnly)
                    cfg.add(n.id, child)
                }
            }
        }

        private fun hasNonFinite(value: Any?): Boolean = when (value) {
            is Float -> !value.isFinite()
            is Double -> !value.isFinite()
            is FloatArray -> value.any { !it.isFinite() }
            is DoubleArray -> value.any { !it.isFinite() }
            is Array<*> -> value.any(::hasNonFinite)
            is Collection<*> -> value.any(::hasNonFinite)
            is Config -> value.entrySet().any { hasNonFinite(it.getRawValue<Any>()) }
            else -> false
        }

        private fun removeNonFinite(value: Any?): Boolean = when (value) {
            is Config -> {
                val broken = value.entrySet().filter { !removeNonFinite(it.getRawValue<Any>()) }.map { it.key }
                for (key in broken) value.remove<Any?>(listOf(key))
                true
            }
            is Collection<*> -> value.all(::removeNonFinite)
            else -> !hasNonFinite(value)
        }

        // NightConfig marks null values with its NULL_OBJECT singleton
        private fun read(cfg: Config, b: Tree): Tree {
            for (e in cfg.entrySet()) {
                val v = e.getRawValue<Any>()
                if (v is Config) {
                    if (v.get<Any>("class") != null) {
                        b.put(StoredObject(e.key, v))
                    } else b.put(read(v, tree(e.key)))
                } else if (v is List<*>) {
                    b.put(stored(e.key, readList(v)))
                } else {
                    b.put(stored(e.key, if (v === NullObject.NULL_OBJECT) null else v))
                }
            }
            return b
        }

        private fun stored(id: String, value: Any?): Property<*> = Properties.simple(id, null, null, value).also { it.isStoredOnly = true }

        // objects in lists stay plain maps: the file's "class" field doesn't get to pick what is created, the property
        // reading them knows its own type (see TreeList)
        private fun readList(list: List<*>): List<Any?> {
            val out = ArrayList<Any?>(list.size)
            for (v in list) {
                if (v is Config) {
                    out.add(configsToMaps(v))
                } else if (v is List<*>) {
                    out.add(readList(v))
                } else {
                    out.add(if (v === NullObject.NULL_OBJECT) null else v)
                }
            }
            return out
        }

        // serialized config data is untyped
        @Suppress("UNCHECKED_CAST")
        private fun toConfigValue(value: Any?): Any? {
            if (value is Map<*, *>) return mapsToConfigs(value as Map<String, Any?>)
            if (value is List<*>) {
                val out = ArrayList<Any?>(value.size)
                for (v in value) out.add(toConfigValue(v))
                return out
            }
            return value
        }

        private fun mapsToConfigs(map: Map<String, Any?>): Config {
            val c = BackedConfig(LinkedHashMap<String, Any?>(map))
            for (e in map.entries) {
                val v = e.value
                if (v is Map<*, *> || v is List<*>) {
                    c.set<Any>(e.key, toConfigValue(v))
                } else {
                    c.add(e.key, v)
                }
            }
            return c
        }

        private fun fromConfigValue(value: Any?): Any? {
            if (value is Config) return configsToMaps(value)
            if (value is List<*>) {
                val out = ArrayList<Any?>(value.size)
                for (v in value) out.add(fromConfigValue(v))
                return out
            }
            return value
        }

        private fun configsToMaps(cfg: Config): Map<String, Any?> {
            val out = HashMap<String, Any?>(cfg.size(), 1f)
            for (e in cfg.entrySet()) {
                out[e.key] = fromConfigValue(e.getRawValue<Any>())
            }
            return out
        }
    }
}
