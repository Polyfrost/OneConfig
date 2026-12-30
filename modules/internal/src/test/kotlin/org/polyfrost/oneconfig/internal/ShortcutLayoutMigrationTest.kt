package org.polyfrost.oneconfig.internal

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.internal.ui.printedKeys
import java.nio.file.Files

class ShortcutLayoutMigrationTest {

    @Test
    fun reboundShortcutsKeepTheirKeyOnce() {
        val file = ConfigManager.active().folder.resolve("oneconfig.json")
        Files.writeString(file, """{"hudUndoKeybind":{"keyCodes":[87],"mods":2},"hudCopyKeybind":{"keyCodes":[87],"mods":4}}""")
        OneConfigConfig().preload()
        assertFalse(OneConfigConfig.shortcutsFollowLayout)

        printedKeys = AZERTY
        EventManager.INSTANCE.post(ScreenOpenEvent(Any()))

        assertTrue(OneConfigConfig.shortcutsFollowLayout)
        assertArrayEquals(intArrayOf('Z'.code), OneConfigConfig.hudUndoKeybind.keyCodes)
        assertArrayEquals(intArrayOf('W'.code), OneConfigConfig.hudUndoKeybind.physicalKeyCodes)
        assertArrayEquals(intArrayOf('W'.code), OneConfigConfig.hudRedoKeybind.physicalKeyCodes)
        assertArrayEquals(intArrayOf('Z'.code), OneConfigConfig.hudRedoKeybind.keyCodes)

        val profile = ConfigManager.PROFILES_DIR.resolve("shortcuts-moved")
        Files.createDirectories(profile)
        Files.writeString(profile.resolve("oneconfig.json"), """{"shortcutsFollowLayout":true,"hudUndoKeybind":{"keyCodes":[87],"mods":2}}""")
        try {
            ConfigManager.openProfile("shortcuts-moved")
            assertArrayEquals(intArrayOf('W'.code), OneConfigConfig.hudUndoKeybind.keyCodes)
        } finally {
            ConfigManager.openProfile("")
            printedKeys = emptyMap()
            EventManager.INSTANCE.post(ScreenOpenEvent(Any()))
        }
    }

    private companion object {
        val AZERTY = ('A'..'Z').associate { it.code to it.code } + mapOf('A' to 'Q', 'Q' to 'A', 'Z' to 'W', 'W' to 'Z').map { (symbol, key) -> symbol.code to key.code }
    }
}
