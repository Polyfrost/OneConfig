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

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Point

/**
 * Regression tests for issue #706
 *
 * A single incompatible stored value must reset only that one option to its default
 * rather than aborting the load of the whole config
 */
class TreeOverwriteResilienceTest {

    /**
     * Owner of a complex field so setting an incompatible value throws in `set0`
     */
    class Bean {
        var pt: Point = Point(1, 1)
    }

    @Test
    fun withoutCollectionOneBadValueAbortsTheWholeOverwrite() {
        val b = Bean()
        val code = codeTree(b)
        // stored "pt" is a raw int incompatible with the Point field which is the pre-#706 behaviour
        val stored = storedTree(99, 42)

        assertThrows(RuntimeException::class.java) { code.overwrite(stored, false) }

        // the bad option threw so the good sibling never got applied
        assertEquals(0, code.getProp("count")?.get())
        assertEquals(Point(1, 1), b.pt)
    }

    @Test
    fun withCollectionOnlyTheBadOptionResetsAndTheRestLoads() {
        val b = Bean()
        val code = codeTree(b)
        val stored = storedTree(99, 42)

        Tree.beginFailureCollection()
        assertDoesNotThrow { code.overwrite(stored, false) }
        val failures = Tree.endFailureCollection()

        assertEquals(listOf("pt"), failures)
        assertEquals(Point(1, 1), b.pt)
        assertEquals(42, code.getProp("count")?.get())
    }

    @Test
    fun withCollectionAllGoodValuesLoadWithNoFailures() {
        val b = Bean()
        val code = codeTree(b)
        // "pt" is missing from stored so only the compatible "count" is applied
        val stored = Tree.tree("t")
        stored.put(Properties.simple("count", null, null, 7, Int::class.javaObjectType))

        Tree.beginFailureCollection()
        code.overwrite(stored, false)
        val failures = Tree.endFailureCollection()

        assertTrue(failures.isEmpty())
        assertEquals(7, code.getProp("count")?.get())
        assertEquals(Point(1, 1), b.pt)
    }

    @Test
    fun endWithoutBeginReturnsEmptyList() {
        assertTrue(Tree.endFailureCollection().isEmpty())
    }

    private companion object {

        private fun codeTree(b: Bean): Tree {
            val t = Tree.tree("t")
            // complex field-backed property that fails on an Integer overwrite just like PolyColor
            t.put(Properties.field<Any?>("pt", null, Bean::class.java.getDeclaredField("pt"), b))
            // simple sibling that must still be loaded when the complex one fails
            t.put(Properties.simple("count", null, null, 0, Int::class.javaObjectType))
            return t
        }

        private fun storedTree(ptValue: Any, countValue: Int): Tree {
            val t = Tree.tree("t")
            t.put(Properties.simple("pt", null, null, ptValue, Any::class.java))
            t.put(Properties.simple("count", null, null, countValue, Int::class.javaObjectType))
            return t
        }
    }
}
