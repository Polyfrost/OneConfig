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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.Color
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsManager
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Regression test for issue #706 where loading a corrupt on-disk value through
 * [Config.initialize] crashed instead of resetting only the offending option
 */
class ConfigResetOnCorruptTest {

    // the options are read through reflection by the config system
    class ResetConfig : Config(ID, "Reset 706", Category.QOL) {
        @Switch(title = "Broken") var broken: Boolean = true
        // corrupt on disk -> must fall back to this default
        @Switch(title = "LoadedTrue") var loadedTrue: Boolean = false
        // valid `true` on disk -> must load
        @Switch(title = "LoadedFalse") var loadedFalse: Boolean = true
        // valid `false` on disk -> must load

        public override fun initialize(byConfigManager: Boolean) {
            super.initialize(byConfigManager)
        }
    }

    @Test
    fun corruptOptionResetsButConfigStillLoads() {
        val dir = ConfigManager.active().folder
        Files.createDirectories(dir)
        val file = dir.resolve(ID)
        val backup = dir.resolve(ID + ".corrupted")
        Files.deleteIfExists(file)
        Files.deleteIfExists(backup)

        // broken is stored as a string which cannot be applied to the boolean option
        Files.write(file,
                "{ \"broken\": \"not_a_bool\", \"loadedTrue\": true, \"loadedFalse\": false }"
                        .toByteArray(StandardCharsets.UTF_8))

        val config = ResetConfig()
        assertDoesNotThrow { config.initialize(true) }

        assertTrue(config.broken, "corrupt option must reset to its default")
        assertTrue(config.loadedTrue, "valid option must load its stored value")
        assertFalse(config.loadedFalse, "valid option must load its stored value")

        assertFalse(Files.exists(backup), "a kept value must not back up the file")

        ConfigManager.active().save(ID)
        val saved = String(Files.readAllBytes(file), StandardCharsets.UTF_8)
        assertTrue(saved.contains("not_a_bool"), "saving must keep the stored value that could not be applied")
        assertTrue(saved.contains("\"loadedTrue\": true"), "saving must still write the loaded options")

        config.tree.getProp("broken")?.setAs(false)
        ConfigManager.active().save(ID)
        val changed = String(Files.readAllBytes(file), StandardCharsets.UTF_8)
        assertFalse(changed.contains("not_a_bool"), "a value set after loading must replace the stored one")
        assertTrue(changed.contains("\"broken\": false"))
    }

    // the options are read through reflection by the config system
    class KeepConfig : Config(KEEP_ID, "Keep backup", Category.QOL) {
        @Switch(title = "Kept") var kept: Boolean = true
        @Switch(title = "Reset") var reset: Boolean = true

        public override fun initialize(byConfigManager: Boolean) {
            super.initialize(byConfigManager)
        }
    }

    @Test
    fun reloadWithKeptValueLeavesFirstBackupUntouched() {
        val dir = ConfigManager.active().folder
        Files.createDirectories(dir)
        val file = dir.resolve(KEEP_ID)
        val backup = dir.resolve(KEEP_ID + ".corrupted")
        Files.deleteIfExists(file)
        Files.deleteIfExists(backup)

        Files.write(file, "{ \"kept\": \"not_a_bool\", \"reset\": { \"on\": false } }".toByteArray(StandardCharsets.UTF_8))
        val first = KeepConfig()
        assertDoesNotThrow { first.initialize(true) }
        assertTrue(first.reset, "a value that is not a scalar must reset")
        assertTrue(Files.exists(backup), "a reset value must back up the file")
        val original = Files.readAllBytes(backup)

        ConfigManager.active().unregister(KEEP_ID)
        val second = KeepConfig()
        assertDoesNotThrow { second.initialize(true) }
        assertArrayEquals(original, Files.readAllBytes(backup), "a reload with only a kept value must leave the backup untouched")
        assertTrue(String(Files.readAllBytes(file), StandardCharsets.UTF_8).contains("not_a_bool"))

        Files.write(file, "{ \"kept\": \"not_a_bool\", \"reset\": [{ \"on\": false }] }".toByteArray(StandardCharsets.UTF_8))
        ConfigManager.active().unregister(KEEP_ID)
        val third = KeepConfig()
        assertDoesNotThrow { third.initialize(true) }
        assertTrue(third.reset)
        assertArrayEquals(original, Files.readAllBytes(backup), "a later reset must not overwrite the first backup")
    }

    enum class Curve {
    FLAT,
    EASE
    }

    // the options are read through reflection by the config system
    class LegacyConfig(id: String) : Config(id, "Legacy format", Category.QOL) {
        @Dropdown(title = "Curve") var curve: Curve = Curve.FLAT
        @Color(title = "Label") var label: PolyColor = PolyColor(0)

        public override fun initialize(byConfigManager: Boolean) {
            super.initialize(byConfigManager)
        }
    }

    @Test
    fun legacyPlainEnumAndColorValuesLoad() {
        val dir = ConfigManager.active().folder
        Files.createDirectories(dir)
        val file = dir.resolve(LEGACY_ID)
        val backup = dir.resolve(LEGACY_ID + ".corrupted")
        Files.deleteIfExists(file)
        Files.deleteIfExists(backup)

        Files.write(file, "{ \"curve\": \"EASE\", \"label\": -12566464 }".toByteArray(StandardCharsets.UTF_8))

        val config = LegacyConfig(LEGACY_ID)
        assertDoesNotThrow { config.initialize(true) }

        assertEquals(Curve.EASE, config.curve)
        assertEquals(0xFF404040.toInt(), config.label.rawArgb)
        assertFalse(Files.exists(backup), "a convertible legacy value must not be reported as corrupt")
    }

    @Test
    fun unreadableFileResetsAndNotifies() {
        val dir = ConfigManager.active().folder
        Files.createDirectories(dir)
        val file = dir.resolve(UNREADABLE_ID)
        val backup = dir.resolve(UNREADABLE_ID + ".corrupted")
        Files.deleteIfExists(file)
        Files.deleteIfExists(backup)

        Files.write(file, "{ \"curve\": \"EASE\",".toByteArray(StandardCharsets.UTF_8))

        val config = LegacyConfig(UNREADABLE_ID)
        assertDoesNotThrow { config.initialize(true) }

        assertEquals(Curve.FLAT, config.curve, "an unreadable file must reset the config to its defaults")
        assertTrue(Files.exists(backup), "the unreadable file must be kept as a backup")
        assertTrue(NotificationsManager.history.any { it.title.startsWith(UNREADABLE_ID) && it.message.contains(UNREADABLE_ID + ".corrupted") },
            "resetting an unreadable file must tell the user where its backup is")
    }

    @Test
    fun legacyOrdinalEnumAndHexColorValuesLoad() {
        val dir = ConfigManager.active().folder
        Files.createDirectories(dir)
        val file = dir.resolve(LEGACY_ORDINAL_ID)
        val backup = dir.resolve(LEGACY_ORDINAL_ID + ".corrupted")
        Files.deleteIfExists(file)
        Files.deleteIfExists(backup)

        Files.write(file, "{ \"curve\": 1, \"label\": \"#404040\" }".toByteArray(StandardCharsets.UTF_8))

        val config = LegacyConfig(LEGACY_ORDINAL_ID)
        assertDoesNotThrow { config.initialize(true) }

        assertEquals(Curve.EASE, config.curve)
        assertEquals(0xFF404040.toInt(), config.label.rawArgb)
        assertFalse(Files.exists(backup), "a convertible legacy value must not be reported as corrupt")
    }

    @Test
    fun unreadableMigrationSourceIsBackedUpNextToIt(@TempDir legacyDir: Path) {
        val name = "migration_source_test.json"
        val legacy = legacyDir.resolve(name)
        val stray = ConfigManager.active().folder.resolve(name + ".corrupted")
        Files.deleteIfExists(stray)
        Files.write(legacy, "{ \"curve\": ".toByteArray(StandardCharsets.UTF_8))

        assertNull(ConfigManager.active().getNoRegister(legacy))

        assertTrue(Files.exists(legacyDir.resolve(name + ".corrupted")), "the unreadable file must be backed up next to itself")
        assertFalse(Files.exists(stray), "the backup must not land in the active profile folder")
    }

    private companion object {

        private const val ID = "reset_test_706.json"

        private const val KEEP_ID = "keep_backup_test.json"

        private const val UNREADABLE_ID = "unreadable_file_test.json"

        private const val LEGACY_ID = "legacy_format_test.json"
        private const val LEGACY_ORDINAL_ID = "legacy_ordinal_test.json"
    }
}
