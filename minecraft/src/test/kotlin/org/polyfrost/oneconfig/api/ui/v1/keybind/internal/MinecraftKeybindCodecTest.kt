package org.polyfrost.oneconfig.api.ui.v1.keybind.internal

import com.mojang.blaze3d.platform.InputConstants
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MinecraftKeybindCodecTest {
    private val codec = MinecraftKeybindCodec()

    @Test
    fun convertsKeys() {
        assertNull(codec.keyName(1))
        assertEquals(InputConstants.KEY_1, codec.keyCode("key.keyboard.1"))
        assertEquals(InputConstants.KEY_1, InputConstants.getKey("key.keyboard.1").value)
        assertEquals("key.keyboard.a", codec.keyName(InputConstants.KEY_A))
        assertEquals(InputConstants.KEY_A, codec.keyCode("key.keyboard.a"))
    }

    @Test
    fun convertsMouseButtons() {
        val last = requireNotNull(codec.mouseName(InputConstants.MOUSE_BUTTON_LEFT + 7))
        assertEquals(InputConstants.UNKNOWN, MinecraftKeybindCodec.mouse(InputConstants.MOUSE_BUTTON_LEFT + 8))
        assertEquals(InputConstants.MOUSE_BUTTON_LEFT + 7, codec.mouseButton(last))
        assertEquals("key.mouse.left", codec.mouseName(InputConstants.MOUSE_BUTTON_LEFT))
        assertEquals(InputConstants.MOUSE_BUTTON_LEFT, codec.mouseButton("key.mouse.left"))
    }

    @Test
    fun migratesGlfwInputs() {
        assertEquals("key.keyboard.a", codec.legacyKeyName(65))
        assertEquals("key.keyboard.keypad.period", codec.legacyKeyName(330))
        assertEquals("key.keyboard.application", codec.legacyKeyName(348))
        assertEquals("key.mouse.left", codec.legacyMouseName(0))
        assertEquals("key.mouse.right", codec.legacyMouseName(1))
    }

    @Test
    fun migratesAliases() {
        //? if sdl {
        assertEquals("key.keyboard.keypad.period", codec.keyName(99))
        assertEquals("key.keyboard.application", codec.keyName(101))
        assertEquals("key.keyboard.menu", codec.keyName(118))
        assertEquals("key.keyboard.keypad.decimal", codec.keyName(220))
        assertEquals(99, codec.keyCode("key.keyboard.keypad.period"))
        assertEquals(101, codec.keyCode("key.keyboard.application"))
        //?} else {
        /*assertEquals("key.keyboard.keypad.period", codec.keyName(330))
        assertEquals("key.keyboard.application", codec.keyName(348))
        assertEquals(330, codec.keyCode("key.keyboard.keypad.period"))
        assertEquals(348, codec.keyCode("key.keyboard.application"))
        *///?}
    }

    @Test
    fun rejectsInvalidKeys() {
        assertNull(codec.keyName(9999))
        assertNull(codec.keyCode("key.keyboard.9999"))
        assertNull(codec.keyName(-1))
        assertNull(codec.keyCode("key.keyboard.-5"))
    }

    @Test
    fun rejectsInvalidMouseButtons() {
        assertNull(codec.mouseName(InputConstants.MOUSE_BUTTON_LEFT - 1))
        assertNull(codec.mouseName(InputConstants.MOUSE_BUTTON_LEFT + 8))
        assertNull(codec.mouseButton("key.mouse.99"))
        assertNull(codec.mouseButton("key.keyboard.a"))
        assertNull(codec.legacyMouseName(99))
    }
}
