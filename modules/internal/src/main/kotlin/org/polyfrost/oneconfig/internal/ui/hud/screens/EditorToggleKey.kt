package org.polyfrost.oneconfig.internal.ui.hud.screens

import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

internal class EditorToggleKey(key: Int) {
    private val bind = OneConfigKeybind(intArrayOf(key), null, KeyModifiers.NONE, 0L) { true }.also { it.followsLayout = true }
    private val down get() = bind.boundCode in KeybindManager.heldKeys
    private var held = down

    /** True once for each press, however many key events arrive while the key is held */
    fun pressed(): Boolean {
        val wasHeld = held
        held = down
        return held && !wasHeld
    }
}
