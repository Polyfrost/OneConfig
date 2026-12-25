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

package org.polyfrost.oneconfig.utils.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import java.util.Arrays

// boxed arrays are what this tests
@Suppress("ArrayPrimitive")
class RichCastBoxedArrayTest {
    // NightConfig's TOML parser yields Integer for small values and Long for large ones within the same array
    @Test
    fun mixedNumberListToBoxedArray() {
        assertArrayEquals(arrayOf<Long>(1L, 3000000000L), WrappingUtils.richCast(Arrays.asList(1, 3000000000L), Array<Long>::class.java))
        assertArrayEquals(arrayOf<Double>(1.0, 2.5), WrappingUtils.richCast(arrayOf<Any>(1, 2.5), Array<Double>::class.java))
    }
}
