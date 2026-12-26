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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

/**
 * A config with renamed options must still load every saved value into its field-backed properties
 */
class TreeMigrationTest {

    class Bean {
        var speed: Int = 1
        var renamed: Int = 2
    }

    class NestedBean {
        var inner: Int = 3
    }

    private val bean = Bean()
    private val nestedBean = NestedBean()
    private val code = codeTree()

    private fun codeTree(): Tree {
        val nested = Tree.tree("nested")
        nested.put(Properties.field<Any?>(null, null, NestedBean::class.java.getDeclaredField("inner"), nestedBean))
        nested.addMetadata("migrationMap", hashMapOf("oldInner" to "inner"))
        val t = Tree.tree("t")
        t.put(Properties.field<Any?>(null, null, Bean::class.java.getDeclaredField("speed"), bean))
        t.put(Properties.field<Any?>(null, null, Bean::class.java.getDeclaredField("renamed"), bean))
        t.put(nested)
        t.addMetadata("migrationMap", hashMapOf("oldName" to "renamed"))
        return t
    }

    private fun stored(renamedKey: String, innerKey: String): Tree {
        val nested = Tree.tree("nested").put(Properties.simple(innerKey, null, null, 30))
        return Tree.tree("t").put(Properties.simple("speed", null, null, 10), Properties.simple(renamedKey, null, null, 20), nested)
    }

    private fun assertLoaded(stored: Tree) {
        val speed = code.getProp("speed")
        val renamed = code.getProp("renamed")
        val inner = code.getProp("nested", "inner")

        assertEquals(emptyList<String>(), Tree.collectFailures { code.overwrite(stored, true) })

        assertEquals(10, bean.speed)
        assertEquals(20, bean.renamed)
        assertEquals(30, nestedBean.inner)
        assertSame(speed, code.getProp("speed"))
        assertSame(renamed, code.getProp("renamed"))
        assertSame(inner, code.getProp("nested", "inner"))
    }

    @Test
    fun valuesSavedUnderCurrentNamesLoad() {
        assertLoaded(stored("renamed", "inner"))
    }

    @Test
    fun valuesSavedUnderPreviousNamesMigrate() {
        assertLoaded(stored("oldName", "oldInner"))
        assertNull(code.get("oldName"))
        assertNull(code.get("nested", "oldInner"))
    }
}
