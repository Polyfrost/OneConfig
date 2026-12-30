package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

public class BindNotInScreen(
    keyCodes: IntArray?,
    mouseBtns: IntArray?,
    mods: Byte,
    durationNanos: Long,
    action: (Boolean) -> Boolean,
) : OneConfigKeybind(keyCodes, mouseBtns, mods, durationNanos, action) {
    override fun test(downKeys: Set<Int>, downMouse: Set<Int>, currentMods: Byte): Boolean {
        return super.test(downKeys, downMouse, currentMods) && Platform.screen().current<Any?>() == null
    }

    @OptIn(ExperimentalOneConfigUiApi::class)
    override fun copyWith(keyCodes: IntArray?, mouseBtns: IntArray?, mods: Byte): OneConfigKeybind =
        BindNotInScreen(keyCodes, mouseBtns, mods, durationNanos, action).also {
            it.name = name
            it.category = category
            it.defaultKeybind = defaultKeybind
            it.firesWhileTyping = firesWhileTyping
            it.followsLayout = followsLayout
            it.mirrorToVanilla = mirrorToVanilla
        }
}
