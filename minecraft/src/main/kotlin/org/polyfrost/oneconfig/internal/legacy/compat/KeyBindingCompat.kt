package org.polyfrost.oneconfig.internal.legacy.compat

//? if = 1.8.9 {
/*import org.polyfrost.oneconfig.internal.legacy.InputConstants
import net.minecraft.client.KeyMapping
import org.polyfrost.oneconfig.internal.legacy.KeyCodes

@JvmDefaultWithoutCompatibility
interface KeyBindingCompat {
    fun saveString(): String = KeyCodes.fromLegacy((this as Any as KeyMapping).keyCode).name

    val defaultKey: InputConstants.Key
        get() = KeyCodes.fromLegacy((this as Any as KeyMapping).defaultKeyCode)

    fun setKey(key: InputConstants.Key) {
        (this as Any as KeyMapping).keyCode = KeyCodes.toLegacy(key)
    }
}
*///?}
