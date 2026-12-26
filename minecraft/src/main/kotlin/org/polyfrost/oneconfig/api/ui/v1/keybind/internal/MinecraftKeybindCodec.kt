package org.polyfrost.oneconfig.api.ui.v1.keybind.internal

import com.mojang.blaze3d.platform.InputConstants

/**
 * Translates between platform input codes and the stable `key.keyboard.*`/`key.mouse.*` names
 * used for serialization.
 *
 * On GLFW versions this deliberately never calls [InputConstants.Type.getOrCreate] or
 * [InputConstants.getKey] with unvalidated inputs, because it could shadow real keys
 * like `key.keyboard.1`.
 */
class MinecraftKeybindCodec : KeybindCodec {

    override fun keyName(code: Int): String? {
        //? if sdl {
        if (code < 0) return null

        val key = keysym(code)
        if (key === InputConstants.UNKNOWN) return null

        // Ignore fallback names
        if (("key.keyboard." + code) == key.name) return null

        return key.name
        //?} else {
        /*return glfwKeyName(code)
        *///?}
    }

    override fun keyCode(name: String): Int? {
        //? if sdl {
        val key = lookup(name) ?: return null

        if (("key.keyboard." + key.value) == name) return null

        return if (key.type == InputConstants.Type.KEYBOARD && key !== InputConstants.UNKNOWN) key.value else null
        //?} else {
        /*return KEY_CODES_BY_NAME[name]
        *///?}
    }

    override fun mouseName(button: Int): String? {
        //? if sdl {
        val key = mouse(button)
        return if (key === InputConstants.UNKNOWN) null else key.name
        //?} else {
        /*return legacyMouseNameOf(button)
        *///?}
    }

    override fun mouseButton(name: String): Int? {
        //? if sdl {
        val key = lookup(name)
        if (key == null || key.type != InputConstants.Type.MOUSE) return null

        val value = key.value
        return if (value >= MIN_MOUSE && value <= MAX_MOUSE) value else null
        //?} else {
        /*return MOUSE_BUTTONS_BY_NAME[name]
        *///?}
    }

    override fun legacyKeyName(glfwCode: Int): String? = glfwKeyName(glfwCode)

    override fun legacyMouseName(glfwButton: Int): String? = legacyMouseNameOf(glfwButton)

    companion object {
        private const val MIN_MOUSE = InputConstants.MOUSE_BUTTON_LEFT
        private const val MAX_MOUSE = InputConstants.MOUSE_BUTTON_LEFT + 7

        //? if !sdl {
        /*private const val MAX_KEY = 348 // GLFW_KEY_LAST
        private val KEY_CODES_BY_NAME = HashMap<String, Int>()
        private val MOUSE_BUTTONS_BY_NAME = HashMap<String, Int>()

        init {
            for (code in 0..MAX_KEY) {
                glfwKeyName(code)?.let { KEY_CODES_BY_NAME[it] = code }
            }
            // GLFW aliases of the SDL names returned by glfwKeyName
            KEY_CODES_BY_NAME["key.keyboard.keypad.decimal"] = 330
            KEY_CODES_BY_NAME["key.keyboard.menu"] = 348
            for (button in MIN_MOUSE..MAX_MOUSE) {
                legacyMouseNameOf(button)?.let { MOUSE_BUTTONS_BY_NAME[it] = button }
            }
        }
        *///?}

        /**
         * A KEYSYM key for the code, or [InputConstants.UNKNOWN].
         */
        @JvmStatic
        fun keysym(code: Int): InputConstants.Key {
            //? if sdl {
            if (code >= 1 && code <= 3) return InputConstants.UNKNOWN
            return InputConstants.Type.KEYBOARD.getOrCreate(code)
            //?} else {
            /*if (glfwKeyName(code) == null) return InputConstants.UNKNOWN
            // every named GLFW code is pre-registered by vanilla, so this never creates a key
            return InputConstants.Type.KEYSYM.getOrCreate(code)
            *///?}
        }

        /**
         * A MOUSE key for the button, or [InputConstants.UNKNOWN].
         */
        @JvmStatic
        fun mouse(button: Int): InputConstants.Key {
            if (button < MIN_MOUSE || button > MAX_MOUSE) return InputConstants.UNKNOWN
            return InputConstants.Type.MOUSE.getOrCreate(button)
        }

        //? if sdl {
        private fun lookup(name: String): InputConstants.Key? {
            val dot = name.lastIndexOf('.')
            if (dot >= 0) {
                try {
                    val suffix = name.substring(dot + 1).toInt()
                    if (name.startsWith("key.mouse.")) {
                        if (suffix - 1 < MIN_MOUSE || suffix - 1 > MAX_MOUSE) return null
                    } else if (suffix < 0) {
                        return null
                    }
                } catch (_: NumberFormatException) {
                    // no numeric suffix, so there is no range to check
                }
            }

            try {
                return InputConstants.getKey(name)
            } catch (_: RuntimeException) {
                return null
            }
        }
        //?}

        /**
         * Vanilla's name for a GLFW key code, using the SDL spellings for the two keys whose names changed
         * in 26.3 (`keypad.period` and `application`) so serialized values stay portable
         */
        private fun glfwKeyName(code: Int): String? {
            if (code >= 48 && code <= 57) return "key.keyboard." + code.toChar()
            if (code >= 65 && code <= 90) return "key.keyboard." + (code + 32).toChar()
            if (code >= 290 && code <= 314) return "key.keyboard.f" + (code - 289)
            if (code >= 320 && code <= 329) return "key.keyboard.keypad." + (code - 320)
            return when (code) {
                32 -> "key.keyboard.space"
                39 -> "key.keyboard.apostrophe"
                44 -> "key.keyboard.comma"
                45 -> "key.keyboard.minus"
                46 -> "key.keyboard.period"
                47 -> "key.keyboard.slash"
                59 -> "key.keyboard.semicolon"
                61 -> "key.keyboard.equal"
                91 -> "key.keyboard.left.bracket"
                92 -> "key.keyboard.backslash"
                93 -> "key.keyboard.right.bracket"
                96 -> "key.keyboard.grave.accent"
                161 -> "key.keyboard.world.1"
                162 -> "key.keyboard.world.2"
                256 -> "key.keyboard.escape"
                257 -> "key.keyboard.enter"
                258 -> "key.keyboard.tab"
                259 -> "key.keyboard.backspace"
                260 -> "key.keyboard.insert"
                261 -> "key.keyboard.delete"
                262 -> "key.keyboard.right"
                263 -> "key.keyboard.left"
                264 -> "key.keyboard.down"
                265 -> "key.keyboard.up"
                266 -> "key.keyboard.page.up"
                267 -> "key.keyboard.page.down"
                268 -> "key.keyboard.home"
                269 -> "key.keyboard.end"
                280 -> "key.keyboard.caps.lock"
                281 -> "key.keyboard.scroll.lock"
                282 -> "key.keyboard.num.lock"
                283 -> "key.keyboard.print.screen"
                284 -> "key.keyboard.pause"
                330 -> "key.keyboard.keypad.period"
                331 -> "key.keyboard.keypad.divide"
                332 -> "key.keyboard.keypad.multiply"
                333 -> "key.keyboard.keypad.subtract"
                334 -> "key.keyboard.keypad.add"
                335 -> "key.keyboard.keypad.enter"
                336 -> "key.keyboard.keypad.equal"
                340 -> "key.keyboard.left.shift"
                341 -> "key.keyboard.left.control"
                342 -> "key.keyboard.left.alt"
                343 -> "key.keyboard.left.win"
                344 -> "key.keyboard.right.shift"
                345 -> "key.keyboard.right.control"
                346 -> "key.keyboard.right.alt"
                347 -> "key.keyboard.right.win"
                348 -> "key.keyboard.application"
                else -> null
            }
        }

        private fun legacyMouseNameOf(button: Int): String? {
            return when (button) {
                0 -> "key.mouse.left"
                1 -> "key.mouse.right"
                2 -> "key.mouse.middle"
                3, 4, 5, 6, 7 -> "key.mouse." + (button + 1)
                else -> null
            }
        }
    }
}
