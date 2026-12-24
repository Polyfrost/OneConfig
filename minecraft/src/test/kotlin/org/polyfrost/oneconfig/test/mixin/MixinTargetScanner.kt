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

package org.polyfrost.oneconfig.test.mixin

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin
import org.spongepowered.asm.service.IClassProvider
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

object MixinTargetScanner {

    private const val MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;"

    class Result(
        val configNames: List<String>,
        val mixinClasses: List<String>,
        val missingMixinClasses: List<String>,
        val untargetedMixins: List<String>,
        val targets: List<String>,
    )

    @JvmStatic
    fun scan(modId: String, loader: ClassLoader, classProvider: IClassProvider): Result {
        val metadata = findModMetadata(modId, loader)
        val configNames = ArrayList<String>()
        for (entry in array(metadata, "mixins")) {
            if (entry.isJsonObject) {
                configNames.add(entry.asJsonObject.get("config").asString)
            } else {
                configNames.add(entry.asString)
            }
        }
        if (configNames.isEmpty()) {
            throw IOException("Mod '" + modId + "' declares no mixin configs")
        }

        val mixinClasses = LinkedHashSet<String>()
        for (configName in configNames) {
            collectMixinClasses(configName, loader, classProvider, mixinClasses)
        }

        val missing = ArrayList<String>()
        val untargeted = ArrayList<String>()
        val targets = LinkedHashSet<String>()
        for (mixinClass in mixinClasses) {
            val node = readClass(loader, mixinClass)
            if (node == null) {
                missing.add(mixinClass)
                continue
            }
            val mixinTargets = targetsOf(node)
            if (mixinTargets.isEmpty()) {
                untargeted.add(mixinClass)
            } else {
                targets.addAll(mixinTargets)
            }
        }

        return Result(configNames, mixinClasses.toList(), missing, untargeted, targets.toList())
    }

    private fun collectMixinClasses(
        configName: String,
        loader: ClassLoader,
        classProvider: IClassProvider,
        out: MutableSet<String>,
    ) {
        val config = readJson(loader, configName) ?: throw IOException("Mixin config '$configName' is declared but not on the classpath")

        val mixinPackage = config.get("package")?.asString ?: throw IOException("Mixin config '$configName' declares no package")

        val names = ArrayList<String>()
        for (section in listOf("mixins", "client", "server")) {
            for (entry in array(config, section)) {
                names.add(entry.asString)
            }
        }
        if (config.has("plugin")) {
            names.addAll(pluginMixins(config.get("plugin").asString, classProvider))
        }

        for (name in names) {
            out.add(mixinPackage + "." + name)
        }
    }

    private fun pluginMixins(pluginClassName: String, classProvider: IClassProvider): List<String> {
        try {
            val pluginClass = classProvider.findClass(pluginClassName, true)
            val plugin = pluginClass.getDeclaredConstructor().newInstance() as IMixinConfigPlugin
            plugin.onLoad("")
            return plugin.mixins.orEmpty()
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Could not query mixin config plugin " + pluginClassName, e)
        } catch (e: LinkageError) {
            throw IllegalStateException("Could not query mixin config plugin " + pluginClassName, e)
        }
    }

    private fun targetsOf(node: ClassNode): List<String> {
        val targets = ArrayList<String>()
        // @Mixin has CLASS retention so it lands in invisibleAnnotations
        for (annotation in node.invisibleAnnotations.orEmpty() + node.visibleAnnotations.orEmpty()) {
            if (annotation.desc != MIXIN_ANNOTATION) continue
            for ((name, value) in annotation.values.orEmpty().chunked(2)) {
                if (value !is List<*>) continue
                when (name) {
                    "value" -> value.mapTo(targets) { (it as Type).className }
                    "targets" -> value.mapTo(targets) { (it as String).replace('/', '.') }
                }
            }
        }
        return targets
    }

    private fun findModMetadata(modId: String, loader: ClassLoader): JsonObject {
        for (url in loader.getResources("fabric.mod.json")) {
            try {
                InputStreamReader(url.openStream(), StandardCharsets.UTF_8).use { reader ->
                    val metadata = JsonParser.parseReader(reader).asJsonObject
                    if (metadata.has("id") && modId == metadata.get("id").asString) {
                        return metadata
                    }
                }
            } catch (_: RuntimeException) {
                // another mod's metadata that we cannot parse is not our problem
            }
        }
        throw IOException("No fabric.mod.json for mod '" + modId + "' on the classpath")
    }

    private fun readJson(loader: ClassLoader, resource: String): JsonObject? {
        return loader.getResourceAsStream(resource)?.reader()?.use { JsonParser.parseReader(it).asJsonObject }
    }

    private fun readClass(loader: ClassLoader, binaryName: String): ClassNode? {
        return loader.getResourceAsStream(binaryName.replace('.', '/') + ".class")?.use { stream ->
            val node = ClassNode()
            ClassReader(stream).accept(node, ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
            node
        }
    }

    private fun array(json: JsonObject, key: String): JsonArray = json.get(key) as? JsonArray ?: JsonArray()
}
