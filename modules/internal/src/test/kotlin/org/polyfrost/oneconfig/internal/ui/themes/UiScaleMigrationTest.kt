package org.polyfrost.oneconfig.internal.ui.themes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.internal.ThemeConfig
import java.nio.file.Files

class UiScaleMigrationTest {
    private val exact1440p = 1.6564f
    private val grid1440p = 20f / 14f

    @Test
    fun `a custom scale keeps the size of the menu`() {
        assertEquals(140f, migratedUiScale(120f, exact1440p, grid1440p))
        assertEquals(95f, migratedUiScale(80f, exact1440p, grid1440p))
    }

    @Test
    fun `the default scale is kept`() {
        assertEquals(100f, migratedUiScale(100f, exact1440p, grid1440p))
    }

    @Test
    fun `a scale is kept when both fits match`() {
        assertEquals(120f, migratedUiScale(120f, 0.5526f, 0.5526f))
    }

    @Test
    fun `the result stays inside the slider`() {
        assertEquals(200f, migratedUiScale(190f, exact1440p, grid1440p))
    }

    @Test
    fun `each profile is converted once`() {
        val config = ThemeConfig.INSTANCE ?: ThemeConfig()
        config.preload()
        val folder = ConfigManager.PROFILES_DIR.resolve("ui-scale-old-save")
        Files.createDirectories(folder)
        Files.write(folder.resolve("themes.json"), """{"uiScale":120.0,"preferencesMigrated":true}""".toByteArray())
        try {
            ConfigManager.openProfile("ui-scale-old-save")
            assertFalse(ThemeConfig.uiScaleMigrated)
            assertTrue(uiScaleMigrationPending)
            assertEquals(120f, ThemeConfig.uiScale)
            ThemeConfig.finishUiScaleMigration(140f)
            assertFalse(uiScaleMigrationPending)

            ConfigManager.openProfile("")
            assertFalse(ThemeConfig.uiScaleMigrated)
            assertTrue(uiScaleMigrationPending)

            ConfigManager.openProfile("ui-scale-old-save")
            assertTrue(ThemeConfig.uiScaleMigrated)
            assertFalse(uiScaleMigrationPending)
            assertEquals(140f, ThemeConfig.uiScale)
        } finally {
            ConfigManager.openProfile("")
        }
    }
}
