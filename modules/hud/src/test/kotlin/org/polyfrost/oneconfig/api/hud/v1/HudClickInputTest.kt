package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

@OptIn(ExperimentalOneConfigUiApi::class) // clicks on HUDs are still experimental
class HudClickInputTest {
    private class ClickHud : TextHud("click-hud", "Click Hud", Hud.Category.INFO, "", "") {
        override fun getText(): String = "hi"
    }

    private val hud = ClickHud()

    @BeforeEach
    fun showHud() {
        ConfigManager.active()
        HudManager.activeInstances.add(hud)
        hud.isVisible.value = true
    }

    @AfterEach
    fun removeHud() {
        hud.removeClickRegion("button")
        HudManager.activeInstances.remove(hud)
    }

    private fun drawHud() {
        HudClickInput.markDrawn()
        hud.clickRegion("button", 0f, 0f, 20f, 20f) {}
    }

    private fun movePointerOntoRegion() {
        HudClickInput.updatePointer(hud.frameX + 5f, hud.frameY + 5f, true)
    }

    private fun beginFrame() {
        movePointerOntoRegion()
        HudClickInput.beginFrame()
    }

    @Test
    fun clickPassesThroughHudThatIsNoLongerDrawn() {
        beginFrame()
        drawHud()
        beginFrame()
        movePointerOntoRegion()

        assertFalse(HudClickInput.consumeButton(LEFT, true))
    }

    private companion object {
        private val LEFT = HudMouseButton.Left.ordinal
    }
}
