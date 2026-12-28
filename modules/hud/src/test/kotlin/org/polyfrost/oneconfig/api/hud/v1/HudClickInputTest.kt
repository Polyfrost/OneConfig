package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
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
    private var clicks = 0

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
        hud.clickRegion("button", 0f, 0f, 20f, 20f) { clicks++ }
    }

    private fun movePointerOntoRegion() {
        HudClickInput.updatePointer(hud.frameX + 5f, hud.frameY + 5f, true)
    }

    private fun beginFrame() {
        movePointerOntoRegion()
        HudClickInput.beginFrame()
    }

    @Test
    fun clickDuringLongFrameRegisters() {
        beginFrame()
        drawHud()
        Thread.sleep(LONG_FRAME_MILLIS)
        movePointerOntoRegion()

        assertTrue(HudClickInput.consumeButton(LEFT, true))
        assertTrue(HudClickInput.consumeButton(LEFT, false))
        assertEquals(1, clicks)
    }

    @Test
    fun regionExpiresOnceItsHudStopsDeclaringIt() {
        beginFrame()
        drawHud()
        Thread.sleep(LONG_FRAME_MILLIS)
        beginFrame()
        HudClickInput.markDrawn()
        movePointerOntoRegion()

        assertFalse(HudClickInput.consumeButton(LEFT, true))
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
        private const val LONG_FRAME_MILLIS = 300L
    }
}
