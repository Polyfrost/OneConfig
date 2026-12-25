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

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import java.nio.file.Files
import java.nio.file.Path
import java.util.Collections

class NightConfigYamlTest {
    enum class Mode {
    A,
    B
    }

    @Test
    fun typeTagsAreRejected(@TempDir dir: Path) {
        val target = dir.resolve("created-by-yaml")
        val src = "evil: !!java.io.FileOutputStream ['" + target + "']\n"
        assertThrows(Exception::class.java) { NightConfigSerializer.YAML.deserialize(src) }
        assertFalse(Files.exists(target))
    }

    @Test
    fun nestedMapsAndListsDeserialize() {
        val t = NightConfigSerializer.YAML.deserialize(
                "enabled: true\nscale: 1.5\nposition:\n  x: 10\n  y: 20\nlines:\n  - a\n  - b\n")
        assertEquals(true, t.getProp("enabled")?.get())
        assertEquals(1.5, t.getProp("scale")?.get())
        assertEquals(10, t.getChild("position")?.getProp("x")?.get())
        assertEquals(20, t.getChild("position")?.getProp("y")?.get())
        assertEquals(listOf("a", "b"), t.getProp("lines")?.get())
    }

    @Test
    fun roundTrip() {
        val src = Tree.tree("test.yml").put(
                Properties.simple("enabled", null, null, true),
                Properties.simple("name", null, null, "hud"),
                Properties.simple("lines", null, null, listOf("a", "b")),
                Properties.simple("mode", null, null, Mode.B),
                Tree.tree("position").put(Properties.simple("x", null, null, 10))
        )
        val out = NightConfigSerializer.YAML.deserialize(NightConfigSerializer.YAML.serialize(src))
        assertEquals(true, out.getProp("enabled")?.get())
        assertEquals("hud", out.getProp("name")?.get())
        assertEquals(listOf("a", "b"), out.getProp("lines")?.get())
        assertEquals(Mode.B, out.getProp("mode")?.get())
        assertEquals(10, out.getChild("position")?.getProp("x")?.get())
    }

    @Test
    fun savingLeavesLiveMapsAlone() {
        val inner = LinkedHashMap<String, Any>()
        inner["a"] = 1
        inner["b"] = listOf("x")
        val live = Collections.unmodifiableMap(inner)
        val src = Tree.tree("test.yml").put(Properties.simple("rows", null, null, listOf(live)))
        assertDoesNotThrow { NightConfigSerializer.YAML.serialize(src) }
        assertEquals(listOf("x"), inner["b"])
    }

    class Entry {
        var width: Float = 2f
    }

    // reading the flag mustn't initialize the canary itself, so it lives in another class
    object CanaryFlag {
        var loaded: Boolean = false
    }

    object Canary {
        init {
            CanaryFlag.loaded = true
        }
    }

    @Test
    fun objectsInListsComeBackAsPlainMaps() {
        val entry = Entry()
        entry.width = 4f
        val src = Tree.tree("test.yml").put(Properties.simple("entries", null, null, listOf(entry)))
        val out = NightConfigSerializer.YAML.deserialize(NightConfigSerializer.YAML.serialize(src))
        val read = (out.getProp("entries")?.get() as List<*>)[0]
        val map = assertInstanceOf(Map::class.java, read)
        assertEquals(4.0, (map["width"] as Number).toDouble())
    }

    @Test
    fun aListEntryCantPickTheClassToCreate() {
        val src = "entries:\n  - class: " + Canary::class.java.name + "\n"
        val read = (NightConfigSerializer.YAML.deserialize(src).getProp("entries")?.get() as List<*>)[0]
        assertInstanceOf(Map::class.java, read)
        assertFalse(CanaryFlag.loaded)
    }
}
