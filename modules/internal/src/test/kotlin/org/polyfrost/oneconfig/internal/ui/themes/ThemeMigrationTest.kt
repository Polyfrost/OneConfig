package org.polyfrost.oneconfig.internal.ui.themes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestMethodOrder
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundEvent
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundService
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundTheme
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import java.nio.file.Files
import java.nio.file.Path

@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class ThemeMigrationTest {

    @Test
    @Order(1)
    fun themeLoadBeforeConfigInitKeepsRename() {
        val file = Path.of("config", "themes.json")
        Files.createDirectories(file.parent)
        Files.writeString(file, "{\"activeTheme\":\"PolyGlass Light\"}")
        ThemeRegistry.loadFromConfig()
        CONFIG.preload()
        ThemeRegistry.loadFromConfig()
        assertEquals("Polyfrosted Light", ThemeConfig.activeTheme)
        assertTrue(ThemeConfig.polyfrostedRenameApplied)
    }

    @Test
    @Order(2)
    fun profileSwitchRenamesSavedThemes() {
        CONFIG.preload()
        val oldSave = ConfigManager.PROFILES_DIR.resolve("theme-old-save")
        Files.createDirectories(ConfigManager.PROFILES_DIR.resolve("theme-no-save"))
        Files.createDirectories(oldSave)
        Files.writeString(oldSave.resolve("themes.json"), "{\"activeTheme\":\"PolyGlass Light\"}")
        ThemeConfig.activeTheme = "PolyGlass Dark"
        try {
            ConfigManager.openProfile("theme-no-save")
            ThemeRegistry.loadFromConfig()
            assertEquals("Polyfrosted Dark", ThemeConfig.activeTheme, "a profile without a saved theme uses the default one")

            ConfigManager.openProfile("theme-old-save")
            ThemeRegistry.loadFromConfig()
            assertEquals("Polyfrosted Light", ThemeConfig.activeTheme)
        } finally {
            ConfigManager.openProfile("")
        }
    }

    @Test
    @Order(3)
    fun keptSettingsLoadTheirSavedValues() {
        CONFIG.preload()
        val profile = Files.createDirectories(ConfigManager.PROFILES_DIR.resolve("theme-kept-settings"))
        Files.writeString(
            profile.resolve("themes.json"),
            """{"pageOpacity":70.0,"sidebarOpacity":20.0,"showOpeningPageAnimation":true,"preferencesMigrated":true}""",
        )
        try {
            ConfigManager.openProfile("theme-kept-settings")
            assertEquals(70f, ThemeConfig.pageOpacity)
            assertEquals(20f, ThemeConfig.sidebarOpacity)
            assertTrue(ThemeConfig.showOpeningPageAnimation)
        } finally {
            ConfigManager.openProfile("")
        }
    }

    @Test
    @Order(4)
    fun profileWithAnotherSoundThemeStopsTheOldAmbience() {
        CONFIG.preload()
        val profile = Files.createDirectories(ConfigManager.PROFILES_DIR.resolve("theme-other-sounds"))
        Files.writeString(profile.resolve("themes.json"), """{"soundTheme":${ThemeConfig.SOUND_THEME_MINECRAFT}}""")
        ThemeConfig.soundTheme = ThemeConfig.SOUND_THEME_ONECONFIG
        RecordingSounds.ambience.clear()
        try {
            UiSounds.acquireAmbience()
            ConfigManager.openProfile("theme-other-sounds")
            UiSounds.refreshAmbience()
            assertEquals(listOf("start MODERN", "stop", "start MINECRAFT"), RecordingSounds.ambience.take(3))
        } finally {
            UiSounds.releaseAmbience()
            ConfigManager.openProfile("")
            ThemeConfig.soundTheme = ThemeConfig.SOUND_THEME_MATCH
        }
    }

    class RecordingSounds : UiSoundService {
        override fun play(event: UiSoundEvent, theme: UiSoundTheme, volume: Float) = Unit

        override fun startAmbience(theme: UiSoundTheme, volume: Float) {
            ambience += "start $theme"
        }

        override fun stopAmbience(setDucking: Boolean) {
            ambience += "stop"
        }

        companion object {
            val ambience = mutableListOf<String>()
        }
    }

    private companion object {
        private val CONFIG = ThemeConfig()
    }
}
