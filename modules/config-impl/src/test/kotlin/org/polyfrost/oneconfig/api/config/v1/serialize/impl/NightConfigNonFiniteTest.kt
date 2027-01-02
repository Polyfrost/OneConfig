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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationJson

class NightConfigNonFiniteTest {
    class Box {
        var width: Float = 2f
        var name: String = "box"
        var points: List<Double> = listOf(1.0)
    }

    private fun roundTrip(serializer: FileSerializer<String>): Tree = serializer.deserialize(
        serializer.serialize(
            Tree.tree("test").put(
                Properties.simple("x", null, null, Float.NaN),
                Properties.simple("max", null, null, Double.POSITIVE_INFINITY),
                Properties.simple("range", null, null, floatArrayOf(1f, Float.NEGATIVE_INFINITY)),
                Properties.simple("points", null, null, listOf(listOf(1.0), listOf(Double.NaN))),
                Properties.simple("y", null, null, 12.5),
                Tree.tree("nested").put(
                    Properties.simple("scale", null, null, Float.NaN),
                    Properties.simple("name", null, null, "hud"),
                ),
            ),
        ),
    )

    @Test
    fun jsonLeavesOutOnlyTheNonFiniteOptions() {
        val read = roundTrip(NightConfigSerializer.JSON)
        for (id in listOf("x", "max", "range", "points")) assertNull(read.getProp(id), id)
        assertEquals(12.5, read.getProp("y")?.get())
        assertNull(read.getChild("nested")?.getProp("scale"))
        assertEquals("hud", read.getChild("nested")?.getProp("name")?.get())
    }

    @Test
    fun jsonKeepsTheRestOfAnObject() {
        val box = Box().apply { width = Float.NaN; name = "hud"; points = listOf(3.0, Double.NaN) }
        val tree = Tree.tree("test").put(Properties.simple("box", null, null, box), Properties.simple("boxes", null, null, listOf(box, Box())))
        val live = Properties.simple("box", null, null, Box())
        val read = NightConfigSerializer.JSON.deserialize(NightConfigSerializer.JSON.serialize(tree))
        Tree.tree("test").put(live).overwrite(read, true, false, null)
        assertEquals("hud", live.get()?.name)
        assertEquals(2f, live.get()?.width)
        assertEquals(listOf(1.0), live.get()?.points)

        val boxes = read.getProp("boxes")?.get() as List<*>
        assertEquals(listOf("hud", "box"), boxes.map { (it as Map<*, *>)["name"] })
        assertEquals(false, "width" in (boxes[0] as Map<*, *>))
    }

    @Test
    fun migrationsLeaveOutOnlyTheNonFiniteFields() {
        val json = mapOf("scale" to Double.NaN, "size" to 2.0, "hud" to mapOf("x" to Float.POSITIVE_INFINITY, "name" to "hud"))
        assertEquals(mapOf("size" to 2.0, "hud" to mapOf("name" to "hud")), MigrationJson.parse(MigrationJson.write(json)))
    }

    @Test
    fun tomlAndYamlKeepNonFiniteOptions() {
        for (serializer in listOf(NightConfigSerializer.TOML, NightConfigSerializer.YAML)) {
            val read = roundTrip(serializer)
            assertEquals(true, (read.getProp("x")?.get() as Number).toDouble().isNaN())
            assertEquals(Double.POSITIVE_INFINITY, (read.getProp("max")?.get() as Number).toDouble())
        }
    }
}
