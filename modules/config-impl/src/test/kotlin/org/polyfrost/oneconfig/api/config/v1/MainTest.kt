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
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class MainTest {
    @Test
    fun test() {
        val configFile = File("config/test_mod.json")
        assertTrue(!configFile.exists() || configFile.delete())
        val config = TestConfig()
        config.initialize(true)
        val t = config.tree
        assertEquals(t, ConfigManager.active().get(requireNotNull(t.id)))
        assertNotNull(t.get("chicken")?.getMetadata<Any>("visualizer"))
        assertNull(t.get("reserved:overwritten"))
        System.err.println(t)
        assertTrue(TestConfig.chicken)
        assertFalse(TestConfig.cow5)
        config.loadFrom(File(File(File(".").parentFile, "config-to-migrate-for-test"), "test_migration_mod.json").toPath())
        assertNotNull(t.get("reserved:overwritten"))
        assertFalse(TestConfig.chicken)
        assertTrue(TestConfig.cow5)
        System.err.println(t)
    }
}
