package org.polyfrost.oneconfig.internal.ui.hud.screens

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.KeyInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.api.event.v1.events.WindowFocusEvent
import org.polyfrost.oneconfig.internal.ui.printedKeys

class EditorToggleKeyTest {
    private val grid = EditorToggleKey('G'.code)

    @AfterEach
    fun reset() {
        EventManager.INSTANCE.post(WindowFocusEvent.Lost.INSTANCE)
        use(emptyMap())
    }

    @Test
    fun followsTheLayout() {
        use(mapOf('G'.code to 'U'.code, 'I'.code to 'G'.code))
        send('G', KeyInputEvent.PRESSED)
        assertFalse(grid.pressed())
        send('U', KeyInputEvent.PRESSED)
        assertTrue(grid.pressed())
    }

    @Test
    fun keepsItsPositionWithoutLatinLetters() {
        use(emptyMap())
        send('G', KeyInputEvent.PRESSED)
        assertTrue(grid.pressed())
    }

    @Test
    fun onePressCountsOnceUntilTheKeyIsReleased() {
        use(emptyMap())
        send('G', KeyInputEvent.PRESSED)
        assertTrue(grid.pressed())
        send('H', KeyInputEvent.PRESSED)
        assertFalse(grid.pressed())
        send('G', KeyInputEvent.RELEASED)
        assertFalse(grid.pressed())
        send('G', KeyInputEvent.PRESSED)
        assertTrue(grid.pressed())
    }

    @Test
    fun aKeyHeldSinceBeforeTheEditorOpenedIsNotAPress() {
        use(emptyMap())
        send('G', KeyInputEvent.PRESSED)
        val opened = EditorToggleKey('G'.code)
        send('H', KeyInputEvent.PRESSED)
        assertFalse(opened.pressed())
    }

    private fun send(key: Char, state: Int) = EventManager.INSTANCE.post(KeyInputEvent(key.code, 0.toChar(), state))

    private fun use(layout: Map<Int, Int>) {
        printedKeys = layout
        EventManager.INSTANCE.post(ScreenOpenEvent(Any()))
    }
}
