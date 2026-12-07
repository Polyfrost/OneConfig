package org.polyfrost.oneconfig.api.hud.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudVisibilityKeyTest {
    static class PlainHud extends TextHud {
        PlainHud() {
            super("visibility-key-hud", "Visibility Key Hud", Hud.Category.getINFO(), "", "");
        }
        @Override public String getText() { return "hi"; }
    }

    private static OneConfigKeybind unresolvedKey() {
        OneConfigKeybind bind = new OneConfigKeybind(null, null, (byte) 0, 0L, down -> true);
        bind.setUnresolvedKeyInputs(Collections.singletonList("key.keyboard.f24"));
        return bind;
    }

    @Test
    void unresolvedKeyKeepsSavedToggleWithoutApplyingIt() {
        ConfigManager.active();
        PlainHud hud = new PlainHud();
        hud.setVisibilityKeyMode(KeyPressMode.Toggle);
        hud.setVisibilityKeybind(unresolvedKey());
        hud.setVisibilityKeyToggled(true);
        assertTrue(hud.getVisibilityKeyToggled());
        assertFalse(hud.getVisibilityKeyActive());

        hud.setVisibilityKeybind(unresolvedKey());
        assertTrue(hud.getVisibilityKeyToggled());

        hud.releaseVisibilityKey();
        assertTrue(hud.getVisibilityKeyToggled());
        assertFalse(hud.getVisibilityKeyActive());
    }
}
