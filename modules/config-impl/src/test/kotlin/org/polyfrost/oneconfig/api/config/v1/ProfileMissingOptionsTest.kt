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
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.Include
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import java.awt.Dimension
import java.nio.file.Files
import java.nio.file.Path

/**
 * An option that the opened profile has nothing stored for gets its default instead of keeping the value of the
 * profile that was active before
 */
class ProfileMissingOptionsTest {
    // snapshots stay on disk between test runs
    private val compat = "missing_options_compat_" + System.nanoTime()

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
        ConfigManager.active().unregister(compat)
        CompatSnapshots.untrack(compat)
    }

    @Test
    fun missingOptionsGetTheirDefaults() {
        val config = changedConfig()
        val stored = storeInProfile("""{ "speed": 7 }""")

        ConfigManager.openProfile(PROFILE)

        assertEquals(7, config.speed)
        assertFalse(config.enabled)
        assertArrayEquals(intArrayOf(1, 2), config.numbers)
        assertNull(config.name)
        assertEquals("""{ "speed": 7 }""", Files.readString(stored), "nothing is written until something saves the config")

        ConfigManager.openProfile("")
        assertTrue(config.enabled, "the other profile keeps its own values")
        assertArrayEquals(intArrayOf(3), config.numbers)
        assertEquals("changed", config.name)
    }

    @Test
    fun aProfileWithoutTheFileGetsTheDefaults() {
        val config = changedConfig()
        Files.createDirectories(ConfigManager.profileDir(PROFILE))

        ConfigManager.openProfile(PROFILE)

        assertEquals(1, config.speed)
        assertFalse(config.enabled)
        assertNull(config.name)
    }

    @Test
    fun aMissingMigrationMarkerRunsTheMigrationAgain() {
        val config = MigratingConfig()
        config.initialize(false)
        assertEquals(2, config.version)
        storeInProfile("""{ "legacySwitch": true }""")

        ConfigManager.openProfile(PROFILE)

        assertEquals(1, config.mode, "the old switch of this profile was migrated")
        assertEquals(2, config.version)
        ConfigManager.openProfile("")
        assertEquals(0, config.mode)
    }

    @Test
    fun aValueTheConfigSetsForThisLoadIsKept() {
        val config = MarkingConfig()
        config.initialize(false)
        assertTrue(config.isNew)
        storeInProfile("{}")

        ConfigManager.openProfile(PROFILE)

        assertFalse(config.isNew)
    }

    @Test
    fun aConfigItsModSavesItselfKeepsItsValues() {
        val config = changedConfig()
        config.getTree().addMetadata("custom_save", Runnable { })
        Files.createDirectories(ConfigManager.profileDir(PROFILE))

        ConfigManager.openProfile(PROFILE)

        assertEquals(5, config.speed)
    }

    @Test
    fun aRegisteredTreeGetsDefaultsAndItsCallbacks() {
        val speed = Properties.simple("speed", null, null, 1)
        val same = Properties.simple("same", null, null, 1)
        val name = Properties.simple("name", null, null, null, String::class.java)
        val nested = Properties.simple("nested", null, null, 1)
        ConfigManager.active().register(Tree.tree(CONFIG).put(speed, same, name, Tree.tree("sub").put(nested)))
        val speedCalls = ArrayList<Int>()
        val sameCalls = ArrayList<Int>()
        speed.addCallback { speedCalls.add(it) && false }
        same.addCallback { sameCalls.add(it) && false }
        speed.set(5)
        name.set("changed")
        nested.set(5)
        speedCalls.clear()
        storeInProfile("{}")

        repeat(2) {
            ConfigManager.openProfile(PROFILE)
            assertEquals(1, speed.get())
            assertNull(name.get())
            assertEquals(1, nested.get())
            ConfigManager.openProfile("")
            assertEquals(5, speed.get())
            assertEquals(5, nested.get())
            assertEquals("changed", name.get())
        }

        assertEquals(listOf(1, 5, 1, 5), speedCalls)
        assertEquals(listOf(1, 1, 1), sameCalls, "only when it is stored, which it is after the first time")
    }

    @Test
    fun callbacksSeeTheDefaultUsedForAnObjectOfAnotherType() {
        val option = Properties.simple("option", null, null, false)
        ConfigManager.active().register(Tree.tree(CONFIG).put(option))
        option.set(true)
        val calls = ArrayList<Boolean>()
        option.addCallback { calls.add(it) && false }
        val stored = storeInProfile("""{ "option": { "class": "${Mode::class.java.name}", "value": "A" } }""")

        ConfigManager.openProfile(PROFILE)

        assertEquals(false, option.get())
        assertEquals(listOf(false), calls)
        ConfigManager.openProfile("")
        assertTrue(Files.readString(stored).contains("Mode"), "the stored object is kept")
    }

    @Test
    fun aCallbackThatSavesDoesNotClearATreeInANewProfile() {
        val name = Properties.simple("name", null, null, null, String::class.java)
        val tree = Tree.tree(CONFIG).put(name)
        ConfigManager.active().register(tree)
        name.addCallback { ConfigManager.active().save(tree) && false }
        name.set("old")

        ConfigManager.createProfile(PROFILE)
        assertSame(name, tree.getProp("name"))
        assertNull(name.get())

        name.set("new")
        ConfigManager.openProfile("")
        assertEquals("old", name.get())
        ConfigManager.openProfile(PROFILE)
        assertEquals("new", name.get())
    }

    @Test
    fun callbacksSeeTheDefaultUsedForAnUnreadableObject() {
        val option = Properties.simple("option", null, null, Dimension(1, 1))
        ConfigManager.active().register(Tree.tree(CONFIG).put(option))
        option.set(Dimension(9, 9))
        val calls = ArrayList<Dimension>()
        option.addCallback { calls.add(it) && false }
        storeInProfile("""{ "option": { "class": "gone.Size", "width": 5 } }""")

        ConfigManager.openProfile(PROFILE)

        assertEquals(listOf(Dimension(1, 1)), calls)
    }

    @Test
    fun arraysTellTheirCallbacksOnlyAboutChanges() {
        val names = Properties.simple("names", null, null, arrayOf("a"))
        ConfigManager.active().register(Tree.tree(CONFIG).put(names))
        var calls = 0
        names.addCallback { calls++ < 0 }

        for ((old, expected) in listOf(arrayOf("a") to 0, arrayOf("b") to 1)) {
            names.set(old)
            storeInProfile("{}")
            calls = 0
            ConfigManager.openProfile(PROFILE)
            assertArrayEquals(arrayOf("a"), names.get())
            assertEquals(expected, calls)
            ConfigManager.openProfile("")
        }
    }

    @Test
    fun aPresetsCallbackDoesNotMakeTheResultDependOnTheOldProfile() {
        val size = Properties.simple("size", null, null, 1)
        val preset = Properties.simple("preset", null, null, 1)
        ConfigManager.active().register(Tree.tree(CONFIG).put(size, preset))
        preset.addCallback { size.set(2) && false }

        for (old in listOf(1, 5)) {
            preset.set(old)
            size.set(1)
            storeInProfile("{}")
            ConfigManager.openProfile(PROFILE)
            assertEquals(listOf(1, 1), listOf(size.get(), preset.get()), "coming from preset $old")
            ConfigManager.openProfile("")
        }
    }

    @Test
    fun aCallbackThatSavesKeepsTheStoredValues() {
        val missing = Properties.simple("missing", null, null, 1)
        val kept = Properties.simple("kept", null, null, 1)
        val tree = Tree.tree(CONFIG).put(missing, kept)
        ConfigManager.active().register(tree)
        missing.addCallback { ConfigManager.active().save(tree) && false }
        missing.set(55)
        kept.set(55)
        val stored = storeInProfile("""{ "kept": 99 }""")

        ConfigManager.openProfile(PROFILE)
        ConfigManager.active().backend.flushWrites()

        val saved = NightConfigSerializer.JSON.deserialize(Files.readString(stored))
        assertEquals(99, saved.getProp("kept").get())
        assertEquals(1, saved.getProp("missing").get(), "the save still happens")
    }

    @Test
    fun aKeybindStaysTheSameObject() {
        val bind = OneConfigKeybind(intArrayOf(4), null, 0, 0L) { true }
        val option = Properties.simple("bind", null, null, bind)
        ConfigManager.active().register(Tree.tree(CONFIG).put(option))
        var calls = 0
        option.addCallback { calls++ < 0 }

        for ((key, expected) in listOf(4 to 0, 5 to 1)) {
            bind.keyCodes = intArrayOf(key)
            storeInProfile("{}")
            calls = 0
            ConfigManager.openProfile(PROFILE)
            assertSame(bind, option.get(), "it has the action")
            assertArrayEquals(intArrayOf(4), bind.keyCodes)
            assertEquals(expected, calls)
            ConfigManager.openProfile("")
        }
    }

    @Test
    fun anUnknownKeyStaysInItsProfile() {
        val bind = OneConfigKeybind(null, null, 0, 0L) { true }
        ConfigManager.active().register(Tree.tree(CONFIG).put(Properties.simple("bind", null, null, bind)))
        ConfigManager.createProfile(PROFILE)
        val root = ConfigManager.profileDir("").resolve(CONFIG)
        Files.writeString(root, """{ "bind": { "class": "${OneConfigKeybind::class.java.name}", "keyCodes": ["key.keyboard.nonsense"] } }""")
        ConfigManager.openProfile("")
        assertTrue(bind.hasUnresolvedInputs)
        val stored = storeInProfile("{}")

        ConfigManager.openProfile(PROFILE)
        ConfigManager.openProfile("")

        assertFalse(Files.readString(stored).contains("nonsense"))
        assertTrue(Files.readString(root).contains("nonsense"))
    }

    @Test
    fun aKeybindWithoutADefaultStaysTheSameObject() {
        val option = Properties.simple("bind", null, null, null, OneConfigKeybind::class.java)
        ConfigManager.active().register(Tree.tree(CONFIG).put(option))
        val bind = OneConfigKeybind(intArrayOf(5), null, 0, 0L) { true }
        option.set(bind)
        ConfigManager.createProfile(PROFILE)
        assertSame(bind, option.get(), "it is registered, so it would stay active without the option")
        assertFalse(bind.isBound)

        bind.keyCodes = intArrayOf(7)
        for ((profile, key) in listOf("" to 5, PROFILE to 7, "" to 5)) {
            ConfigManager.openProfile(profile)
            assertSame(bind, option.get())
            assertArrayEquals(intArrayOf(key), bind.keyCodes)
        }
    }

    @Test
    fun aConstantDoesNotStopTheOtherOptions() {
        val config = ConstantConfig()
        config.initialize(false)
        config.speed = 5
        config.save()
        storeInProfile("""{ "speed": 7 }""")

        ConfigManager.openProfile(PROFILE)

        assertEquals(7, config.speed)
    }

    @Test
    fun anUnreadableValueUsesTheDefaultAndStaysInTheFile() {
        val config = changedConfig()
        val stored = storeInProfile("""{ "size": { "class": "gone.Size", "width": 5 }, "mode": "GONE" }""")

        ConfigManager.openProfile(PROFILE)
        assertEquals(Dimension(1, 1), config.size)
        assertEquals(Mode.A, config.mode)

        config.save()
        ConfigManager.active().saveAll()
        assertTrue(Files.readString(stored).contains("gone.Size"))
        assertTrue(Files.readString(stored).contains("GONE"))
        ConfigManager.openProfile("")
        assertEquals(Dimension(9, 9), config.size)
        assertEquals(Mode.B, config.mode)
    }

    @Test
    fun aCompatOptionTheProfileDoesNotHaveGetsItsDefault() {
        CompatSnapshots.register(Tree.tree(compat).put(Properties.simple("old", null, null, 1)))
        ConfigManager.createProfile(PROFILE)
        ConfigManager.openProfile("")
        // the mod got a new option, and the player already changed both
        val old = Properties.simple("old", null, null, 6).also { it.addMetadata("default", 1) }
        val new = Properties.simple("new", null, null, 5).also { it.addMetadata("default", 2) }
        CompatSnapshots.register(Tree.tree(compat).put(old, new))
        assertEquals(5, new.get(), "the value the mod has is kept at first")

        ConfigManager.openProfile(PROFILE)
        assertEquals(1, old.get())
        assertEquals(2, new.get())
        val snapshot = ConfigManager.profileDir(PROFILE).resolve(CompatSnapshotStore.FILE_NAME)
        assertFalse(Files.readString(snapshot).contains("path:new"), "nothing is written until something saves the profile")

        ConfigManager.openProfile("")
        assertEquals(6, old.get())
        assertEquals(5, new.get())
    }

    @Test
    fun anUnreadableCompatValueUsesTheDefaultAndStaysInTheProfile() {
        val mode = Properties.simple("mode", null, null, Mode.A)
        CompatSnapshots.register(Tree.tree(compat).put(mode))
        mode.set(Mode.B)
        val snapshot = storeCompat(""""path:mode": { "class": "gone.Mode", "value": "X" }""")

        ConfigManager.openProfile(PROFILE)
        assertEquals(Mode.A, mode.get())

        ConfigManager.openProfile("")
        assertEquals(Mode.B, mode.get())
        assertTrue(Files.readString(snapshot).contains("gone.Mode"))
    }

    @Test
    fun aCompatTextGetsItsEmptyDefault() {
        val text = Properties.simple("text", null, null, "old").also { it.addMetadata("default", "") }
        CompatSnapshots.register(Tree.tree(compat).put(text))
        storeCompat("")

        ConfigManager.openProfile(PROFILE)
        assertEquals("", text.get())

        ConfigManager.openProfile("")
        assertEquals("old", text.get())
    }

    @Test
    fun aCompatOptionChangedByAnotherOneKeepsItsStoredValue() {
        val preset = Properties.simple("preset", null, null, 1)
        val before = Properties.simple("before", null, null, 1)
        val after = Properties.simple("after", null, null, 1)
        CompatSnapshots.register(Tree.tree(compat).put(before, preset, after))
        preset.addCallback {
            before.set(2)
            after.set(2)
        }
        preset.set(5)
        storeCompat(""""path:before": 9, "path:after": 9""")

        repeat(2) {
            ConfigManager.openProfile(PROFILE)
            assertEquals(listOf(1, 9, 9), listOf(preset.get(), before.get(), after.get()))
            ConfigManager.openProfile("")
        }
    }

    @Test
    fun anUnreadableCompatValueChangedByACallbackStaysInTheProfile() {
        val mode = Properties.simple("mode", null, null, Mode.A)
        val missing = Properties.simple("missing", null, null, 1)
        val preset = Properties.simple("preset", null, null, 1)
        CompatSnapshots.register(Tree.tree(compat).put(mode, missing, preset))
        preset.addCallback {
            mode.set(Mode.B)
            missing.set(2)
        }
        preset.set(5)
        val snapshot = storeCompat(""""path:mode": { "class": "gone.Mode", "value": "X" }""")

        ConfigManager.openProfile(PROFILE)
        assertEquals(Mode.A, mode.get())
        assertEquals(1, missing.get())

        ConfigManager.openProfile("")
        assertTrue(Files.readString(snapshot).contains("gone.Mode"))
    }

    @Test
    fun aCompatValueTheModPartlyTakesStaysInTheProfile() {
        var names = listOf("A")
        // a class literal can't have type arguments
        @Suppress("UNCHECKED_CAST") val type = List::class.java as Class<List<String>>
        val option = Properties.functional({ names }, { value: List<String> -> names = value - "GONE" }, "names", null, null, type)
        CompatSnapshots.register(Tree.tree(compat).put(option))
        option.set(listOf("B"))
        val snapshot = storeCompat(""""path:names": ["B", "GONE"]""")

        ConfigManager.openProfile(PROFILE)
        assertEquals(listOf("B"), names)

        ConfigManager.openProfile("")
        assertTrue(Files.readString(snapshot).contains("GONE"))
    }

    @Test
    fun aCompatValueTheModIgnoresUsesTheDefaultAndStaysInTheProfile() {
        var choice = 0
        val option = Properties.functional({ choice }, { value: Int -> if (value < 3) choice = value }, "choice", null, null, Int::class.javaObjectType)
        CompatSnapshots.register(Tree.tree(compat).put(option))
        option.set(1)
        val snapshot = storeCompat(""""path:choice": 5""")

        ConfigManager.openProfile(PROFILE)
        assertEquals(0, choice)

        ConfigManager.openProfile("")
        assertEquals(1, choice)
        assertTrue(Files.readString(snapshot).contains("5"))
    }

    @Test
    fun aCompatConfigFirstSeenAfterASwitchDoesNotBringTheOldProfilesValues() {
        ConfigManager.createProfile(PROFILE)
        val option = Properties.simple("option", null, null, 77).also { it.addMetadata("default", 8) }

        CompatSnapshots.register(Tree.tree(compat).put(option))
        assertEquals(8, option.get())

        ConfigManager.openProfile("")
        assertEquals(77, option.get(), "the profile the game started with keeps them")
    }

    @Test
    fun aCompatConfigFirstSeenAfterASwitchKeepsWhatTheOldProfileHasStored() {
        val root = ConfigManager.profileDir("").resolve(CompatSnapshotStore.FILE_NAME)
        val store = CompatSnapshots::class.java.getDeclaredField("store").also { it.isAccessible = true }.get(CompatSnapshots.INSTANCE) as CompatSnapshotStore
        store.putValue("", compat, "path:stored", 7)
        ConfigManager.createProfile(PROFILE)
        val stored = Properties.simple("stored", null, null, 1)
        val other = Properties.simple("other", null, null, 77).also { it.addMetadata("default", 8) }

        CompatSnapshots.register(Tree.tree(compat).put(stored, other))
        assertEquals(8, other.get())
        assertTrue(Files.readString(root).contains("77"), "written before the live value was replaced")

        ConfigManager.openProfile("")
        assertEquals(7, stored.get())
        assertEquals(77, other.get())
    }

    @Test
    fun aCompatTreeThatMissedASwitchIsNotResetAsAWhole() {
        val option = Properties.simple("option", null, null, 5).also { it.addMetadata("default", 1) }
        val tree = Tree.tree(compat).put(option)
        var resets = 0
        tree.addMetadata(CompatSnapshots.CUSTOM_RESET_METADATA, Runnable { resets++ })
        CompatSnapshots.register(tree)

        CompatSnapshots.INSTANCE.applyOrReset(tree)

        assertEquals(0, resets, "a reset could change settings that OneConfig doesn't know and can't restore")
    }

    @Test
    fun aCompatColorComesFromTheProfile() {
        val color = Properties.simple("color", null, null, PolyColor.rgba(1, 2, 3, 4))
        CompatSnapshots.register(Tree.tree(compat).put(color))
        ConfigManager.createProfile(PROFILE)
        color.set(PolyColor.rgba(5, 6, 7, 8))
        ConfigManager.openProfile("")
        color.set(PolyColor.rgba(9, 9, 9, 9))

        ConfigManager.openProfile(PROFILE)
        assertEquals(PolyColor.rgba(5, 6, 7, 8), color.get())
    }

    @Test
    fun anUnreadableCompatColorStaysInTheProfile() {
        val color = Properties.simple("color", null, null, PolyColor.rgba(1, 2, 3, 4))
        CompatSnapshots.register(Tree.tree(compat).put(color))
        color.set(PolyColor.rgba(5, 6, 7, 8))
        val snapshot = storeCompat(""""path:color": { "class": "gone.Color", "value": 1 }""")

        ConfigManager.openProfile(PROFILE)
        assertEquals(PolyColor.rgba(1, 2, 3, 4), color.get())

        ConfigManager.openProfile("")
        assertEquals(PolyColor.rgba(5, 6, 7, 8), color.get())
        assertTrue(Files.readString(snapshot).contains("gone.Color"))
    }

    private fun storeCompat(values: String): Path = Files.writeString(
        Files.createDirectories(ConfigManager.profileDir(PROFILE)).resolve(CompatSnapshotStore.FILE_NAME),
        """{ "$compat": { $values } }""",
    )

    enum class Mode { A, B }

    private class MissingConfig : Config(CONFIG, "Missing Options Test", Category.OTHER) {
        @Include var enabled: Boolean = false
        @Include var speed: Int = 1
        @Include var numbers: IntArray = intArrayOf(1, 2)
        @Include var name: String? = null
        @Include var size: Dimension = Dimension(1, 1)
        @Include var mode: Mode = Mode.A
    }

    private class ConstantConfig : Config(CONFIG, "Constant Test", Category.OTHER) {
        @Include var speed: Int = 1

        companion object {
            @Include const val version: Int = 3
        }
    }

    // like a config that only migrates what an older version saved
    private class MarkingConfig : Config(CONFIG, "Marking Test", Category.OTHER) {
        @Include var isNew: Boolean = false

        public override fun initialize(byConfigManager: Boolean) {
            isNew = !Files.exists(ConfigManager.active().folder.resolve(id))
            super.initialize(byConfigManager)
        }
    }

    private class MigratingConfig : Config(CONFIG, "Missing Marker Test", Category.OTHER) {
        @Include var legacySwitch: Boolean = false
        @Include var mode: Int = 0
        @Include var version: Int = 0

        override fun onInitialized(tree: Tree) {
            if (version >= 2) return
            if (legacySwitch) mode = 1
            version = 2
            save()
        }
    }

    private companion object {
        private const val PROFILE = "oc_missing_options_profile"
        private const val CONFIG = "missing_options_test.json"

        private fun changedConfig(): MissingConfig = MissingConfig().apply {
            initialize(false)
            enabled = true
            speed = 5
            numbers = intArrayOf(3)
            name = "changed"
            size = Dimension(9, 9)
            mode = Mode.B
            save()
        }

        private fun storeInProfile(json: String): Path =
            Files.writeString(Files.createDirectories(ConfigManager.profileDir(PROFILE)).resolve(CONFIG), json)

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        private fun cleanup() {
            val configs = ConfigManager::class.java.getDeclaredField("initializedConfigs").also { it.isAccessible = true }
            (configs.get(null) as MutableMap<String, Config>).remove(CONFIG)
            ConfigManager.active().unregister(CONFIG)
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(CONFIG))
            if (PROFILE in ConfigManager.profiles()) ConfigManager.deleteProfile(PROFILE)
        }
    }
}
