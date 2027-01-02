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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.ui.v1.ModToggles
import org.polyfrost.oneconfig.internal.ui.TestCompatibilityPlatform

class TreeConfigDataTest {

    @AfterEach
    fun clear() {
        TestCompatibilityPlatform.mods = setOf()
        ModInfo.forgetLoadedMods()
    }

    @Test
    fun aCardShowsTheVersionOfAModUpdatedWhileTheGameRuns() {
        installed("1.0")
        val card = TreeConfigData(Tree.tree("probe"), ConfigSource.OC, null)
        assertEquals("1.0", card.version)

        installed("2.0")
        assertEquals("2.0", card.version)
    }

    @Test
    fun aCardKeepsItsOwnModWhileItIsOffEvenIfAnotherHasItsName() {
        installed("1.0")
        val card = TreeConfigData(Tree.tree("probe"), ConfigSource.OC, null)
        assertEquals("1.0", card.version)

        TestCompatibilityPlatform.mods = setOf(ModInfo("other", "probe", "9.0", null, null))
        ModInfo.forgetLoadedMods()
        assertEquals("1.0", card.version)
    }

    @Test
    fun aCardKeepsItsVersionWhileItsModIsTurnedOff() {
        installed("1.0")
        val card = TreeConfigData(Tree.tree("probe"), ConfigSource.OC, null)
        assertEquals("1.0", card.version)

        TestCompatibilityPlatform.mods = setOf()
        ModInfo.forgetLoadedMods()
        assertEquals("1.0", card.version)
    }

    @Test
    fun aRenamedCardIsFoundByItsOwnTitle() {
        TestCompatibilityPlatform.mods = setOf(ModInfo("lootbeams", "LootBeams", "1.0", null, null))
        ModInfo.forgetLoadedMods()
        val tree = Tree.tree("lootbeams-oneconfig.json")
        tree.title = "LootBeams"
        tree.addMetadata("mod_card_title", "Loot Beams")

        assertEquals("lootbeams", TreeConfigData(tree, ConfigSource.OC, null).modId)
    }

    @Test
    fun aHiddenRenamedTreeShowsNoCard() {
        val tree = Tree.tree("huds/1234-lootbeams")
        tree.title = "LootBeams"
        tree.addMetadata("mod_card_title", "Loot Beams")
        assertTrue(ConfigRegistry.showsCard(tree))

        tree.addMetadata("hidden", true)
        assertFalse(ConfigRegistry.showsCard(tree))
    }

    @Test
    fun aCompatCardShowsTheSwitchItsModRegistered() {
        val toggle = ModToggles.handle("tcd-owner")
        ModToggles.register("tcd-owner", toggle)
        val tree = Tree.tree("tcd_owner")
        tree.addMetadata(CompatSnapshots.OWNER_METADATA, "tcd-owner")

        assertSame(toggle, TreeConfigData(tree, ConfigSource.Compat, null).toggle)
    }

    @Test
    fun aCompatCardDoesNotShowTheSwitchOfAModWithItsTitle() {
        installed("1.0")
        ModToggles.register("probe", ModToggles.handle("probe"))
        val tree = Tree.tree("tcd_other_owner")
        tree.title = "Probe"
        tree.addMetadata(CompatSnapshots.OWNER_METADATA, "tcd-other-owner")

        assertNull(TreeConfigData(tree, ConfigSource.Compat, null).toggle)
    }

    @Test
    fun aCardWithAnotherIdShowsTheSwitchItsModRegistered() {
        installed("1.0")
        val toggle = ModToggles.handle("probe")
        ModToggles.register("probe", toggle)
        val tree = Tree.tree("tcd-legacy.json")
        tree.title = "Probe"

        assertSame(toggle, TreeConfigData(tree, ConfigSource.OC, null).toggle)
    }

    @Test
    fun aCardKeepsItsMarkedSwitchOverOneFoundByItsTitle() {
        installed("1.0")
        ModToggles.register("probe", ModToggles.handle("probe"))
        val marked = Properties.simple("active", "active", null, true, Boolean::class.javaObjectType)
        marked.addMetadata(MASTER_TOGGLE, true)
        val tree = Tree.tree("tcd-marked.json").put(marked)
        tree.title = "Probe"

        assertSame(marked, (TreeConfigData(tree, ConfigSource.OC, null).toggle as PropertyModToggle).property)
    }

    private companion object {
        private fun installed(version: String) {
            TestCompatibilityPlatform.mods = setOf(ModInfo("probe", "Probe", version, null, null))
            ModInfo.forgetLoadedMods()
        }
    }
}
