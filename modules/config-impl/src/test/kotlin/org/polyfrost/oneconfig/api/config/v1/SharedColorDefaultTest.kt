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

package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor

/**
 * `Property.Field#set0` mutates complex values in place so using the same PolyColor constant
 * as the default of several options must not make a change to one option leak into the others
 *
 * Every access to a named colour hands out its own instance
 */
class SharedColorDefaultTest {

    class Bean {
        var first: PolyColor = PolyColor.WHITE
        var second: PolyColor = PolyColor.WHITE
    }

    @Test
    fun settingOneOptionDoesNotChangeSiblingsSharingTheSameDefault() {
        val b = Bean()
        val first = Properties.field<Any?>("first", null, Bean::class.java.getDeclaredField("first"), b)

        first.setAs(PolyColor.rgba(255, 0, 0, 255))

        assertEquals(0xFFFF0000.toInt(), b.first.rawArgb)
        assertEquals(0xFFFFFFFF.toInt(), b.second.rawArgb)
        assertEquals(0xFFFFFFFF.toInt(), PolyColor.WHITE.rawArgb)
    }

    @Test
    fun chromaFlagIsNotLeakedOntoSiblingsSharingTheSameDefault() {
        val b = Bean()
        val first = Properties.field<Any?>("first", null, Bean::class.java.getDeclaredField("first"), b)

        first.setAs(PolyColor.WHITE.withChroma(true, 2f))

        assertTrue(b.first.chroma)
        assertFalse(b.second.chroma)
        assertFalse(PolyColor.WHITE.chroma)
    }

    @Test
    fun namedColoursHandOutTheirOwnInstance() {
        assertNotSame(PolyColor.WHITE, PolyColor.WHITE)
    }

    @Test
    fun copyDefaultCopiesComplexValuesAndPassesSimpleOnesThrough() {
        val colour = PolyColor.WHITE
        assertNotSame(colour, Config.copyDefault(PolyColor::class.java, colour))

        val simple = "text"
        assertSame(simple, Config.copyDefault(String::class.java, simple))
    }
}
