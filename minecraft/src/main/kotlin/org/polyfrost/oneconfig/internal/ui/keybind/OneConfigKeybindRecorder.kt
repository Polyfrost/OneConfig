package org.polyfrost.oneconfig.internal.ui.keybind

/**
 * Implemented by the keybinds-screen mixin so an external recorder such as the Controlling key
 * handler can push keys into the same in-progress combo recording
 *
 * Only keys need this since mouse and release polling and commit go through the vanilla screen
 */
@JvmDefaultWithoutCompatibility
interface OneConfigKeybindRecorder {
    fun `oneconfig$isOurs`(): Boolean {
        throw UnsupportedOperationException()
    }

    fun `oneconfig$recordKey`(keyCode: Int) {
        throw UnsupportedOperationException()
    }

    fun `oneconfig$recordEscape`() {
        throw UnsupportedOperationException()
    }

    /**
     * Commits the recording once every recorded key and button is released. Called every frame.
     */
    fun `oneconfig$pollInputs`() {
        throw UnsupportedOperationException()
    }
}
