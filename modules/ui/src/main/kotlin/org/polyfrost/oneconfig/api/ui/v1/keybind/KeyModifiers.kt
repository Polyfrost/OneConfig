package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import kotlin.experimental.and
import kotlin.experimental.inv
import kotlin.experimental.or

public object KeyModifiers {
    public const val NONE: Byte = 0
    public const val SHIFT: Byte = 1
    public const val CTRL: Byte = 2
    public const val ALT: Byte = 4
    public const val META: Byte = 8

    // Side bits qualify CTRL in saved combos. Older bindings and KeybindHelper.ctrl() have neither.
    private const val LEFT_CTRL: Byte = 16
    private const val RIGHT_CTRL: Byte = 32

    /**
     * The modifier flag a key code stands for, or [NONE] when it is not a modifier
     *
     * Codes are platform input codes (GLFW key syms up to 26.2, SDL scancodes from 26.3) so they are
     * resolved through the platform rather than hardcoded
     */
    @JvmStatic
    public fun of(key: Int): Byte = BY_KEY[key] ?: NONE

    @InternalOneConfigUiApi
    @JvmStatic
    public fun forRecording(key: Int): Byte {
        val flag = of(key)
        if (flag != CTRL) return flag
        val side = if (key == Platform.compatibility().keys().keyLeftControl) LEFT_CTRL else RIGHT_CTRL
        return CTRL or side
    }

    internal fun matches(required: Byte, current: Byte, downKeys: Set<Int>): Boolean {
        val generic = required and (LEFT_CTRL or RIGHT_CTRL).inv()
        if (!has(current, generic)) return false
        if (generic == required) return true
        val keys = Platform.compatibility().keys()
        return (!has(required, LEFT_CTRL) || keys.keyLeftControl in downKeys) &&
            (!has(required, RIGHT_CTRL) || keys.keyRightControl in downKeys)
    }

    @InternalOneConfigUiApi
    @JvmStatic
    public fun controlName(mods: Byte): String {
        val left = has(mods, LEFT_CTRL)
        val right = has(mods, RIGHT_CTRL)
        if (!left && !right) return "Ctrl"
        val keys = Platform.compatibility().keys()
        return buildList {
            if (left) add(keys.keyName(keys.keyLeftControl))
            if (right) add(keys.keyName(keys.keyRightControl))
        }.joinToString(" + ")
    }

    public fun has(mask: Byte, flag: Byte): Boolean = (mask and flag) == flag

    private val BY_KEY: Map<Int, Byte> by lazy {
        val keys = Platform.compatibility().keys()
        mapOf(
            keys.keyLeftShift to SHIFT,
            keys.keyRightShift to SHIFT,
            keys.keyLeftControl to CTRL,
            keys.keyRightControl to CTRL,
            keys.keyLeftAlt to ALT,
            keys.keyRightAlt to ALT,
            keys.keyLeftSuper to META,
            keys.keyRightSuper to META,
        )
    }
}
