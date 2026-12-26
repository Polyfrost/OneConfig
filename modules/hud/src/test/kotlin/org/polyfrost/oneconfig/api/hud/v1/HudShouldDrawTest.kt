package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode

class HudShouldDrawTest {
    private class RuleHud(id: String) : TextHud(id, "Rule Hud", Hud.Category.INFO, "", "") {
        var closing = false
        var empty = false
        var previews = true

        override fun getText(): String = "hi"
        override fun shouldShow(): Boolean = !empty
        override fun drawsWhileHidden(): Boolean = closing
        override val previewsBehindMenu: Boolean get() = previews
    }

    private val hud: RuleHud by lazy { RuleHud("rule-hud") }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        resetGlobals()
    }

    @AfterEach
    fun resetGlobals() {
        HudManager.resetAllHudsKey()
        HudManager.isConfigUiOpen = false
        HudManager.hideInMenu = false
        HudManager.isGuiHidden = false
        HudManager.isDebugScreenVisible = false
        HudManager.isTabListVisible = false
        HudManager.isGuiScreenOpen = false
        HudManager.isChatScreenOpen = false
    }

    private fun pressVisibilityKey() {
        hud.visibilityKeyMode = KeyPressMode.Toggle
        hud.visibilityKeyInput(true)
        hud.visibilityKeyInput(false)
    }

    @Test
    fun hiddenHudIsNotDrawn() {
        assertTrue(HudManager.shouldDraw(hud))
        hud.hidden = true
        assertFalse(HudManager.shouldDraw(hud))
        hud.closing = true
        assertTrue(HudManager.shouldDraw(hud), "a closing animation keeps drawing")
    }

    @Test
    fun hudWithNothingToShowIsNotDrawn() {
        hud.empty = true
        assertFalse(HudManager.shouldDraw(hud))
    }

    @Test
    fun visibilityKeyFlipsTheHiddenSetting() {
        pressVisibilityKey()
        assertFalse(HudManager.shouldDraw(hud))
        hud.hidden = true
        assertTrue(HudManager.shouldDraw(hud), "the key shows a hidden HUD")
    }

    @Test
    fun hideAllKeyBeatsTheVisibilityKey() {
        hud.hidden = true
        pressVisibilityKey()
        HudManager.allHudsKeyInput(true, KeyPressMode.Held, 0L)
        assertFalse(HudManager.shouldDraw(hud))
        HudManager.allHudsKeyInput(false, KeyPressMode.Held, 0L)
        assertTrue(HudManager.shouldDraw(hud))
    }

    @Test
    fun hiddenGuiHidesHuds() {
        HudManager.isGuiHidden = true
        assertFalse(HudManager.shouldDraw(hud))
    }

    @Test
    fun debugScreenAndTabListFollowTheirSettings() {
        HudManager.isDebugScreenVisible = true
        assertTrue(HudManager.shouldDraw(hud))
        hud.showInF3 = false
        assertFalse(HudManager.shouldDraw(hud))

        HudManager.isDebugScreenVisible = false
        HudManager.isTabListVisible = true
        assertTrue(HudManager.shouldDraw(hud))
        hud.showInTab = false
        assertFalse(HudManager.shouldDraw(hud))
    }

    @Test
    fun chatIsNotGovernedByShowInGuis() {
        HudManager.isGuiScreenOpen = true
        hud.showInScreens = false
        assertFalse(HudManager.shouldDraw(hud))

        HudManager.isChatScreenOpen = true
        assertTrue(HudManager.shouldDraw(hud))
        hud.showInScreens = true
        hud.showInChat = false
        assertFalse(HudManager.shouldDraw(hud))
    }

    @Test
    fun previewsIgnoreEveryRule() {
        hud.empty = true
        hud.hidden = true
        hud.showInScreens = false
        HudManager.isGuiHidden = true
        HudManager.isGuiScreenOpen = true
        HudManager.isConfigUiOpen = true
        assertTrue(HudManager.shouldDraw(hud))
    }

    @Test
    fun menuKeepsHudsWithoutAPreviewAsInGame() {
        hud.previews = false
        hud.showInScreens = false
        HudManager.isGuiScreenOpen = true
        HudManager.isConfigUiOpen = true
        assertTrue(HudManager.shouldDraw(hud), "the OneConfig menu does not count as a GUI")
        hud.hidden = true
        assertFalse(HudManager.shouldDraw(hud))
    }

    @Test
    fun hideInMenuOnlyAppliesWhileTheMenuIsOpen() {
        HudManager.hideInMenu = true
        assertTrue(HudManager.shouldDraw(hud))
        HudManager.isConfigUiOpen = true
        assertFalse(HudManager.shouldDraw(hud))
        assertTrue(HudManager.passesVisibilityRules(hud), "hidden HUDs are still laid out")
    }

    @OptIn(ExperimentalOneConfigUiApi::class) // replacing HUDs is still experimental
    @Test
    fun replacedHudIsNotDrawn() {
        val owner = RuleHud("rule-owner-hud")
        HudManager.activeInstances.add(owner)
        HudManager.activeInstances.add(hud)
        val suppression = owner.suppress("rule-hud", "replaced")
        try {
            refreshSuppressed()
            assertFalse(HudManager.shouldDraw(hud))
            assertTrue(HudManager.shouldDraw(owner))
            HudManager.isConfigUiOpen = true
            assertTrue(HudManager.shouldDraw(hud), "previews still show it")
            HudManager.isConfigUiOpen = false
            owner.empty = true
            refreshSuppressed()
            assertTrue(HudManager.shouldDraw(hud), "a HUD with nothing to show replaces nothing")
        } finally {
            suppression.close()
            HudManager.activeInstances.remove(owner)
            HudManager.activeInstances.remove(hud)
            refreshSuppressed()
        }
    }

    private fun refreshSuppressed() {
        val refresh = HudManager::class.java.getDeclaredMethod("refreshSuppressed")
        refresh.isAccessible = true
        refresh.invoke(HudManager)
    }
}
