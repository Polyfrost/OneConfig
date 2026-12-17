package org.polyfrost.oneconfig.internal.ui.keybind;

/**
 * Implemented by the keybinds-screen mixin so an external recorder such as the Controlling key
 * handler can push keys into the same in-progress combo recording
 * <p>
 * Only keys need this since mouse and release polling and commit go through the vanilla screen
 */
public interface OneConfigKeybindRecorder {
    default boolean oneconfig$isOurs() {
        throw new UnsupportedOperationException();
    }

    default void oneconfig$recordKey(int keyCode) {
        throw new UnsupportedOperationException();
    }

    default void oneconfig$recordEscape() {
        throw new UnsupportedOperationException();
    }

    /**
     * Commits the recording once every recorded key and button is released. Called every frame.
     */
    default void oneconfig$pollInputs() {
        throw new UnsupportedOperationException();
    }
}
