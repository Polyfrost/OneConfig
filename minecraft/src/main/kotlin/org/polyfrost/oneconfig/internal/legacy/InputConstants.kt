package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import com.google.common.collect.Maps
import it.unimi.dsi.fastutil.ints.Int2ObjectMap
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap

import java.nio.ByteBuffer
import java.util.Locale
import java.util.Objects
import java.util.OptionalInt
import java.util.function.BiFunction

import net.ornithemc.osl.localization.api.L10n
import org.lwjgl.sdl.SDLKeyboard
import org.polyfrost.oneconfig.internal.legacy.chat.Component

object InputConstants {
    const val KEY_0: Int = 39
    const val KEY_1: Int = 30
    const val KEY_2: Int = 31
    const val KEY_3: Int = 32
    const val KEY_4: Int = 33
    const val KEY_5: Int = 34
    const val KEY_6: Int = 35
    const val KEY_7: Int = 36
    const val KEY_8: Int = 37
    const val KEY_9: Int = 38
    const val KEY_A: Int = 4
    const val KEY_B: Int = 5
    const val KEY_C: Int = 6
    const val KEY_D: Int = 7
    const val KEY_E: Int = 8
    const val KEY_F: Int = 9
    const val KEY_G: Int = 10
    const val KEY_H: Int = 11
    const val KEY_I: Int = 12
    const val KEY_J: Int = 13
    const val KEY_K: Int = 14
    const val KEY_L: Int = 15
    const val KEY_M: Int = 16
    const val KEY_N: Int = 17
    const val KEY_O: Int = 18
    const val KEY_P: Int = 19
    const val KEY_Q: Int = 20
    const val KEY_R: Int = 21
    const val KEY_S: Int = 22
    const val KEY_T: Int = 23
    const val KEY_U: Int = 24
    const val KEY_V: Int = 25
    const val KEY_W: Int = 26
    const val KEY_X: Int = 27
    const val KEY_Y: Int = 28
    const val KEY_Z: Int = 29
    const val KEY_F1: Int = 58
    const val KEY_F2: Int = 59
    const val KEY_F3: Int = 60
    const val KEY_F4: Int = 61
    const val KEY_F5: Int = 62
    const val KEY_F6: Int = 63
    const val KEY_F7: Int = 64
    const val KEY_F8: Int = 65
    const val KEY_F9: Int = 66
    const val KEY_F10: Int = 67
    const val KEY_F11: Int = 68
    const val KEY_F12: Int = 69
    const val KEY_F13: Int = 104
    const val KEY_F14: Int = 105
    const val KEY_F15: Int = 106
    const val KEY_F16: Int = 107
    const val KEY_F17: Int = 108
    const val KEY_F18: Int = 109
    const val KEY_F19: Int = 110
    const val KEY_F20: Int = 111
    const val KEY_F21: Int = 112
    const val KEY_F22: Int = 113
    const val KEY_F23: Int = 114
    const val KEY_F24: Int = 115
    const val KEY_NUMLOCK: Int = 83
    const val KEY_NUMPAD0: Int = 98
    const val KEY_NUMPAD1: Int = 89
    const val KEY_NUMPAD2: Int = 90
    const val KEY_NUMPAD3: Int = 91
    const val KEY_NUMPAD4: Int = 92
    const val KEY_NUMPAD5: Int = 93
    const val KEY_NUMPAD6: Int = 94
    const val KEY_NUMPAD7: Int = 95
    const val KEY_NUMPAD8: Int = 96
    const val KEY_NUMPAD9: Int = 97
    const val KEY_NUMPADCOMMA: Int = 220
    const val KEY_NUMPADENTER: Int = 88
    const val KEY_NUMPADEQUALS: Int = 103
    const val KEY_DOWN: Int = 81
    const val KEY_LEFT: Int = 80
    const val KEY_RIGHT: Int = 79
    const val KEY_UP: Int = 82
    const val KEY_ADD: Int = 87
    const val KEY_APOSTROPHE: Int = 52
    const val KEY_BACKSLASH: Int = 49
    const val KEY_COMMA: Int = 54
    const val KEY_EQUALS: Int = 46
    const val KEY_GRAVE: Int = 53
    const val KEY_LBRACKET: Int = 47
    const val KEY_MINUS: Int = 45
    const val KEY_MULTIPLY: Int = 85
    const val KEY_PERIOD: Int = 55
    const val KEY_RBRACKET: Int = 48
    const val KEY_SEMICOLON: Int = 51
    const val KEY_SLASH: Int = 56
    const val KEY_SPACE: Int = 44
    const val KEY_TAB: Int = 43
    const val KEY_LALT: Int = 226
    const val KEY_LCONTROL: Int = 224
    const val KEY_LSHIFT: Int = 225
    const val KEY_LGUI: Int = 227
    const val KEY_RALT: Int = 230
    const val KEY_RCONTROL: Int = 228
    const val KEY_RSHIFT: Int = 229
    const val KEY_RGUI: Int = 231
    const val KEY_RETURN: Int = 40
    const val KEY_ESCAPE: Int = 41
    const val KEY_BACKSPACE: Int = 42
    const val KEY_DELETE: Int = 76
    const val KEY_END: Int = 77
    const val KEY_HOME: Int = 74
    const val KEY_INSERT: Int = 73
    const val KEY_PAGEDOWN: Int = 78
    const val KEY_PAGEUP: Int = 75
    const val KEY_CAPSLOCK: Int = 57
    const val KEY_PAUSE: Int = 72
    const val KEY_SCROLLLOCK: Int = 71
    const val KEY_PRINTSCREEN: Int = 70
    const val PRESS: Int = 1
    const val RELEASE: Int = 0
    const val REPEAT: Int = -1
    const val MOUSE_BUTTON_LEFT: Int = 1
    const val MOUSE_BUTTON_MIDDLE: Int = 2
    const val MOUSE_BUTTON_RIGHT: Int = 3
    const val MOUSE_BUTTON_4: Int = 4
    const val MOUSE_BUTTON_5: Int = 5
    const val MOUSE_BUTTON_6: Int = 6
    const val MOUSE_BUTTON_7: Int = 7
    const val MOUSE_BUTTON_8: Int = 8
    const val MOD_SHIFT: Int = 3
    const val MOD_CONTROL: Int = 192
    const val MOD_ALT: Int = 768
    const val MOD_SUPER: Int = 3072
    const val MOD_CAPS_LOCK: Int = 8192
    const val MOD_NUM_LOCK: Int = 4096
    const val KEYCODE_A: Int = 97
    const val KEYCODE_B: Int = 98
    const val KEYCODE_C: Int = 99
    const val KEYCODE_E: Int = 101
    const val KEYCODE_F: Int = 102
    const val KEYCODE_L: Int = 108
    const val KEYCODE_M: Int = 109
    const val KEYCODE_O: Int = 111
    const val KEYCODE_R: Int = 114
    const val KEYCODE_U: Int = 117
    const val KEYCODE_V: Int = 118
    const val KEYCODE_W: Int = 119
    const val KEYCODE_X: Int = 120
    const val KEYCODE_Y: Int = 121
    const val KEYCODE_Z: Int = 122
    const val KEYCODE_RETURN: Int = 13
    const val KEYCODE_NUMPADENTER: Int = 1073741912
    const val KEYCODE_PAGEUP: Int = 1073741899
    const val KEYCODE_PAGEDOWN: Int = 1073741902
    const val KEYCODE_BACKSPACE: Int = 8
    const val KEYCODE_UP: Int = 1073741906
    const val KEYCODE_DOWN: Int = 1073741905
    const val KEYCODE_FORWARD: Int = 1073741906
    const val KEYCODE_BACKWARD: Int = 1073741905
    const val KEYCODE_LEFT: Int = 1073741904
    const val KEYCODE_RIGHT: Int = 1073741903
    const val KEYCODE_NUMPAD9: Int = 1073741921
    const val KEYCODE_NUMPAD3: Int = 1073741915
    const val KEYCODE_DELETE: Int = 127
    const val KEYCODE_HOME: Int = 1073741898
    const val KEYCODE_END: Int = 1073741901
    const val KEYCODE_F5: Int = 1073741886
    const val KEYCODE_TAB: Int = 9
    const val KEYCODE_LCONTROL: Int = 1073742048
    const val KEYCODE_RCONTROL: Int = 1073742052
    const val KEYCODE_SPACE: Int = 32
    @JvmField val UNKNOWN: InputConstants.Key = InputConstants.Type.KEYBOARD.getOrCreate(0)

    @JvmStatic
    fun getKey(name: String): InputConstants.Key {
        InputConstants.Key.NAME_MAP[name]?.let { return it }

        for (type in InputConstants.Type.values()) {
            if (name.startsWith(type.defaultPrefix)) {
                val humanReadableValue = name.substring(type.defaultPrefix.length + 1)
                val intValue = Integer.parseInt(humanReadableValue)
                return type.getOrCreate(intValue)
            }
        }

        throw IllegalArgumentException("Unknown key name: " + name)
    }

    @JvmStatic
    fun isKeyDown(key: Int): Boolean {
        val keyboardState = SDLKeyboard.SDL_GetKeyboardState()
        return keyboardState != null && keyboardState.get(key).toInt() != 0
    }

    class Key internal constructor(val name: String, val type: InputConstants.Type, val value: Int) {

        init {
            NAME_MAP[name] = this
        }

        val displayName: Component
            get() = this.type.displayTextSupplier.apply(this.value, this.name)

        val numericKeyValue: OptionalInt
            get() {
                return when (this.value) {
                    30, 89 -> OptionalInt.of(1)
                    31, 90 -> OptionalInt.of(2)
                    32, 91 -> OptionalInt.of(3)
                    33, 92 -> OptionalInt.of(4)
                    34, 93 -> OptionalInt.of(5)
                    35, 94 -> OptionalInt.of(6)
                    36, 95 -> OptionalInt.of(7)
                    37, 96 -> OptionalInt.of(8)
                    38, 97 -> OptionalInt.of(9)
                    39, 98 -> OptionalInt.of(0)
                    else -> OptionalInt.empty()
                }
            }

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            } else if (other != null && this.javaClass === other.javaClass) {
                val key = other as InputConstants.Key
                return this.value == key.value && this.type == key.type
            } else {
                return false
            }
        }

        override fun hashCode(): Int = Objects.hash(*arrayOf<Any>(this.type, this.value))

        override fun toString(): String = this.name

        companion object {
            internal val NAME_MAP: MutableMap<String, InputConstants.Key> = Maps.newHashMap()
        }
    }

    // keys are created on demand, as in vanilla's InputConstants.Type
    enum class Type(
        internal val defaultPrefix: String,
        internal val displayTextSupplier: BiFunction<Int, String, Component>,
    ) {
        KEYBOARD(
                "key.keyboard",
                BiFunction { value, name ->
                    if ("key.keyboard.unknown" == name) {
                        return@BiFunction Component.translatable(name)
                    }

                    val keycode = SDLKeyboard.SDL_GetKeyFromScancode(value, 0.toShort(), false)
                    val systemName = SDLKeyboard.SDL_GetKeyName(keycode)
                    if (systemName != null && systemName.codePointCount(0, systemName.length) == 1) {
                        return@BiFunction Component.literal(systemName.uppercase(Locale.ROOT))
                    }

                    val translationKey = InputQuirks.keyboardTranslationKey(name)
                    val fallback = SDLKeyboard.SDL_GetScancodeName(value)
                    if (fallback != null) {
                        Component.translatableWithFallback(translationKey, fallback)
                    } else {
                        Component.translatable(translationKey)
                    }
                }
        ),
        MOUSE("key.mouse", { value, name -> if (L10n.has(name)) Component.translatable(name) else Component.translatable("key.mouse", value) });

        private val map = Int2ObjectOpenHashMap<InputConstants.Key>()

        fun getOrCreate(value: Int): InputConstants.Key = this.map.computeIfAbsent(value) { intValue ->
            val name = this.defaultPrefix + "." + intValue
            InputConstants.Key(name, this, intValue)
        }

        private companion object {

            private fun addKey(type: InputConstants.Type, name: String, value: Int) {
                val key = InputConstants.Key(name, type, value)
                type.map[value] = key
            }

            init {
                addKey(KEYBOARD, "key.keyboard.unknown", 0)
                addKey(MOUSE, "key.mouse.left", 1)
                addKey(MOUSE, "key.mouse.right", 3)
                addKey(MOUSE, "key.mouse.middle", 2)
                addKey(MOUSE, "key.mouse.4", 4)
                addKey(MOUSE, "key.mouse.5", 5)
                addKey(MOUSE, "key.mouse.6", 6)
                addKey(MOUSE, "key.mouse.7", 7)
                addKey(MOUSE, "key.mouse.8", 8)
                addKey(KEYBOARD, "key.keyboard.a", 4)
                addKey(KEYBOARD, "key.keyboard.b", 5)
                addKey(KEYBOARD, "key.keyboard.c", 6)
                addKey(KEYBOARD, "key.keyboard.d", 7)
                addKey(KEYBOARD, "key.keyboard.e", 8)
                addKey(KEYBOARD, "key.keyboard.f", 9)
                addKey(KEYBOARD, "key.keyboard.g", 10)
                addKey(KEYBOARD, "key.keyboard.h", 11)
                addKey(KEYBOARD, "key.keyboard.i", 12)
                addKey(KEYBOARD, "key.keyboard.j", 13)
                addKey(KEYBOARD, "key.keyboard.k", 14)
                addKey(KEYBOARD, "key.keyboard.l", 15)
                addKey(KEYBOARD, "key.keyboard.m", 16)
                addKey(KEYBOARD, "key.keyboard.n", 17)
                addKey(KEYBOARD, "key.keyboard.o", 18)
                addKey(KEYBOARD, "key.keyboard.p", 19)
                addKey(KEYBOARD, "key.keyboard.q", 20)
                addKey(KEYBOARD, "key.keyboard.r", 21)
                addKey(KEYBOARD, "key.keyboard.s", 22)
                addKey(KEYBOARD, "key.keyboard.t", 23)
                addKey(KEYBOARD, "key.keyboard.u", 24)
                addKey(KEYBOARD, "key.keyboard.v", 25)
                addKey(KEYBOARD, "key.keyboard.w", 26)
                addKey(KEYBOARD, "key.keyboard.x", 27)
                addKey(KEYBOARD, "key.keyboard.y", 28)
                addKey(KEYBOARD, "key.keyboard.z", 29)
                addKey(KEYBOARD, "key.keyboard.1", 30)
                addKey(KEYBOARD, "key.keyboard.2", 31)
                addKey(KEYBOARD, "key.keyboard.3", 32)
                addKey(KEYBOARD, "key.keyboard.4", 33)
                addKey(KEYBOARD, "key.keyboard.5", 34)
                addKey(KEYBOARD, "key.keyboard.6", 35)
                addKey(KEYBOARD, "key.keyboard.7", 36)
                addKey(KEYBOARD, "key.keyboard.8", 37)
                addKey(KEYBOARD, "key.keyboard.9", 38)
                addKey(KEYBOARD, "key.keyboard.0", 39)
                addKey(KEYBOARD, "key.keyboard.enter", 40)
                addKey(KEYBOARD, "key.keyboard.escape", 41)
                addKey(KEYBOARD, "key.keyboard.backspace", 42)
                addKey(KEYBOARD, "key.keyboard.tab", 43)
                addKey(KEYBOARD, "key.keyboard.space", 44)
                addKey(KEYBOARD, "key.keyboard.minus", 45)
                addKey(KEYBOARD, "key.keyboard.equal", 46)
                addKey(KEYBOARD, "key.keyboard.left.bracket", 47)
                addKey(KEYBOARD, "key.keyboard.right.bracket", 48)
                addKey(KEYBOARD, "key.keyboard.backslash", 49)
                addKey(KEYBOARD, "key.keyboard.world.2", 50)
                addKey(KEYBOARD, "key.keyboard.semicolon", 51)
                addKey(KEYBOARD, "key.keyboard.apostrophe", 52)
                addKey(KEYBOARD, "key.keyboard.grave.accent", 53)
                addKey(KEYBOARD, "key.keyboard.comma", 54)
                addKey(KEYBOARD, "key.keyboard.period", 55)
                addKey(KEYBOARD, "key.keyboard.slash", 56)
                addKey(KEYBOARD, "key.keyboard.caps.lock", 57)
                addKey(KEYBOARD, "key.keyboard.f1", 58)
                addKey(KEYBOARD, "key.keyboard.f2", 59)
                addKey(KEYBOARD, "key.keyboard.f3", 60)
                addKey(KEYBOARD, "key.keyboard.f4", 61)
                addKey(KEYBOARD, "key.keyboard.f5", 62)
                addKey(KEYBOARD, "key.keyboard.f6", 63)
                addKey(KEYBOARD, "key.keyboard.f7", 64)
                addKey(KEYBOARD, "key.keyboard.f8", 65)
                addKey(KEYBOARD, "key.keyboard.f9", 66)
                addKey(KEYBOARD, "key.keyboard.f10", 67)
                addKey(KEYBOARD, "key.keyboard.f11", 68)
                addKey(KEYBOARD, "key.keyboard.f12", 69)
                addKey(KEYBOARD, "key.keyboard.print.screen", 70)
                addKey(KEYBOARD, "key.keyboard.scroll.lock", 71)
                addKey(KEYBOARD, "key.keyboard.pause", 72)
                addKey(KEYBOARD, "key.keyboard.insert", 73)
                addKey(KEYBOARD, "key.keyboard.home", 74)
                addKey(KEYBOARD, "key.keyboard.page.up", 75)
                addKey(KEYBOARD, "key.keyboard.delete", 76)
                addKey(KEYBOARD, "key.keyboard.end", 77)
                addKey(KEYBOARD, "key.keyboard.page.down", 78)
                addKey(KEYBOARD, "key.keyboard.right", 79)
                addKey(KEYBOARD, "key.keyboard.left", 80)
                addKey(KEYBOARD, "key.keyboard.down", 81)
                addKey(KEYBOARD, "key.keyboard.up", 82)
                addKey(KEYBOARD, "key.keyboard.num.lock", 83)
                addKey(KEYBOARD, "key.keyboard.keypad.divide", 84)
                addKey(KEYBOARD, "key.keyboard.keypad.multiply", 85)
                addKey(KEYBOARD, "key.keyboard.keypad.subtract", 86)
                addKey(KEYBOARD, "key.keyboard.keypad.add", 87)
                addKey(KEYBOARD, "key.keyboard.keypad.enter", 88)
                addKey(KEYBOARD, "key.keyboard.keypad.1", 89)
                addKey(KEYBOARD, "key.keyboard.keypad.2", 90)
                addKey(KEYBOARD, "key.keyboard.keypad.3", 91)
                addKey(KEYBOARD, "key.keyboard.keypad.4", 92)
                addKey(KEYBOARD, "key.keyboard.keypad.5", 93)
                addKey(KEYBOARD, "key.keyboard.keypad.6", 94)
                addKey(KEYBOARD, "key.keyboard.keypad.7", 95)
                addKey(KEYBOARD, "key.keyboard.keypad.8", 96)
                addKey(KEYBOARD, "key.keyboard.keypad.9", 97)
                addKey(KEYBOARD, "key.keyboard.keypad.0", 98)
                addKey(KEYBOARD, "key.keyboard.keypad.period", 99)
                addKey(KEYBOARD, "key.keyboard.world.1", 100)
                addKey(KEYBOARD, "key.keyboard.application", 101)
                addKey(KEYBOARD, "key.keyboard.power", 102)
                addKey(KEYBOARD, "key.keyboard.keypad.equal", 103)
                addKey(KEYBOARD, "key.keyboard.f13", 104)
                addKey(KEYBOARD, "key.keyboard.f14", 105)
                addKey(KEYBOARD, "key.keyboard.f15", 106)
                addKey(KEYBOARD, "key.keyboard.f16", 107)
                addKey(KEYBOARD, "key.keyboard.f17", 108)
                addKey(KEYBOARD, "key.keyboard.f18", 109)
                addKey(KEYBOARD, "key.keyboard.f19", 110)
                addKey(KEYBOARD, "key.keyboard.f20", 111)
                addKey(KEYBOARD, "key.keyboard.f21", 112)
                addKey(KEYBOARD, "key.keyboard.f22", 113)
                addKey(KEYBOARD, "key.keyboard.f23", 114)
                addKey(KEYBOARD, "key.keyboard.f24", 115)
                addKey(KEYBOARD, "key.keyboard.execute", 116)
                addKey(KEYBOARD, "key.keyboard.help", 117)
                addKey(KEYBOARD, "key.keyboard.menu", 118)
                addKey(KEYBOARD, "key.keyboard.select", 119)
                addKey(KEYBOARD, "key.keyboard.stop", 120)
                addKey(KEYBOARD, "key.keyboard.again", 121)
                addKey(KEYBOARD, "key.keyboard.undo", 122)
                addKey(KEYBOARD, "key.keyboard.cut", 123)
                addKey(KEYBOARD, "key.keyboard.copy", 124)
                addKey(KEYBOARD, "key.keyboard.paste", 125)
                addKey(KEYBOARD, "key.keyboard.find", 126)
                addKey(KEYBOARD, "key.keyboard.mute", 127)
                addKey(KEYBOARD, "key.keyboard.volume.up", 128)
                addKey(KEYBOARD, "key.keyboard.volume.down", 129)
                addKey(KEYBOARD, "key.keyboard.keypad.comma", 133)
                addKey(KEYBOARD, "key.keyboard.keypad.equals.as400", 134)
                addKey(KEYBOARD, "key.keyboard.international1", 135)
                addKey(KEYBOARD, "key.keyboard.international2", 136)
                addKey(KEYBOARD, "key.keyboard.international3", 137)
                addKey(KEYBOARD, "key.keyboard.international4", 138)
                addKey(KEYBOARD, "key.keyboard.international5", 139)
                addKey(KEYBOARD, "key.keyboard.international6", 140)
                addKey(KEYBOARD, "key.keyboard.international7", 141)
                addKey(KEYBOARD, "key.keyboard.international8", 142)
                addKey(KEYBOARD, "key.keyboard.international9", 143)
                addKey(KEYBOARD, "key.keyboard.lang1", 144)
                addKey(KEYBOARD, "key.keyboard.lang2", 145)
                addKey(KEYBOARD, "key.keyboard.lang3", 146)
                addKey(KEYBOARD, "key.keyboard.lang4", 147)
                addKey(KEYBOARD, "key.keyboard.lang5", 148)
                addKey(KEYBOARD, "key.keyboard.lang6", 149)
                addKey(KEYBOARD, "key.keyboard.lang7", 150)
                addKey(KEYBOARD, "key.keyboard.lang8", 151)
                addKey(KEYBOARD, "key.keyboard.lang9", 152)
                addKey(KEYBOARD, "key.keyboard.alternate.erase", 153)
                addKey(KEYBOARD, "key.keyboard.sys.req", 154)
                addKey(KEYBOARD, "key.keyboard.cancel", 155)
                addKey(KEYBOARD, "key.keyboard.clear", 156)
                addKey(KEYBOARD, "key.keyboard.prior", 157)
                addKey(KEYBOARD, "key.keyboard.enter2", 158)
                addKey(KEYBOARD, "key.keyboard.separator", 159)
                addKey(KEYBOARD, "key.keyboard.out", 160)
                addKey(KEYBOARD, "key.keyboard.oper", 161)
                addKey(KEYBOARD, "key.keyboard.clear.again", 162)
                addKey(KEYBOARD, "key.keyboard.crsel", 163)
                addKey(KEYBOARD, "key.keyboard.exsel", 164)
                addKey(KEYBOARD, "key.keyboard.keypad.00", 176)
                addKey(KEYBOARD, "key.keyboard.keypad.000", 177)
                addKey(KEYBOARD, "key.keyboard.thousands.separator", 178)
                addKey(KEYBOARD, "key.keyboard.decimal.separator", 179)
                addKey(KEYBOARD, "key.keyboard.currency.unit", 180)
                addKey(KEYBOARD, "key.keyboard.currency.subunit", 181)
                addKey(KEYBOARD, "key.keyboard.keypad.left.parenthesis", 182)
                addKey(KEYBOARD, "key.keyboard.keypad.right.parenthesis", 183)
                addKey(KEYBOARD, "key.keyboard.keypad.left.brace", 184)
                addKey(KEYBOARD, "key.keyboard.keypad.right.brace", 185)
                addKey(KEYBOARD, "key.keyboard.keypad.tab", 186)
                addKey(KEYBOARD, "key.keyboard.keypad.backspace", 187)
                addKey(KEYBOARD, "key.keyboard.keypad.a", 188)
                addKey(KEYBOARD, "key.keyboard.keypad.b", 189)
                addKey(KEYBOARD, "key.keyboard.keypad.c", 190)
                addKey(KEYBOARD, "key.keyboard.keypad.d", 191)
                addKey(KEYBOARD, "key.keyboard.keypad.e", 192)
                addKey(KEYBOARD, "key.keyboard.keypad.f", 193)
                addKey(KEYBOARD, "key.keyboard.keypad.xor", 194)
                addKey(KEYBOARD, "key.keyboard.keypad.power", 195)
                addKey(KEYBOARD, "key.keyboard.keypad.percent", 196)
                addKey(KEYBOARD, "key.keyboard.keypad.less", 197)
                addKey(KEYBOARD, "key.keyboard.keypad.greater", 198)
                addKey(KEYBOARD, "key.keyboard.keypad.ampersand", 199)
                addKey(KEYBOARD, "key.keyboard.keypad.double.ampersand", 200)
                addKey(KEYBOARD, "key.keyboard.keypad.vertical.bar", 201)
                addKey(KEYBOARD, "key.keyboard.keypad.double.vertical.bar", 202)
                addKey(KEYBOARD, "key.keyboard.keypad.colon", 203)
                addKey(KEYBOARD, "key.keyboard.keypad.hash", 204)
                addKey(KEYBOARD, "key.keyboard.keypad.space", 205)
                addKey(KEYBOARD, "key.keyboard.keypad.at", 206)
                addKey(KEYBOARD, "key.keyboard.keypad.exclamation", 207)
                addKey(KEYBOARD, "key.keyboard.keypad.memory.store", 208)
                addKey(KEYBOARD, "key.keyboard.keypad.memory.recall", 209)
                addKey(KEYBOARD, "key.keyboard.keypad.memory.clear", 210)
                addKey(KEYBOARD, "key.keyboard.keypad.memory.add", 211)
                addKey(KEYBOARD, "key.keyboard.keypad.memory.subtract", 212)
                addKey(KEYBOARD, "key.keyboard.keypad.memory.multiply", 213)
                addKey(KEYBOARD, "key.keyboard.keypad.memory.divide", 214)
                addKey(KEYBOARD, "key.keyboard.keypad.plus.minus", 215)
                addKey(KEYBOARD, "key.keyboard.keypad.clear", 216)
                addKey(KEYBOARD, "key.keyboard.keypad.clear.entry", 217)
                addKey(KEYBOARD, "key.keyboard.keypad.binary", 218)
                addKey(KEYBOARD, "key.keyboard.keypad.octal", 219)
                addKey(KEYBOARD, "key.keyboard.keypad.decimal", 220)
                addKey(KEYBOARD, "key.keyboard.keypad.hexadecimal", 221)
                addKey(KEYBOARD, "key.keyboard.left.control", 224)
                addKey(KEYBOARD, "key.keyboard.left.shift", 225)
                addKey(KEYBOARD, "key.keyboard.left.alt", 226)
                addKey(KEYBOARD, "key.keyboard.left.win", 227)
                addKey(KEYBOARD, "key.keyboard.right.control", 228)
                addKey(KEYBOARD, "key.keyboard.right.shift", 229)
                addKey(KEYBOARD, "key.keyboard.right.alt", 230)
                addKey(KEYBOARD, "key.keyboard.right.win", 231)
                addKey(KEYBOARD, "key.keyboard.mode", 257)
                addKey(KEYBOARD, "key.keyboard.sleep", 258)
                addKey(KEYBOARD, "key.keyboard.wake", 259)
                addKey(KEYBOARD, "key.keyboard.channel.up", 260)
                addKey(KEYBOARD, "key.keyboard.channel.down", 261)
                addKey(KEYBOARD, "key.keyboard.media.play", 262)
                addKey(KEYBOARD, "key.keyboard.media.pause", 263)
                addKey(KEYBOARD, "key.keyboard.media.record", 264)
                addKey(KEYBOARD, "key.keyboard.media.fast.forward", 265)
                addKey(KEYBOARD, "key.keyboard.media.rewind", 266)
                addKey(KEYBOARD, "key.keyboard.media.next.track", 267)
                addKey(KEYBOARD, "key.keyboard.media.previous.track", 268)
                addKey(KEYBOARD, "key.keyboard.media.stop", 269)
                addKey(KEYBOARD, "key.keyboard.media.eject", 270)
                addKey(KEYBOARD, "key.keyboard.media.play.pause", 271)
                addKey(KEYBOARD, "key.keyboard.media.select", 272)
                addKey(KEYBOARD, "key.keyboard.ac.new", 273)
                addKey(KEYBOARD, "key.keyboard.ac.open", 274)
                addKey(KEYBOARD, "key.keyboard.ac.close", 275)
                addKey(KEYBOARD, "key.keyboard.ac.exit", 276)
                addKey(KEYBOARD, "key.keyboard.ac.save", 277)
                addKey(KEYBOARD, "key.keyboard.ac.print", 278)
                addKey(KEYBOARD, "key.keyboard.ac.properties", 279)
                addKey(KEYBOARD, "key.keyboard.ac.search", 280)
                addKey(KEYBOARD, "key.keyboard.ac.home", 281)
                addKey(KEYBOARD, "key.keyboard.ac.back", 282)
                addKey(KEYBOARD, "key.keyboard.ac.forward", 283)
                addKey(KEYBOARD, "key.keyboard.ac.stop", 284)
                addKey(KEYBOARD, "key.keyboard.ac.refresh", 285)
                addKey(KEYBOARD, "key.keyboard.ac.bookmarks", 286)
                addKey(KEYBOARD, "key.keyboard.soft.left", 287)
                addKey(KEYBOARD, "key.keyboard.soft.right", 288)
                addKey(KEYBOARD, "key.keyboard.call", 289)
                addKey(KEYBOARD, "key.keyboard.end.call", 290)
            }
        }
    }

    @Retention(AnnotationRetention.BINARY)
    @Target(AnnotationTarget.TYPE)
    annotation class Value
}
*///?}
