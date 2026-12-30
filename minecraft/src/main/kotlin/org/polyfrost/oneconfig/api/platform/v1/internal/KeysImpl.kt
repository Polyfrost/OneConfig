package org.polyfrost.oneconfig.api.platform.v1.internal

import com.mojang.blaze3d.platform.InputConstants
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindCodec

//? if sdl {
import org.lwjgl.sdl.SDLKeyboard
//?} else {
/*import com.mojang.blaze3d.platform.Window
import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW
*///?}

//? if = 1.8.9
//import org.polyfrost.oneconfig.internal.legacy.KeyCodes

open class KeysImpl : Keys {
    override fun keyName(key: Int): String {
        val input = MinecraftKeybindCodec.keysym(key)
        return if (input === InputConstants.UNKNOWN) "None" else input.displayName.string
    }

    override fun mouseName(button: Int): String {
        val input = MinecraftKeybindCodec.mouse(button)
        return if (input === InputConstants.UNKNOWN) "None" else input.displayName.string
    }

    override val keyA: Int
        get() = InputConstants.KEY_A

    override val keyC: Int
        get() = InputConstants.KEY_C

    override val keyD: Int
        get() = InputConstants.KEY_D

    override val keyE: Int
        get() = InputConstants.KEY_E

    override val keyF: Int
        get() = InputConstants.KEY_F

    override val keyH: Int
        get() = InputConstants.KEY_H

    override val keyL: Int
        get() = InputConstants.KEY_L

    override val keyR: Int
        get() = InputConstants.KEY_R

    override val keyV: Int
        get() = InputConstants.KEY_V

    override val keyX: Int
        get() = InputConstants.KEY_X

    override val keyY: Int
        get() = InputConstants.KEY_Y

    override val keyZ: Int
        get() = InputConstants.KEY_Z

    override val keyDelete: Int
        get() = InputConstants.KEY_DELETE

    override val keyF1: Int
        get() = InputConstants.KEY_F1

    override val keySlash: Int
        get() = InputConstants.KEY_SLASH

    override val keyBackslash: Int
        get() = InputConstants.KEY_BACKSLASH

    override val mouseButtonLeft: Int
        get() = InputConstants.MOUSE_BUTTON_LEFT

    override val keyLeftShift: Int
        get() = InputConstants.KEY_LSHIFT

    override val keyRightShift: Int
        get() = InputConstants.KEY_RSHIFT

    override val keyLeftControl: Int
        get() = InputConstants.KEY_LCONTROL

    override val keyRightControl: Int
        get() = InputConstants.KEY_RCONTROL

    override val keyLeftAlt: Int
        get() = InputConstants.KEY_LALT

    override val keyRightAlt: Int
        get() = InputConstants.KEY_RALT

    override val keyLeftSuper: Int
        get() {
            //? if sdl {
            return InputConstants.KEY_LGUI
            //?} elif >= 1.21.10 {
            /*return InputConstants.KEY_LSUPER
            *///?} else
            //return InputConstants.KEY_LWIN
        }

    override val keyRightSuper: Int
        get() {
            //? if sdl {
            return InputConstants.KEY_RGUI
            //?} elif >= 1.21.10 {
            /*return InputConstants.KEY_RSUPER
            *///?} else
            //return InputConstants.KEY_RWIN
        }

    override val keyB: Int
        get() = InputConstants.KEY_B

    override val keyG: Int
        get() = InputConstants.KEY_G

    override val keyI: Int
        get() = InputConstants.KEY_I

    override val keyJ: Int
        get() = InputConstants.KEY_J

    override val keyK: Int
        get() = InputConstants.KEY_K

    override val keyM: Int
        get() = InputConstants.KEY_M

    override val keyN: Int
        get() = InputConstants.KEY_N

    override val keyO: Int
        get() = InputConstants.KEY_O

    override val keyP: Int
        get() = InputConstants.KEY_P

    override val keyQ: Int
        get() = InputConstants.KEY_Q

    override val keyS: Int
        get() = InputConstants.KEY_S

    override val keyT: Int
        get() = InputConstants.KEY_T

    override val keyU: Int
        get() = InputConstants.KEY_U

    override val keyW: Int
        get() = InputConstants.KEY_W

    override val key0: Int
        get() = InputConstants.KEY_0

    override val key1: Int
        get() = InputConstants.KEY_1

    override val key2: Int
        get() = InputConstants.KEY_2

    override val key3: Int
        get() = InputConstants.KEY_3

    override val key4: Int
        get() = InputConstants.KEY_4

    override val key5: Int
        get() = InputConstants.KEY_5

    override val key6: Int
        get() = InputConstants.KEY_6

    override val key7: Int
        get() = InputConstants.KEY_7

    override val key8: Int
        get() = InputConstants.KEY_8

    override val key9: Int
        get() = InputConstants.KEY_9

    override val keyF2: Int
        get() = InputConstants.KEY_F2

    override val keyF3: Int
        get() = InputConstants.KEY_F3

    override val keyF4: Int
        get() = InputConstants.KEY_F4

    override val keyF5: Int
        get() = InputConstants.KEY_F5

    override val keyF6: Int
        get() = InputConstants.KEY_F6

    override val keyF7: Int
        get() = InputConstants.KEY_F7

    override val keyF8: Int
        get() = InputConstants.KEY_F8

    override val keyF9: Int
        get() = InputConstants.KEY_F9

    override val keyF10: Int
        get() = InputConstants.KEY_F10

    override val keyF11: Int
        get() = InputConstants.KEY_F11

    override val keyF12: Int
        get() = InputConstants.KEY_F12

    override val keyEscape: Int
        get() = InputConstants.KEY_ESCAPE

    override val keyEnter: Int
        get() = InputConstants.KEY_RETURN

    override val keyTab: Int
        get() = InputConstants.KEY_TAB

    override val keySpace: Int
        get() = InputConstants.KEY_SPACE

    override val keyBackspace: Int
        get() = InputConstants.KEY_BACKSPACE

    override val keyInsert: Int
        get() = InputConstants.KEY_INSERT

    override val keyHome: Int
        get() = InputConstants.KEY_HOME

    override val keyEnd: Int
        get() = InputConstants.KEY_END

    override val keyPageUp: Int
        get() = InputConstants.KEY_PAGEUP

    override val keyPageDown: Int
        get() = InputConstants.KEY_PAGEDOWN

    override val keyUp: Int
        get() = InputConstants.KEY_UP

    override val keyDown: Int
        get() = InputConstants.KEY_DOWN

    override val keyLeft: Int
        get() = InputConstants.KEY_LEFT

    override val keyRight: Int
        get() = InputConstants.KEY_RIGHT

    override val mouseButtonRight: Int
        get() = InputConstants.MOUSE_BUTTON_RIGHT

    override val mouseButtonMiddle: Int
        get() = InputConstants.MOUSE_BUTTON_MIDDLE

    override fun keyFromNative(key: Int): Int {
        //? if = 1.8.9 {
        /*val input = KeyCodes.fromLegacy(key)
        return if (input.type == InputConstants.Type.KEYBOARD) input.value else InputConstants.UNKNOWN.value
        *///?} else
        return key
    }

    override fun keyToNative(key: Int): Int {
        //? if = 1.8.9 {
        /*return KeyCodes.toLegacy(key)
        *///?} else
        return key
    }

    override fun mouseFromNative(button: Int): Int {
        //? if = 1.8.9 {
        /*return KeyCodes.mouseFromLegacy(button)
        *///?} else
        return button
    }

    override fun mouseToNative(button: Int): Int {
        //? if = 1.8.9 {
        /*return KeyCodes.mouseToLegacy(button)
        *///?} else
        return button
    }

    override fun printedKeys(): Map<Int, Int> {
        //? if !sdl {
        /*val minecraft: Minecraft? = Minecraft.getInstance()
        val window: Window? = minecraft?.window
        if (window == null) return emptyMap()
        *///?}
        val printed = HashMap<Int, Int>()
        for (key in PRINTING_KEYS) {
            val code = when (val symbol = symbolOf(key)) {
                in 'a'..'z' -> InputConstants.KEY_A + (symbol - 'a')
                '/' -> InputConstants.KEY_SLASH
                else -> continue
            }
            printed.putIfAbsent(code, key)
        }
        return printed
    }

    private fun symbolOf(key: Int): Char {
        //? if sdl {
        val symbol = SDLKeyboard.SDL_GetKeyFromScancode(key, 0.toShort(), false)
        return if (symbol in 0..Char.MAX_VALUE.code) symbol.toChar() else Char.MIN_VALUE
        //?} else {
        /*return GLFW.glfwGetKeyName(key, 0)?.singleOrNull()?.lowercaseChar() ?: Char.MIN_VALUE
        *///?}
    }

    private companion object {
        val PRINTING_KEYS = (InputConstants.KEY_A..InputConstants.KEY_Z) + listOf(
            InputConstants.KEY_0,
            InputConstants.KEY_1,
            InputConstants.KEY_2,
            InputConstants.KEY_3,
            InputConstants.KEY_4,
            InputConstants.KEY_5,
            InputConstants.KEY_6,
            InputConstants.KEY_7,
            InputConstants.KEY_8,
            InputConstants.KEY_9,
            InputConstants.KEY_MINUS,
            InputConstants.KEY_EQUALS,
            InputConstants.KEY_LBRACKET,
            InputConstants.KEY_RBRACKET,
            InputConstants.KEY_BACKSLASH,
            InputConstants.KEY_SEMICOLON,
            InputConstants.KEY_APOSTROPHE,
            InputConstants.KEY_GRAVE,
            InputConstants.KEY_COMMA,
            InputConstants.KEY_PERIOD,
            InputConstants.KEY_SLASH,
        )
    }
}
