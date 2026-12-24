package org.polyfrost.oneconfig.api.hud.v1;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudShouldDrawTest {
    static class RuleHud extends TextHud {
        boolean closing;
        boolean empty;
        boolean previews = true;
        RuleHud(String id) { super(id, "Rule Hud", Hud.Category.getINFO(), "", ""); }
        @Override public String getText() { return "hi"; }
        @Override public boolean shouldShow() { return !empty; }
        @Override public boolean drawsWhileHidden() { return closing; }
        @Override public boolean getPreviewsBehindMenu() { return previews; }
    }

    private RuleHud hud;

    @BeforeEach
    void setUp() {
        ConfigManager.active();
        resetGlobals();
        hud = new RuleHud("rule-hud");
    }

    @AfterEach
    void resetGlobals() {
        HudManager.resetAllHudsKey();
        HudManager.isConfigUiOpen = false;
        HudManager.setHideInMenu(false);
        HudManager.isGuiHidden = false;
        HudManager.isDebugScreenVisible = false;
        HudManager.isTabListVisible = false;
        HudManager.isGuiScreenOpen = false;
        HudManager.isChatScreenOpen = false;
    }

    private void pressVisibilityKey() {
        hud.setVisibilityKeyMode(KeyPressMode.Toggle);
        hud.visibilityKeyInput(true);
        hud.visibilityKeyInput(false);
    }

    @Test
    void hiddenHudIsNotDrawn() {
        assertTrue(HudManager.shouldDraw(hud));
        hud.setHidden(true);
        assertFalse(HudManager.shouldDraw(hud));
        hud.closing = true;
        assertTrue(HudManager.shouldDraw(hud), "a closing animation keeps drawing");
    }

    @Test
    void hudWithNothingToShowIsNotDrawn() {
        hud.empty = true;
        assertFalse(HudManager.shouldDraw(hud));
    }

    @Test
    void visibilityKeyFlipsTheHiddenSetting() {
        pressVisibilityKey();
        assertFalse(HudManager.shouldDraw(hud));
        hud.setHidden(true);
        assertTrue(HudManager.shouldDraw(hud), "the key shows a hidden HUD");
    }

    @Test
    void hideAllKeyBeatsTheVisibilityKey() {
        hud.setHidden(true);
        pressVisibilityKey();
        HudManager.allHudsKeyInput(true, KeyPressMode.Held, 0L);
        assertFalse(HudManager.shouldDraw(hud));
        HudManager.allHudsKeyInput(false, KeyPressMode.Held, 0L);
        assertTrue(HudManager.shouldDraw(hud));
    }

    @Test
    void hiddenGuiHidesHuds() {
        HudManager.isGuiHidden = true;
        assertFalse(HudManager.shouldDraw(hud));
    }

    @Test
    void debugScreenAndTabListFollowTheirSettings() {
        HudManager.isDebugScreenVisible = true;
        assertTrue(HudManager.shouldDraw(hud));
        hud.setShowInF3(false);
        assertFalse(HudManager.shouldDraw(hud));

        HudManager.isDebugScreenVisible = false;
        HudManager.isTabListVisible = true;
        assertTrue(HudManager.shouldDraw(hud));
        hud.setShowInTab(false);
        assertFalse(HudManager.shouldDraw(hud));
    }

    @Test
    void chatIsNotGovernedByShowInGuis() {
        HudManager.isGuiScreenOpen = true;
        hud.setShowInScreens(false);
        assertFalse(HudManager.shouldDraw(hud));

        HudManager.isChatScreenOpen = true;
        assertTrue(HudManager.shouldDraw(hud));
        hud.setShowInScreens(true);
        hud.setShowInChat(false);
        assertFalse(HudManager.shouldDraw(hud));
    }

    @Test
    void previewsIgnoreEveryRule() {
        hud.empty = true;
        hud.setHidden(true);
        hud.setShowInScreens(false);
        HudManager.isGuiHidden = true;
        HudManager.isGuiScreenOpen = true;
        HudManager.isConfigUiOpen = true;
        assertTrue(HudManager.shouldDraw(hud));
    }

    @Test
    void menuKeepsHudsWithoutAPreviewAsInGame() {
        hud.previews = false;
        hud.setShowInScreens(false);
        HudManager.isGuiScreenOpen = true;
        HudManager.isConfigUiOpen = true;
        assertTrue(HudManager.shouldDraw(hud), "the OneConfig menu does not count as a GUI");
        hud.setHidden(true);
        assertFalse(HudManager.shouldDraw(hud));
    }

    @Test
    void hideInMenuOnlyAppliesWhileTheMenuIsOpen() {
        HudManager.setHideInMenu(true);
        assertTrue(HudManager.shouldDraw(hud));
        HudManager.isConfigUiOpen = true;
        assertFalse(HudManager.shouldDraw(hud));
        assertTrue(HudManager.passesVisibilityRules(hud), "hidden HUDs are still laid out");
    }

    @Test
    void replacedHudIsNotDrawn() throws Exception {
        RuleHud owner = new RuleHud("rule-owner-hud");
        HudManager.INSTANCE.getActiveInstances().add(owner);
        HudManager.INSTANCE.getActiveInstances().add(hud);
        AutoCloseable suppression = HudSuppression.suppress(owner, "rule-hud", "replaced");
        try {
            refreshSuppressed();
            assertFalse(HudManager.shouldDraw(hud));
            assertTrue(HudManager.shouldDraw(owner));
            HudManager.isConfigUiOpen = true;
            assertTrue(HudManager.shouldDraw(hud), "previews still show it");
            HudManager.isConfigUiOpen = false;
            owner.empty = true;
            refreshSuppressed();
            assertTrue(HudManager.shouldDraw(hud), "a HUD with nothing to show replaces nothing");
        } finally {
            suppression.close();
            HudManager.INSTANCE.getActiveInstances().remove(owner);
            HudManager.INSTANCE.getActiveInstances().remove(hud);
            refreshSuppressed();
        }
    }

    private static void refreshSuppressed() throws Exception {
        Method m = HudManager.class.getDeclaredMethod("refreshSuppressed");
        m.setAccessible(true);
        m.invoke(HudManager.INSTANCE);
    }
}
