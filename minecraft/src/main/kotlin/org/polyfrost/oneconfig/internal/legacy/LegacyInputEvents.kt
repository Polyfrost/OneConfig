package org.polyfrost.oneconfig.internal.legacy

//? if = 1.8.9 {
/*import net.minecraft.client.Minecraft
import org.lwjgl.input.Keyboard
import org.lwjgl.input.Mouse
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.KeyInputEvent
import org.polyfrost.oneconfig.api.event.v1.events.MouseInputEvent
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsRenderer
import pl.tomgirl.pylon.window.DisplaySdl

object LegacyInputEvents {

    @JvmStatic
    fun postKeyboard() {
        val keyCode = Keyboard.getEventKey()
        if (keyCode > 0) {
            val state = if (Keyboard.isRepeatEvent()) KeyInputEvent.REPEAT else if (Keyboard.getEventKeyState()) KeyInputEvent.PRESSED else KeyInputEvent.RELEASED
            EventManager.INSTANCE.post(KeyInputEvent(KeyCodes.fromLegacy(keyCode).value, 0.toChar(), state))
        }

        val character = Keyboard.getEventCharacter()
        if (character.code != 0) {
            EventManager.INSTANCE.post(KeyInputEvent(0, character, KeyInputEvent.PRESSED))
        }
    }

    @JvmStatic
    fun postMouse(): Boolean {
        val button = Mouse.getEventButton()
        if (button >= 0) {
            val key = KeyCodes.mouseFromLegacy(button)
            val pressed = Mouse.getEventButtonState()
            if (NotificationsRenderer.consumeMouseButton(key, pressed)) return true
            EventManager.INSTANCE.post(MouseInputEvent(key, if (pressed) 1 else 0))
            return false
        }

        if (Mouse.getEventDWheel() != 0 && Minecraft.getInstance().screen != null && NotificationsRenderer.isPointerOverToast()) return true

        if (Mouse.getEventDWheel() != 0 || Minecraft.getInstance().screen == null || (Mouse.getEventDX() == 0 && Mouse.getEventDY() == 0)) return false

        val display = DisplaySdl.instance()
        val scaleX = display.width.toFloat() / display.windowWidth
        val scaleY = display.height.toFloat() / display.windowHeight
        val x = Mouse.getEventX() / scaleX
        val y = (display.height - 1 - Mouse.getEventY()) / scaleY
        MouseInputEvent.Moved.post(x, y)
        return false
    }
}
*///?}
