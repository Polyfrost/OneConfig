package org.polyfrost.oneconfig.internal.ui.keybind

import com.mojang.blaze3d.platform.InputConstants
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

class VanillaKeybindSubtypeTest {
    private val leftClick = InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT)
    private val left = intArrayOf(InputConstants.MOUSE_BUTTON_LEFT)

    private fun assertCanTakeLeftClick(bind: OneConfigKeybind) {
        assertInstanceOf(BindNotInScreen::class.java, bind)
        assertFalse(OneConfigKeybind.wouldLockMenus(bind, null, left, KeyModifiers.NONE))
        val rebound = bind.copyWith(null, left, KeyModifiers.NONE)
        assertInstanceOf(BindNotInScreen::class.java, rebound)
        assertArrayEquals(left, rebound.mouseBtns)
    }

    @Test
    fun controlsPropertyBindsCanTakeLeftClick() {
        assertCanTakeLeftClick(VanillaKeyMappingProperties.toKeybind(leftClick))
        assertCanTakeLeftClick(VanillaKeyMappingProperties.toKeybind(InputConstants.UNKNOWN))
    }

    @Test
    fun keybindsPageBindsCanTakeLeftClick() {
        with(MinecraftKeybindProvider) {
            assertCanTakeLeftClick(leftClick.toOneConfigKeybind())
            assertCanTakeLeftClick(InputConstants.UNKNOWN.toOneConfigKeybind())
        }
    }
}
