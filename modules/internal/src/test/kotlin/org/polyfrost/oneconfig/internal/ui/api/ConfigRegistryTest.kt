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

package org.polyfrost.oneconfig.internal.ui.api

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.Backend

class ConfigRegistryTest {

    @AfterEach
    fun clear() {
        ConfigManager.active().unregister(ID)
        ConfigRegistry.unregister(ID)
    }

    @Test
    fun loadingLeavesOneCardForAModListedTwice() {
        val tree = card()
        ConfigManager.active().register(tree)
        ConfigRegistry.configs.removeAll { it.id == ID }
        ConfigRegistry.configs.add(TreeConfigData(card(), ConfigSource.OC))
        ConfigRegistry.configs.add(TreeConfigData(tree, ConfigSource.OC))
        val revision = ConfigRegistry.revision

        ConfigRegistry.loadFrom(ConfigManager.active(), ConfigSource.OC)

        assertEquals(1, ConfigRegistry.modCardConfigs.count { it.id == ID })
        assertSame(tree, ConfigRegistry.findTree(ID))
        assertEquals(revision + 1, ConfigRegistry.revision)
    }

    private companion object {
        private const val ID = "listed-twice"

        private fun card(): Tree = Tree.tree(ID).apply {
            title = "Listed twice"
            addMetadata(Backend.UI_ONLY_METADATA, true)
        }
    }
}
