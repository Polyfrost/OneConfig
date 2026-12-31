@file:OptIn(InternalComposeUiApi::class)

package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.internal.ui.printedKeys
import java.awt.event.KeyEvent.VK_UNDEFINED

class EditorToggleKeysTest {

    @AfterEach
    fun reset() = use(emptyMap())

    @Test
    fun togglesFollowTheLayout() {
        use(mapOf('G'.code to 'U'.code, 'V'.code to '.'.code, 'I'.code to 'G'.code, 'K'.code to 'V'.code))
        for (reported in listOf(Key.U, Key.G)) assertTrue(EditorToggleKeys.isGrid(event(reported, 'U')))
        for (reported in listOf(Key.Period, Key.V)) assertTrue(EditorToggleKeys.isVanillaOutlines(event(reported, '.')))
        assertFalse(EditorToggleKeys.isGrid(event(Key.G, 'G')))
        assertFalse(EditorToggleKeys.isVanillaOutlines(event(Key.V, 'V')))
    }

    @Test
    fun togglesKeepTheirPositionWithoutLatinLetters() {
        use(emptyMap())
        assertTrue(EditorToggleKeys.isGrid(event(Key.G, 'G')))
        assertTrue(EditorToggleKeys.isVanillaOutlines(event(Key.V, 'V')))
    }

    @Test
    fun typedCharactersAreNotKeys() {
        assertFalse(EditorToggleKeys.isGrid(event(Key(VK_UNDEFINED), 'G')))
        assertFalse(EditorToggleKeys.isVanillaOutlines(event(Key(VK_UNDEFINED), 'V')))
    }

    private fun event(key: Key, physical: Char) = KeyEvent(key, KeyEventType.KeyDown, physical.code)

    private fun use(layout: Map<Int, Int>) {
        printedKeys = layout
        EventManager.INSTANCE.post(ScreenOpenEvent(Any()))
    }
}
