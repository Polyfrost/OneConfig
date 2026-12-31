package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.utf16CodePoint
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import java.awt.event.KeyEvent.VK_UNDEFINED

internal object EditorToggleKeys {
    private val grid = toggle(Platform.compatibility().keys().keyG)
    private val vanillaOutlines = toggle(Platform.compatibility().keys().keyV)

    fun isGrid(event: KeyEvent): Boolean = event.isOn(grid)

    fun isVanillaOutlines(event: KeyEvent): Boolean = event.isOn(vanillaOutlines)

    private fun toggle(key: Int) = OneConfigKeybind(intArrayOf(key), null, KeyModifiers.NONE, 0L) { true }.also { it.followsLayout = true }

    private fun KeyEvent.isOn(bind: OneConfigKeybind) = key.nativeKeyCode != VK_UNDEFINED && utf16CodePoint == bind.boundCode
}
