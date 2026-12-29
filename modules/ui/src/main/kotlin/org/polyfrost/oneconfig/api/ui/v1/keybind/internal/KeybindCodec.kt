package org.polyfrost.oneconfig.api.ui.v1.keybind.internal

public interface KeybindCodec {
    public fun keyName(code: Int): String?

    public fun keyCode(name: String): Int?

    public fun mouseName(button: Int): String?

    public fun mouseButton(name: String): Int?

    public fun legacyKeyName(glfwCode: Int): String?

    public fun legacyMouseName(glfwButton: Int): String?
}
