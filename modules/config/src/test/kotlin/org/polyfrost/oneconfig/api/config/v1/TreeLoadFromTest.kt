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
import org.junit.jupiter.api.Test

/**
 * Migrating with Config.loadFrom must load every option once, even when IDs repeat in different accordions
 */
class TreeLoadFromTest {

    @Test
    fun equalIdsInDifferentTreesAllLoad() {
        val into = tree(1)
        loadFrom(into, tree(2))

        for (id in arrayOf("a", "b")) {
            assertEquals(2, into.getProp(id, "enabled")?.get())
            assertEquals(2, into.getProp(id, "sub", "x")?.get())
        }
    }

    @Test
    fun loadedValuesAreNotLoadedAgain() {
        val into = tree(1)
        loadFrom(into, tree(2))
        into.getProp("b", "enabled")?.setAs(3)
        into.getProp("b", "sub", "x")?.setAs(3)
        loadFrom(into, tree(2))

        assertEquals(3, into.getProp("b", "enabled")?.get())
        assertEquals(3, into.getProp("b", "sub", "x")?.get())
    }

    private companion object {

        private fun tree(value: Int): Tree {
            val t = Tree.tree("t")
            for (id in arrayOf("a", "b")) {
                t.put(Tree.tree(id).put(
                        Properties.simple("enabled", null, null, value, Int::class.javaObjectType),
                        Tree.tree("sub").put(Properties.simple("x", null, null, value, Int::class.javaObjectType))
                ))
            }
            return t
        }

        // same arguments as Config.loadFrom
        private fun loadFrom(into: Tree, from: Tree) {
            into.overwrite(from, false, true, into)
        }
    }
}
