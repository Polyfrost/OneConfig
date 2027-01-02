package org.polyfrost.oneconfig.internal

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import java.nio.file.Files

class MergedSettingsTest {

    @Test
    fun uiSoundsTurnOffOnlyWhenEveryOldSwitchWasOff() {
        CONFIG.preload()
        profile("sounds-all-off", """{"enableUIMenuSounds":false,"enableUIClickSounds":false,"enableUISliderSounds":false,"enableHudEditorSounds":false}""")
        profile("sounds-one-off", """{"enableUISliderSounds":false}""")
        try {
            ConfigManager.openProfile("sounds-all-off")
            assertFalse(OneConfigConfig.enableUISounds)

            ConfigManager.openProfile("sounds-one-off")
            assertTrue(OneConfigConfig.enableUISounds)

            // turning the sounds back on has to stick, so the old switches may only count once
            ConfigManager.openProfile("sounds-all-off")
            OneConfigConfig.enableUISounds = true
            CONFIG.save()
            ConfigManager.openProfile("sounds-one-off")
            ConfigManager.openProfile("sounds-all-off")
            assertTrue(OneConfigConfig.enableUISounds)
        } finally {
            ConfigManager.openProfile("")
        }
    }

    @Test
    fun keptSettingsLoadTheirSavedValues() {
        CONFIG.preload()
        profile("kept-settings", """{"searchDistance":0,"hudToggleAllHoldThreshold":900.0}""")
        try {
            ConfigManager.openProfile("kept-settings")
            assertEquals(0, OneConfigConfig.searchDistance)
            assertEquals(900f, OneConfigConfig.hudToggleAllHoldThreshold)
        } finally {
            ConfigManager.openProfile("")
        }
    }

    private fun profile(name: String, preferences: String) {
        val folder = Files.createDirectories(ConfigManager.PROFILES_DIR.resolve(name))
        Files.writeString(folder.resolve("oneconfig.json"), preferences)
    }

    private companion object {
        private val CONFIG = OneConfigConfig()
    }
}
