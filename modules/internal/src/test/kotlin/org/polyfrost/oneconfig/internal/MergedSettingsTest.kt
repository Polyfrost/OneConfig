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
    fun sidebarFollowsPageOpacity() {
        assertEquals(0f, ThemeConfig.sidebarOpacityFor(0f))
        assertEquals(40f, ThemeConfig.sidebarOpacityFor(44f), 0.01f)
        assertEquals(80f, ThemeConfig.sidebarOpacityFor(88f), 0.01f)
        assertEquals(90f, ThemeConfig.sidebarOpacityFor(94f), 0.01f)
        assertEquals(100f, ThemeConfig.sidebarOpacityFor(100f))
    }

    private fun profile(name: String, preferences: String) {
        val folder = Files.createDirectories(ConfigManager.PROFILES_DIR.resolve(name))
        Files.writeString(folder.resolve("oneconfig.json"), preferences)
    }

    private companion object {
        private val CONFIG = OneConfigConfig()
    }
}
