package org.polyfrost.oneconfig.internal.ui.themes;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.internal.ThemeConfig;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ThemeMigrationTest {
    private static final ThemeConfig CONFIG = new ThemeConfig();

    @Test
    @Order(1)
    void themeLoadBeforeConfigInitKeepsRename() throws Exception {
        Path file = Path.of("config", "themes.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{\"activeTheme\":\"PolyGlass Light\"}");
        ThemeRegistry.INSTANCE.loadFromConfig();
        CONFIG.preload();
        ThemeRegistry.INSTANCE.loadFromConfig();
        assertEquals("Polyfrosted Light", ThemeConfig.activeTheme);
        assertTrue(ThemeConfig.polyfrostedRenameApplied);
    }

    @Test
    @Order(2)
    void profileSwitchRenamesOnlySavedThemes() throws Exception {
        CONFIG.preload();
        Path oldSave = ConfigManager.PROFILES_DIR.resolve("theme-old-save");
        Files.createDirectories(ConfigManager.PROFILES_DIR.resolve("theme-no-save"));
        Files.createDirectories(oldSave);
        Files.writeString(oldSave.resolve("themes.json"), "{\"activeTheme\":\"PolyGlass Dark\"}");
        ThemeConfig.activeTheme = "PolyGlass Dark";
        try {
            ConfigManager.openProfile("theme-no-save");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertEquals("PolyGlass Dark", ThemeConfig.activeTheme);

            ConfigManager.openProfile("theme-old-save");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertEquals("Polyfrosted Dark", ThemeConfig.activeTheme);
        } finally {
            ConfigManager.openProfile("");
        }
    }

    @Test
    @Order(3)
    void eachProfileConvertsItsUiScaleOnce() throws Exception {
        writeProfile("ui-scale-old-save", "{\"uiScale\":120.0,\"preferencesMigrated\":true}");
        try {
            ConfigManager.openProfile("ui-scale-old-save");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertEquals(120f, ThemeConfig.uiScale);
            assertTrue(UiScaleMigrationKt.getUiScaleMigrationPending());
            ThemeConfig.finishUiScaleMigration(140f);
            assertFalse(UiScaleMigrationKt.getUiScaleMigrationPending());

            ConfigManager.openProfile("");
            assertEquals(100f, ThemeConfig.uiScale);

            ConfigManager.openProfile("ui-scale-old-save");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertFalse(UiScaleMigrationKt.getUiScaleMigrationPending());
            assertEquals(140f, ThemeConfig.uiScale);
        } finally {
            ConfigManager.openProfile("");
        }
    }

    @Test
    @Order(4)
    void changingTheUiScaleEndsAWaitingConversion() throws Exception {
        writeProfile("ui-scale-moved", "{\"uiScale\":120.0,\"preferencesMigrated\":true}");
        try {
            ConfigManager.openProfile("ui-scale-moved");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertTrue(UiScaleMigrationKt.getUiScaleMigrationPending());
            ConfigManager.active().get("themes.json").getProp("uiScale").setAsReferential(120f);
            assertTrue(UiScaleMigrationKt.getUiScaleMigrationPending());
            ConfigManager.active().get("themes.json").getProp("uiScale").setAs(110f);
            assertFalse(UiScaleMigrationKt.getUiScaleMigrationPending());
            assertEquals(ThemeConfig.UI_SCALE_DONE, ThemeConfig.uiScaleMigration);
        } finally {
            ConfigManager.openProfile("");
        }
    }

    @Test
    @Order(5)
    void uiScaleWaitsForAMissingCustomTheme() throws Exception {
        writeProfile("ui-scale-custom-theme",
            "{\"activeTheme\":\"custom:missing\",\"uiScale\":120.0,\"preferencesMigrated\":true,\"polyfrostedRenameApplied\":true}");
        try {
            ConfigManager.openProfile("ui-scale-custom-theme");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertFalse(UiScaleMigrationKt.getUiScaleMigrationPending());
            assertEquals(ThemeConfig.UI_SCALE_UNCHECKED, ThemeConfig.uiScaleMigration);
        } finally {
            ConfigManager.openProfile("");
        }
    }

    @Test
    @Order(6)
    void uiScaleIsKeptAtTheDefaultAndInThemesAlreadyOnTheGrid() throws Exception {
        writeProfile("ui-scale-default", "{\"uiScale\":100.0,\"preferencesMigrated\":true}");
        writeProfile("ui-scale-default-waiting", "{\"uiScale\":100.0,\"uiScaleMigration\":1,\"preferencesMigrated\":true}");
        writeProfile("ui-scale-minecraft",
            "{\"activeTheme\":\"Minecraft Dark\",\"uiScale\":120.0,\"preferencesMigrated\":true}");
        try {
            for (String profile : new String[]{"ui-scale-default", "ui-scale-default-waiting", "ui-scale-minecraft"}) {
                ConfigManager.openProfile(profile);
                float saved = ThemeConfig.uiScale;
                ThemeRegistry.INSTANCE.loadFromConfig();
                assertFalse(UiScaleMigrationKt.getUiScaleMigrationPending());
                assertEquals(ThemeConfig.UI_SCALE_DONE, ThemeConfig.uiScaleMigration);
                assertEquals(saved, ThemeConfig.uiScale);
            }
        } finally {
            ConfigManager.openProfile("");
        }
    }

    @Test
    @Order(7)
    void tryingAnotherThemeKeepsTheConversionAcrossProfileSwitches() throws Exception {
        writeProfile("ui-scale-tried-theme", "{\"uiScale\":120.0,\"preferencesMigrated\":true}");
        try {
            ConfigManager.openProfile("ui-scale-tried-theme");
            ThemeRegistry.INSTANCE.loadFromConfig();
            ThemeConfig.activeTheme = "Minecraft Dark";
            ConfigManager.active().save("themes.json");

            ConfigManager.openProfile("");
            ThemeRegistry.INSTANCE.loadFromConfig();
            ConfigManager.openProfile("ui-scale-tried-theme");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertEquals("Minecraft Dark", ThemeConfig.activeTheme);
            assertTrue(UiScaleMigrationKt.getUiScaleMigrationPending());
        } finally {
            ConfigManager.openProfile("");
        }
    }

    @Test
    @Order(8)
    void aProfileWithoutASaveDoesNotConvertTheScaleItTakesOver() throws Exception {
        writeProfile("ui-scale-source", "{\"uiScale\":120.0,\"preferencesMigrated\":true}");
        Files.createDirectories(ConfigManager.PROFILES_DIR.resolve("ui-scale-no-save"));
        Path legacy = Files.createDirectories(ConfigManager.PROFILES_DIR.resolve("ui-scale-legacy-save"));
        Files.writeString(legacy.resolve("oneconfig.json"), "{\"uiScale\":130.0}");
        try {
            ConfigManager.openProfile("ui-scale-source");
            ThemeRegistry.INSTANCE.loadFromConfig();
            ThemeConfig.finishUiScaleMigration(140f);

            ConfigManager.openProfile("ui-scale-no-save");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertEquals(140f, ThemeConfig.uiScale);
            assertFalse(UiScaleMigrationKt.getUiScaleMigrationPending());

            ConfigManager.openProfile("ui-scale-legacy-save");
            ThemeRegistry.INSTANCE.loadFromConfig();
            assertEquals(130f, ThemeConfig.uiScale);
            assertTrue(UiScaleMigrationKt.getUiScaleMigrationPending());
        } finally {
            ConfigManager.openProfile("");
        }
    }

    private static void writeProfile(String name, String themes) throws Exception {
        Path folder = ConfigManager.PROFILES_DIR.resolve(name);
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("themes.json"), themes);
    }
}
