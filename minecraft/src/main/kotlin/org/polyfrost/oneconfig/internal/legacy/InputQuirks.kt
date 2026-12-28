package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import net.minecraft.Util
import net.minecraft.Util.OS
import org.lwjgl.sdl.SDLKeyboard

object InputQuirks {
    private val PLATFORM = Util.getPlatform()
    private val ON_OSX = PLATFORM == OS.OSX
    @JvmField val REPLACE_CTRL_KEY_WITH_CMD_KEY: Boolean = ON_OSX
    @JvmField val EDIT_SHORTCUT_KEY_MODIFIER: Int = if (REPLACE_CTRL_KEY_WITH_CMD_KEY) 3072 else 192
    @JvmField val SHIFT_INVERTS_SCROLL_AXIS: Boolean = ON_OSX
    @JvmField val EMULATE_RIGHT_CLICK_WITH_CTRL_KEY: Boolean = ON_OSX
    @JvmField val RESTORE_KEY_STATE_AFTER_MOUSE_GRAB: Boolean = !ON_OSX
    private val KEYBOARD_DISPLAY_OVERRIDES: Map<String, String>

    @JvmStatic
    fun isQuitShortcutDown(): Boolean {
        val modifiers: Int = SDLKeyboard.SDL_GetModState().toInt()
        return if (ON_OSX) (modifiers and 3072) != 0 && InputConstants.isKeyDown(20) else (modifiers and 768) != 0 && InputConstants.isKeyDown(61)
    }

    @JvmStatic
    fun keyboardTranslationKey(name: String): String = KEYBOARD_DISPLAY_OVERRIDES.getOrDefault(name, name)

    init {
        KEYBOARD_DISPLAY_OVERRIDES = when (PLATFORM) {
            Util.OS.OSX -> mapOf("key.keyboard.left.alt" to "key.keyboard.left.option", "key.keyboard.right.alt" to "key.keyboard.right.option", "key.keyboard.left.win" to "key.keyboard.left.command", "key.keyboard.right.win" to "key.keyboard.right.command")
            Util.OS.WINDOWS -> mapOf("key.keyboard.left.win" to "key.keyboard.left.windows", "key.keyboard.right.win" to "key.keyboard.right.windows")
            Util.OS.LINUX -> mapOf("key.keyboard.left.win" to "key.keyboard.left.meta", "key.keyboard.right.win" to "key.keyboard.right.meta")
            else -> mapOf()
        }
    }
}
*///?}
