package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

class HudVisibilityKeyTest {
    class PlainHud : TextHud("visibility-key-hud", "Visibility Key Hud", Hud.Category.INFO, "", "") {
        public override fun getText(): String = "hi"
    }

    @Test
    fun unresolvedKeyKeepsSavedToggleWithoutApplyingIt() {
        ConfigManager.active()
        val hud = PlainHud()
        hud.visibilityKeyMode = KeyPressMode.Toggle
        hud.visibilityKeybind = unresolvedKey()
        hud.visibilityKeyToggled = true
        assertTrue(hud.visibilityKeyToggled)
        assertFalse(hud.visibilityKeyActive)

        hud.visibilityKeybind = unresolvedKey()
        assertTrue(hud.visibilityKeyToggled)

        hud.releaseVisibilityKey()
        assertTrue(hud.visibilityKeyToggled)
        assertFalse(hud.visibilityKeyActive)
    }

    private fun unresolvedKey(): OneConfigKeybind {
        val bind = OneConfigKeybind(null, null, 0, 0L) { true }
        bind.unresolvedKeyInputs = listOf("key.keyboard.f24")
        return bind
    }
}
