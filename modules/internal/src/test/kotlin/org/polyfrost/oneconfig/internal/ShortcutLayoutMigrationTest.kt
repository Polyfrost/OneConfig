package org.polyfrost.oneconfig.internal

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.ui.printedKeys
import java.nio.file.Files

class ShortcutLayoutMigrationTest {

    @Test
    fun reboundShortcutsKeepTheirKeyOnce() {
        printedKeys = AZERTY
        EventManager.INSTANCE.post(ScreenOpenEvent(Any()))
        OneConfigConfig().preload()
        profile("shortcuts-rebound", """{"hudUndoKeybind":${stored('A')}}""")
        profile("shortcuts-moved", """{"shortcutsFollowLayout":true,"hudUndoKeybind":${stored('W')}}""")
        try {
            ConfigManager.openProfile("shortcuts-rebound")
            assertTrue(OneConfigConfig.shortcutsFollowLayout)
            assertArrayEquals(intArrayOf('Q'.code), OneConfigConfig.hudUndoKeybind.keyCodes)
            assertArrayEquals(intArrayOf('A'.code), OneConfigConfig.hudUndoKeybind.physicalKeyCodes)
            assertArrayEquals(intArrayOf('W'.code), OneConfigConfig.hudRedoKeybind.physicalKeyCodes)
            assertArrayEquals(intArrayOf('Z'.code), OneConfigConfig.hudRedoKeybind.keyCodes)

            ConfigManager.openProfile("shortcuts-moved")
            assertArrayEquals(intArrayOf('W'.code), OneConfigConfig.hudUndoKeybind.keyCodes)

            ConfigManager.openProfile("shortcuts-rebound")
            assertArrayEquals(intArrayOf('Q'.code), OneConfigConfig.hudUndoKeybind.keyCodes)
        } finally {
            ConfigManager.openProfile("")
            printedKeys = emptyMap()
            EventManager.INSTANCE.post(ScreenOpenEvent(Any()))
        }
    }

    private fun profile(name: String, preferences: String) {
        val folder = Files.createDirectories(ConfigManager.PROFILES_DIR.resolve(name))
        Files.writeString(folder.resolve("oneconfig.json"), preferences)
    }

    private companion object {
        val AZERTY = ('A'..'Z').associate { it.code to it.code } + mapOf('A' to 'Q', 'Q' to 'A', 'Z' to 'W', 'W' to 'Z').map { (symbol, key) -> symbol.code to key.code }

        fun stored(key: Char) = """{"class":"${OneConfigKeybind::class.java.name}","keyCodes":[${key.code}],"mods":2}"""
    }
}
