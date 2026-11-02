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

package org.polyfrost.oneconfig.api.config.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.config.v1.annotations.Color;
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression test for issue #706 where loading a corrupt on-disk value through
 * {@link Config#initialize} crashed instead of resetting only the offending option
 */
public class ConfigResetOnCorruptTest {

    private static final String ID = "reset_test_706.json";

    @SuppressWarnings("unused")
    public static class ResetConfig extends Config {
        @Switch(title = "Broken")
        public boolean broken = true;        // corrupt on disk -> must fall back to this default
        @Switch(title = "LoadedTrue")
        public boolean loadedTrue = false;   // valid `true` on disk -> must load
        @Switch(title = "LoadedFalse")
        public boolean loadedFalse = true;   // valid `false` on disk -> must load

        public ResetConfig() {
            super(ID, "Reset 706", Category.QOL);
        }

        @Override
        public void initialize(boolean byConfigManager) {
            super.initialize(byConfigManager);
        }
    }

    @Test
    void corruptOptionResetsButConfigStillLoads() throws Exception {
        Path dir = ConfigManager.active().getFolder();
        Files.createDirectories(dir);
        Path file = dir.resolve(ID);
        Path backup = dir.resolve(ID + ".corrupted");
        Files.deleteIfExists(file);
        Files.deleteIfExists(backup);

        // broken is stored as a string which cannot be applied to the boolean option
        Files.write(file,
                "{ \"broken\": \"not_a_bool\", \"loadedTrue\": true, \"loadedFalse\": false }"
                        .getBytes(StandardCharsets.UTF_8));

        ResetConfig config = new ResetConfig();
        assertDoesNotThrow(() -> config.initialize(true));

        assertTrue(config.broken, "corrupt option must reset to its default");
        assertTrue(config.loadedTrue, "valid option must load its stored value");
        assertFalse(config.loadedFalse, "valid option must load its stored value");

        assertFalse(Files.exists(backup), "a kept value must not back up the file");

        ConfigManager.active().save(ID);
        String saved = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(saved.contains("not_a_bool"), "saving must keep the stored value that could not be applied");
        assertTrue(saved.contains("\"loadedTrue\": true"), "saving must still write the loaded options");

        config.getTree().getProp("broken").setAs(false);
        ConfigManager.active().save(ID);
        String changed = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertFalse(changed.contains("not_a_bool"), "a value set after loading must replace the stored one");
        assertTrue(changed.contains("\"broken\": false"));
    }

    private static final String KEEP_ID = "keep_backup_test.json";

    @SuppressWarnings("unused")
    public static class KeepConfig extends Config {
        @Switch(title = "Kept")
        public boolean kept = true;
        @Switch(title = "Reset")
        public boolean reset = true;

        public KeepConfig() {
            super(KEEP_ID, "Keep backup", Category.QOL);
        }

        @Override
        public void initialize(boolean byConfigManager) {
            super.initialize(byConfigManager);
        }
    }

    @Test
    void reloadWithKeptValueLeavesFirstBackupUntouched() throws Exception {
        Path dir = ConfigManager.active().getFolder();
        Files.createDirectories(dir);
        Path file = dir.resolve(KEEP_ID);
        Path backup = dir.resolve(KEEP_ID + ".corrupted");
        Files.deleteIfExists(file);
        Files.deleteIfExists(backup);

        Files.write(file, "{ \"kept\": \"not_a_bool\", \"reset\": { \"on\": false } }".getBytes(StandardCharsets.UTF_8));
        KeepConfig first = new KeepConfig();
        assertDoesNotThrow(() -> first.initialize(true));
        assertTrue(first.reset, "a value that is not a scalar must reset");
        assertTrue(Files.exists(backup), "a reset value must back up the file");
        byte[] original = Files.readAllBytes(backup);

        ConfigManager.active().unregister(KEEP_ID);
        KeepConfig second = new KeepConfig();
        assertDoesNotThrow(() -> second.initialize(true));
        assertArrayEquals(original, Files.readAllBytes(backup), "a reload with only a kept value must leave the backup untouched");
        assertTrue(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).contains("not_a_bool"));

        Files.write(file, "{ \"kept\": \"not_a_bool\", \"reset\": [{ \"on\": false }] }".getBytes(StandardCharsets.UTF_8));
        ConfigManager.active().unregister(KEEP_ID);
        KeepConfig third = new KeepConfig();
        assertDoesNotThrow(() -> third.initialize(true));
        assertTrue(third.reset);
        assertArrayEquals(original, Files.readAllBytes(backup), "a later reset must not overwrite the first backup");
    }

    private static final String LEGACY_ID = "legacy_format_test.json";
    private static final String LEGACY_ORDINAL_ID = "legacy_ordinal_test.json";

    public enum Curve { FLAT, EASE }

    @SuppressWarnings("unused")
    public static class LegacyConfig extends Config {
        @Dropdown(title = "Curve")
        public Curve curve = Curve.FLAT;
        @Color(title = "Label")
        public PolyColor label = new PolyColor(0);

        public LegacyConfig(String id) {
            super(id, "Legacy format", Category.QOL);
        }

        @Override
        public void initialize(boolean byConfigManager) {
            super.initialize(byConfigManager);
        }
    }

    @Test
    void legacyPlainEnumAndColorValuesLoad() throws Exception {
        Path dir = ConfigManager.active().getFolder();
        Files.createDirectories(dir);
        Path file = dir.resolve(LEGACY_ID);
        Path backup = dir.resolve(LEGACY_ID + ".corrupted");
        Files.deleteIfExists(file);
        Files.deleteIfExists(backup);

        Files.write(file, "{ \"curve\": \"EASE\", \"label\": -12566464 }".getBytes(StandardCharsets.UTF_8));

        LegacyConfig config = new LegacyConfig(LEGACY_ID);
        assertDoesNotThrow(() -> config.initialize(true));

        assertEquals(Curve.EASE, config.curve);
        assertEquals(0xFF404040, config.label.getRawArgb());
        assertFalse(Files.exists(backup), "a convertible legacy value must not be reported as corrupt");
    }

    private static final String UNREADABLE_ID = "unreadable_file_test.json";

    @Test
    void unreadableFileResetsAndNotifies() throws Exception {
        Path dir = ConfigManager.active().getFolder();
        Files.createDirectories(dir);
        Path file = dir.resolve(UNREADABLE_ID);
        Path backup = dir.resolve(UNREADABLE_ID + ".corrupted");
        Files.deleteIfExists(file);
        Files.deleteIfExists(backup);

        Files.write(file, "{ \"curve\": \"EASE\",".getBytes(StandardCharsets.UTF_8));

        LegacyConfig config = new LegacyConfig(UNREADABLE_ID);
        assertDoesNotThrow(() -> config.initialize(true));

        assertEquals(Curve.FLAT, config.curve, "an unreadable file must reset the config to its defaults");
        assertTrue(Files.exists(backup), "the unreadable file must be kept as a backup");
        assertTrue(NotificationsManager.INSTANCE.getHistory().stream().anyMatch(n ->
                        n.getTitle().startsWith(UNREADABLE_ID) && n.getMessage().contains(UNREADABLE_ID + ".corrupted")),
                "resetting an unreadable file must tell the user where its backup is");
    }

    @Test
    void legacyOrdinalEnumAndHexColorValuesLoad() throws Exception {
        Path dir = ConfigManager.active().getFolder();
        Files.createDirectories(dir);
        Path file = dir.resolve(LEGACY_ORDINAL_ID);
        Path backup = dir.resolve(LEGACY_ORDINAL_ID + ".corrupted");
        Files.deleteIfExists(file);
        Files.deleteIfExists(backup);

        Files.write(file, "{ \"curve\": 1, \"label\": \"#404040\" }".getBytes(StandardCharsets.UTF_8));

        LegacyConfig config = new LegacyConfig(LEGACY_ORDINAL_ID);
        assertDoesNotThrow(() -> config.initialize(true));

        assertEquals(Curve.EASE, config.curve);
        assertEquals(0xFF404040, config.label.getRawArgb());
        assertFalse(Files.exists(backup), "a convertible legacy value must not be reported as corrupt");
    }

    @Test
    void unreadableMigrationSourceIsBackedUpNextToIt(@TempDir Path legacyDir) throws Exception {
        String name = "migration_source_test.json";
        Path legacy = legacyDir.resolve(name);
        Path stray = ConfigManager.active().getFolder().resolve(name + ".corrupted");
        Files.deleteIfExists(stray);
        Files.write(legacy, "{ \"curve\": ".getBytes(StandardCharsets.UTF_8));

        assertNull(ConfigManager.active().getNoRegister(legacy));

        assertTrue(Files.exists(legacyDir.resolve(name + ".corrupted")), "the unreadable file must be backed up next to itself");
        assertFalse(Files.exists(stray), "the backup must not land in the active profile folder");
    }
}
