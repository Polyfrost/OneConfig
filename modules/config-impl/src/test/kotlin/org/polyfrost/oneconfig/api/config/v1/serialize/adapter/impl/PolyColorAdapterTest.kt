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

package org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor

class PolyColorAdapterTest {
    private val adapter = PolyColorAdapter()

    @Test
    fun serializesStaticColorsAsLegacyArrays() {
        val color = PolyColor.rgba(20, 55, 3, 100)

        val serialized = adapter.serialize(color)

        assertInstanceOf(IntArray::class.java, serialized)
        assertArrayEquals(intArrayOf(20, 55, 3, 100), serialized as IntArray)
        val deserialized = adapter.deserialize(serialized)
        assertEquals(color.rawArgb, deserialized.rawArgb)
        assertFalse(deserialized.chroma)
    }

    @Test
    fun roundTripsChromaMetadata() {
        val color = PolyColor(0x64143703, true, 2.5f)

        val serialized = adapter.serialize(color)

        assertInstanceOf(Map::class.java, serialized)
        val map = serialized as Map<*, *>
        assertArrayEquals(intArrayOf(20, 55, 3, 100), map["rgba"] as IntArray)
        assertEquals(true, map["chroma"])
        assertEquals(2.5f, map["chromaSpeed"] as Float)

        val deserialized = adapter.deserialize(serialized)
        assertEquals(color.rawArgb, deserialized.rawArgb)
        assertTrue(deserialized.chroma)
        assertEquals(2.5f, deserialized.chromaSpeed)
    }

    @Test
    fun keepsTheChromaSpeedWhileChromaIsOff() {
        val solid = PolyColor(0x64143703, false, 2.5f)

        for (color in listOf(solid, solid.withGradient(true, 0x11223344))) {
            val serialized = adapter.serialize(color)

            // older versions read any map with these keys, but only turn chroma on for true
            assertInstanceOf(Map::class.java, serialized)
            assertArrayEquals(intArrayOf(20, 55, 3, 100), (serialized as Map<*, *>)["rgba"] as IntArray)
            assertFalse("chroma" in serialized)
            assertEquals(color, adapter.deserialize(serialized))
        }
    }

    @Test
    fun deserializesPackedArgbInts() {
        val deserialized = adapter.deserialize(-12566464)
        assertEquals(PolyColor.rgba(64, 64, 64, 255).rawArgb, deserialized.rawArgb)
        assertFalse(deserialized.chroma)
    }
}
