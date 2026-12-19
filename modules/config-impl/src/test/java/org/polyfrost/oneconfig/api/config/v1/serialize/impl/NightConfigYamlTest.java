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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Tree;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class NightConfigYamlTest {
    enum Mode { A, B }

    @Test
    void typeTagsAreRejected(@TempDir Path dir) {
        Path target = dir.resolve("created-by-yaml");
        String src = "evil: !!java.io.FileOutputStream ['" + target + "']\n";
        assertThrows(Exception.class, () -> NightConfigSerializer.YAML.deserialize(src));
        assertFalse(Files.exists(target));
    }

    @Test
    void nestedMapsAndListsDeserialize() {
        Tree t = NightConfigSerializer.YAML.deserialize(
                "enabled: true\nscale: 1.5\nposition:\n  x: 10\n  y: 20\nlines:\n  - a\n  - b\n");
        assertEquals(true, t.getProp("enabled").get());
        assertEquals(1.5, t.getProp("scale").get());
        assertEquals(10, t.getChild("position").getProp("x").get());
        assertEquals(20, t.getChild("position").getProp("y").get());
        assertEquals(List.of("a", "b"), t.getProp("lines").get());
    }

    @Test
    void roundTrip() {
        Tree src = Tree.tree("test.yml").put(
                Properties.simple("enabled", null, null, true),
                Properties.simple("name", null, null, "hud"),
                Properties.simple("lines", null, null, List.of("a", "b")),
                Properties.simple("mode", null, null, Mode.B),
                Tree.tree("position").put(Properties.simple("x", null, null, 10))
        );
        Tree out = NightConfigSerializer.YAML.deserialize(NightConfigSerializer.YAML.serialize(src));
        assertEquals(true, out.getProp("enabled").get());
        assertEquals("hud", out.getProp("name").get());
        assertEquals(List.of("a", "b"), out.getProp("lines").get());
        assertEquals(Mode.B, out.getProp("mode").get());
        assertEquals(10, out.getChild("position").getProp("x").get());
    }

    @Test
    void savingLeavesLiveMapsAlone() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("a", 1);
        inner.put("b", List.of("x"));
        Map<String, Object> live = Collections.unmodifiableMap(inner);
        Tree src = Tree.tree("test.yml").put(Properties.simple("rows", null, null, List.of(live)));
        assertDoesNotThrow(() -> NightConfigSerializer.YAML.serialize(src));
        assertEquals(List.of("x"), inner.get("b"));
    }

    public static class Entry {
        public float width = 2f;
    }

    // reading the flag mustn't initialize the canary itself, so it lives in another class
    static class CanaryFlag {
        static boolean loaded;
    }

    public static class Canary {
        static {
            CanaryFlag.loaded = true;
        }
    }

    @Test
    void objectsInListsComeBackAsPlainMaps() {
        Entry entry = new Entry();
        entry.width = 4f;
        Tree src = Tree.tree("test.yml").put(Properties.simple("entries", null, null, List.of(entry)));
        Tree out = NightConfigSerializer.YAML.deserialize(NightConfigSerializer.YAML.serialize(src));
        Object read = ((List<?>) out.getProp("entries").get()).get(0);
        Map<?, ?> map = assertInstanceOf(Map.class, read);
        assertEquals(4.0, ((Number) map.get("width")).doubleValue());
    }

    @Test
    void aListEntryCantPickTheClassToCreate() {
        String src = "entries:\n  - class: " + Canary.class.getName() + "\n";
        Object read = ((List<?>) NightConfigSerializer.YAML.deserialize(src).getProp("entries").get()).get(0);
        assertInstanceOf(Map.class, read);
        assertFalse(CanaryFlag.loaded);
    }
}
