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

package org.polyfrost.oneconfig.api.config.v1.serialize.impl;

import com.electronwill.nightconfig.core.*;
import com.electronwill.nightconfig.core.io.ConfigParser;
import com.electronwill.nightconfig.core.io.ConfigWriter;
import com.electronwill.nightconfig.json.JsonFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import com.electronwill.nightconfig.yaml.YamlFormat;
import com.electronwill.nightconfig.yaml.YamlParser;
import com.electronwill.nightconfig.yaml.YamlWriter;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Node;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.TreeList;
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer;
import org.polyfrost.oneconfig.utils.v1.WrappingUtils;
import org.yaml.snakeyaml.DumperOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.polyfrost.oneconfig.api.config.v1.Tree.tree;

public class NightConfigSerializer implements FileSerializer<String> {
    public static final FileSerializer<String> TOML = new NightConfigSerializer(new TomlWriter(), new TomlParser(), ".toml");       // 90 KB
    public static final FileSerializer<String> JSON = new NightConfigSerializer(JsonFormat.fancyInstance().createWriter(), JsonFormat.fancyInstance().createParser(), ".json");  // 55KB
    private static final DumperOptions YAML_DUMPER_OPTIONS = new DumperOptions();

    static {
        YAML_DUMPER_OPTIONS.setPrettyFlow(true);
    }

    public static final FileSerializer<String> YAML = new NightConfigSerializer(new YamlWriter(YAML_DUMPER_OPTIONS), new YamlParser(YamlFormat.defaultInstance()), ".yaml", ".yml");       // 1.2MB
    public static final FileSerializer<?>[] ALL = {TOML, JSON, YAML};

    final ConfigWriter writer;
    final ConfigParser<?> reader;
    final String[] formats;

    public NightConfigSerializer(ConfigWriter writer, ConfigParser<?> reader, String... formats) {
        this.writer = writer;
        this.reader = reader;
        this.formats = formats;
    }

    @SuppressWarnings("unchecked")
    private static void write(Tree c, Config cfg) {
        for (Map.Entry<String, Node> e : c.map.entrySet()) {
            Node n = e.getValue();
            if (n instanceof Property<?>) {
                Property<?> p = (Property<?>) n;
                if (p.type == Void.class) continue;
                Object unapplied = p.getUnappliedStoredValue();
                Object o = unapplied != null ? unapplied : p.get();
                if (o == null) continue;
                TreeList<?> list = TreeList.of(p);
                if (list != null) {
                    cfg.add(n.getID(), toConfigValue(list.encode(o)));
                } else if (!WrappingUtils.isSimpleObject(o) && ObjectSerializer.isSerializable(o)) {
                    cfg.add(n.getID(), toConfigValue(ObjectSerializer.INSTANCE.serialize(o, true)));
                } else cfg.add(n.getID(), o);
            } else {
                Tree in = (Tree) n;
                Config child = new BackedConfig(new HashMap<>(in.map.size(), 1f));
                write(in, child);
                cfg.add(n.getID(), child);
            }
        }
    }

    private static Tree read(Config cfg, Tree b) {
        for (Config.Entry e : cfg.entrySet()) {
            Object v = e.getRawValue();
            if (v instanceof Config) {
                Config c = (Config) v;
                if (c.get("class") != null) {
                    b.put(Properties.simple(
                            e.getKey(), null, null,
                            ObjectSerializer.INSTANCE.deserialize(configsToMaps(c))
                    ));
                } else b.put(read(c, tree(e.getKey())));
            } else if (v instanceof List) {
                b.put(Properties.simple(e.getKey(), null, null, readList((List<?>) v)));
            } else {
                b.put(Properties.simple(e.getKey(), null, null, v == NullObject.NULL_OBJECT ? null : v));
            }
        }
        return b;
    }

    // objects in lists stay plain maps: the file's "class" field doesn't get to pick what is created, the property
    // reading them knows its own type (see TreeList)
    private static List<Object> readList(List<?> list) {
        List<Object> out = new ArrayList<>(list.size());
        for (Object v : list) {
            if (v instanceof Config) {
                out.add(configsToMaps((Config) v));
            } else if (v instanceof List) {
                out.add(readList((List<?>) v));
            } else {
                out.add(v == NullObject.NULL_OBJECT ? null : v);
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Object toConfigValue(Object value) {
        if (value instanceof Map) return mapsToConfigs((Map<String, Object>) value);
        if (value instanceof List) {
            List<?> list = (List<?>) value;
            List<Object> out = new ArrayList<>(list.size());
            for (Object v : list) out.add(toConfigValue(v));
            return out;
        }
        return value;
    }

    private static Config mapsToConfigs(Map<String, Object> map) {
        Config c = new BackedConfig(new LinkedHashMap<>(map));
        for (Map.Entry<String, Object> e : map.entrySet()) {
            Object v = e.getValue();
            if (v instanceof Map || v instanceof List) {
                c.set(e.getKey(), toConfigValue(v));
            } else {
                c.add(e.getKey(), v);
            }
        }
        return c;
    }

    private static Object fromConfigValue(Object value) {
        if (value instanceof Config) return configsToMaps((Config) value);
        if (value instanceof List) {
            List<?> list = (List<?>) value;
            List<Object> out = new ArrayList<>(list.size());
            for (Object v : list) out.add(fromConfigValue(v));
            return out;
        }
        return value;
    }

    private static Map<String, Object> configsToMaps(Config cfg) {
        Map<String, Object> out = new HashMap<>(cfg.size(), 1f);
        for (Config.Entry e : cfg.entrySet()) {
            out.put(e.getKey(), fromConfigValue(e.getRawValue()));
        }
        return out;
    }

    @Override
    public String[] getExtensions() {
        return formats;
    }

    @Override
    public @NotNull String serialize(@NotNull Tree c) {
        Config cfg = Config.inMemory();
        write(c, cfg);
        // NightConfig writers/parsers and SnakeYAML keep per-call state in fields, but saves and loads run on several threads
        synchronized (writer) {
            return writer.writeToString(cfg);
        }
    }

    @Override
    public @NotNull Tree deserialize(@NotNull String src) {
        if (src.isEmpty()) throw new IllegalArgumentException("cannot deserialize empty string");
        Config cfg;
        synchronized (reader) {
            cfg = reader.parse(src);
        }
        return read(cfg, tree());
    }

    /**
     * Edits the raw entries of a file, so that values this run has no class for are kept as they are
     *
     * @param edit returns whether it changed anything
     * @return the new contents, or null if nothing changed
     */
    @ApiStatus.Internal
    public @Nullable String edit(@NotNull String src, @NotNull Predicate<Config> edit) {
        Config cfg;
        synchronized (reader) {
            cfg = reader.parse(src);
        }
        if (!edit.test(cfg)) return null;
        synchronized (writer) {
            return writer.writeToString(cfg);
        }
    }

    private static class BackedConfig extends AbstractConfig {
        BackedConfig(Map<String, Object> map) {
            super(map);
        }

        @Override
        public AbstractConfig clone() {
            return new BackedConfig(valueMap());
        }

        @Override
        public Config createSubConfig() {
            return new BackedConfig(new HashMap<>());
        }

        @Override
        public ConfigFormat<?> configFormat() {
            return InMemoryFormat.withUniversalSupport();
        }
    }
}
