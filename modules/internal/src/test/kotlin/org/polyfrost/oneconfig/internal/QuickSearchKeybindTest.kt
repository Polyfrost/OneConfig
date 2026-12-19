package org.polyfrost.oneconfig.internal

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.KeyInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.ui.components.settings.writeKeybind

class QuickSearchKeybindTest {
    @Test
    fun clearingQuickSearchReleasesItsKeyImmediately() {
        val config = OneConfigConfig().apply { preload() }
        val prop = config.tree.getProp("minimalMenuKeybind")
        val keys = Platform.compatibility().keys()
        val backslash = keys.keyBackslash
        val presses = mutableListOf<String>()
        val other = OneConfigKeybind(intArrayOf(backslash), null, KeyModifiers.NONE, 0L) { pressed ->
            if (pressed) presses += "other"
            true
        }
        OneConfigConfig.setMinimalOpenAction { pressed ->
            if (pressed) presses += "search"
            true
        }
        try {
            tap(backslash)
            assertEquals(listOf("search"), presses)

            writeKeybind(prop, null, null, KeyModifiers.NONE)
            tap(backslash)
            assertEquals(listOf("search"), presses)

            KeybindManager.register(other)
            tap(backslash)
            assertEquals(listOf("search", "other"), presses)

            presses.clear()
            writeKeybind(prop, intArrayOf(keys.keyG), null, KeyModifiers.NONE)
            tap(backslash)
            assertEquals(listOf("other"), presses)
            tap(keys.keyG)
            assertEquals(listOf("other", "search"), presses)
            writeKeybind(prop, null, null, KeyModifiers.NONE)
            tap(keys.keyG)
            assertEquals(listOf("other", "search"), presses)
        } finally {
            KeybindManager.unregister(other)
            OneConfigConfig.setMinimalOpenAction(null)
            writeKeybind(prop, intArrayOf(backslash), null, KeyModifiers.NONE)
        }
    }

    private fun tap(code: Int) {
        EventManager.INSTANCE.post(KeyInputEvent(code, 0.toChar(), KeyInputEvent.PRESSED))
        EventManager.INSTANCE.post(TickEvent.End.INSTANCE)
        EventManager.INSTANCE.post(KeyInputEvent(code, 0.toChar(), KeyInputEvent.RELEASED))
        EventManager.INSTANCE.post(TickEvent.End.INSTANCE)
    }
}
