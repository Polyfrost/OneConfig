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

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator

/**
 * What [ConfigManager.rebindDetached] has to repair after Hotwire turned a mod off and on again: Hotwire takes
 * the mod's config and trees out of OneConfig's maps and later puts the same objects back into the same maps
 */
class DetachedRebindTest {

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        cleanup()
    }

    @AfterEach
    fun tearDown() {
        ConfigManager.openProfile("")
        cleanup()
    }

    @Test
    fun treesVersionChangesOnlyWhenTreesComeOrGo() {
        val manager = ConfigManager.active()
        val tree = Tree.tree(OWN_SAVE).put(Properties.simple("value", "Value", "", 1))
        tree.addMetadata("custom_save", Runnable { })
        val before = manager.treesVersion()
        manager.register(tree)
        val added = manager.treesVersion()
        assertNotEquals(before, added)
        manager.save(tree)
        assertEquals(added, manager.treesVersion())
        manager.unregister(OWN_SAVE)
        assertNotEquals(added, manager.treesVersion())
    }

    @Test
    fun configPutBackAfterASwitchGetsTheNewProfilesValues() {
        val config = configWith(true)
        ConfigManager.createProfile(PROFILE_A)
        assertFalse(config.enabled, "the new profile starts from the defaults")
        ConfigManager.openProfile("")
        val off = turnOff(config)

        ConfigManager.openProfile(PROFILE_A)
        off.turnOn()
        ConfigManager.rebindDetached()

        assertFalse(config.enabled)
        assertSame(config.tree, ConfigManager.active().get(CONFIG))
        config.enabled = true
        config.save()
        ConfigManager.openProfile("")
        assertTrue(config.enabled, "the profile it went off in keeps its own value")
        ConfigManager.openProfile(PROFILE_A)
        assertTrue(config.enabled, "what it saved after coming back went to the profile it came back in")
    }

    @Test
    fun configPutBackAfterSwitchingAwayAndBackKeepsItsValues() {
        val config = configWith(true)
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")
        val off = turnOff(config)

        ConfigManager.openProfile(PROFILE_A)
        ConfigManager.openProfile("")
        off.turnOn()
        ConfigManager.rebindDetached()

        assertTrue(config.enabled)
        assertSame(config.tree, ConfigManager.active().get(CONFIG), "the same profile name is still a new backend")
    }

    @Test
    fun configPutBackOnAProfileWithoutItsFileGetsItsDefaults() {
        val config = configWith(true)
        val off = turnOff(config)

        ConfigManager.createProfile(PROFILE_A)
        assertFalse(Files.exists(ConfigManager.profileDir(PROFILE_A).resolve(CONFIG)))
        off.turnOn()
        ConfigManager.rebindDetached()

        assertFalse(config.enabled)
        assertTrue(Files.exists(ConfigManager.profileDir(PROFILE_A).resolve(CONFIG)))
        ConfigManager.openProfile("")
        assertTrue(config.enabled, "the profile it went off in keeps its own value")
    }

    @Test
    fun configPutBackAfterItsProfileWasRenamedKeepsItsValues() {
        ConfigManager.createProfile(PROFILE_A)
        val config = configWith(true)
        val off = turnOff(config)

        ConfigManager.renameProfile(PROFILE_A, PROFILE_B)
        off.turnOn()
        ConfigManager.rebindDetached()

        assertTrue(config.enabled)
        assertSame(config.tree, ConfigManager.active().get(CONFIG))
    }

    // a KtConfig builds its tree once, so binding it again by registering that tree over itself would clear it
    @Test
    fun ktConfigPutBackOnTheSameProfileKeepsItsValues() {
        val config = DetachedKtConfig(CONFIG)
        config.initialize(false)
        config.enabled = true
        config.save()
        val tree = config.getTree()
        val off = turnOff(config)
        off.turnOn()
        ConfigManager.rebindDetached()

        assertSame(tree, config.getTree())
        assertNotNull(tree.getProp("enabled"), "the tree kept its options")
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")
        assertEquals(true, ConfigManager.active().get(CONFIG)?.getProp("enabled")?.get(), "and so did its file")
    }

    @Test
    fun compatTreePutBackAfterASwitchGetsTheNewProfilesValues() {
        val value = Properties.simple("value", "Value", "", 1)
        val tree = CompatSnapshots.register(Tree.tree(COMPAT).put(value))
        value.setAs(5)
        ConfigManager.createProfile(PROFILE_A)
        value.setAs(9)
        ConfigManager.openProfile("")
        assertEquals(5, value.get())
        val off = turnOff(tree)

        ConfigManager.openProfile(PROFILE_A)
        off.turnOn()
        ConfigManager.rebindDetached()

        assertEquals(9, value.get())
        assertSame(tree, ConfigManager.active().get(COMPAT))
        ConfigManager.openProfile("")
        assertEquals(5, value.get(), "the profile it went off in keeps its own value")
    }

    @Test
    fun compatTreePutBackOnAProfileMadeMeanwhileGetsItsDefaults() {
        val value = Properties.simple("value", "Value", "", 1)
        val tree = CompatSnapshots.register(Tree.tree(COMPAT).put(value))
        value.setAs(5)
        val off = turnOff(tree)

        ConfigManager.createProfile(PROFILE_A)
        off.turnOn()
        ConfigManager.rebindDetached()

        assertEquals(1, value.get())
        ConfigManager.openProfile("")
        assertEquals(5, value.get(), "the profile it went off in keeps its own value")
    }

    // a mod switched off on its card has its options hold substitutes, lifted while what the user chose is read
    @Test
    fun compatTreePutBackWithItsOptionsMaskedGetsItsDefaults() {
        val value = Properties.simple("value", "Value", "", 1)
        val tree = CompatSnapshots.register(Tree.tree(COMPAT).put(value))
        value.setAs(5)
        val off = turnOff(tree)
        ConfigManager.createProfile(PROFILE_A)
        val chosen: IntArray = intArrayOf(requireNotNull(value.get()))
        val masked: BooleanArray = booleanArrayOf(true)
        value.setAsSilently(0)
        CompatSnapshots.setLiveValueScope { _, read ->
            if (!masked[0]) {
                read.run()
                return@setLiveValueScope
            }
            masked[0] = false
            value.setAsSilently(chosen[0])
            try {
                read.run()
            } finally {
                chosen[0] = requireNotNull(value.get())
                value.setAsSilently(0)
                masked[0] = true
            }
        }
        try {
            off.turnOn()
            ConfigManager.rebindDetached()
        } finally {
            CompatSnapshots.setLiveValueScope(null)
        }

        assertEquals(0, value.get(), "the substitute is back")
        assertEquals(1, chosen[0], "what the mod gets once it is switched on again")
        value.setAsSilently(chosen[0])
        ConfigManager.openProfile("")
        ConfigManager.openProfile(PROFILE_A)
        assertEquals(1, value.get(), "and what the profile has stored for it")
    }

    // no profile has a file for a tree that its mod saves itself, so a missing one does not mean a new profile
    @Test
    fun treeThatItsModSavesItselfKeepsItsValuesWhenPutBackAfterASwitch() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")
        val value = Properties.simple("value", "Value", "", 1)
        val tree = Tree.tree(OWN_SAVE).put(value)
        tree.addMetadata("custom_save", Runnable {
        })
        val manager = ConfigManager.active()
        manager.register(tree)
        value.setAs(5)
        manager.unregister(OWN_SAVE)

        ConfigManager.openProfile(PROFILE_A)
        trees(manager)[OWN_SAVE] = tree
        ConfigManager.rebindDetached()

        assertSame(tree, ConfigManager.active().get(OWN_SAVE))
        assertEquals(5, value.get())
    }

    private fun interface Off {
        fun turnOn()
    }

    private class DetachedConfig(id: String) : Config(id, "Detached Rebind Test", Category.OTHER) {
        @Switch(title = "Enabled") var enabled: Boolean = false

        init {
            addCallback("enabled") {
            }
        }
    }

    private companion object {
        private const val PROFILE_A = "oc_detached_profile_a"
        private const val PROFILE_B = "oc_detached_profile_b"
        private const val CONFIG = "detached_rebind_test.json"
        private const val COMPAT = "detached_rebind_compat"
        private const val OWN_SAVE = "detached_rebind_own_save"

        private fun configWith(enabled: Boolean): DetachedConfig {
            val config = DetachedConfig(CONFIG)
            config.initialize(false)
            config.enabled = enabled
            config.save()
            return config
        }

        /**
         * Takes a config out the way Hotwire does at a mod's off, after everything was saved as OneConfig's listener does
         */
        private fun turnOff(config: Config): Off {
            ConfigManager.active().saveAll()
            val manager = ConfigManager.active()
            val tree = config.tree
            val treeId = requireNotNull(tree.id)
            configs().remove(config.id)
            manager.unregister(treeId)
            return DetachedRebindTest.Off {
                configs()[config.id] = config
                trees(manager)[treeId] = tree
            }
        }

        private fun turnOff(compat: Tree): Off {
            ConfigManager.active().saveAll()
            CompatSnapshots.INSTANCE.onProfileSaving(ConfigManager.activeProfile())
            val manager = ConfigManager.active()
            val compatId = requireNotNull(compat.id)
            manager.unregister(compatId)
            known().remove(compatId)
            return DetachedRebindTest.Off {
                known()[compatId] = compat
                trees(manager)[compatId] = compat
            }
        }

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        private fun configs(): MutableMap<String, Config> = read(ConfigManager::class.java, null, "initializedConfigs") as MutableMap<String, Config>

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        private fun known(): MutableMap<String, Tree> = read(CompatSnapshots::class.java, CompatSnapshots.INSTANCE, "known") as MutableMap<String, Tree>

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        private fun trees(manager: ConfigManager): MutableMap<String, Tree> = read(Backend::class.java, manager.backend, "tracked") as MutableMap<String, Tree>

        private fun read(type: Class<*>, target: Any?, name: String): Any {
            val field = type.getDeclaredField(name)
            field.isAccessible = true
            return field.get(target)
        }

        private fun cleanup() {
            configs().remove(CONFIG)
            ConfigManager.active().delete(CONFIG)
            ConfigManager.active().unregister(COMPAT)
            ConfigManager.active().unregister(OWN_SAVE)
            CompatSnapshots.untrack(COMPAT)
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(CONFIG))
            deletePath(ConfigManager.PROFILES_DIR.resolve(PROFILE_A))
            deletePath(ConfigManager.PROFILES_DIR.resolve(PROFILE_B))
        }

        private fun deletePath(path: Path) {
            if (!Files.exists(path)) return
            Files.walk(path).use { stream ->
                for (entry in stream.sorted(Comparator.reverseOrder<Path>()).toList()) {
                    Files.deleteIfExists(entry)
                }
            }
        }
    }
}
