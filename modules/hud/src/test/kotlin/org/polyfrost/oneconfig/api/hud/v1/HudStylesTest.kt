package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

@OptIn(ExperimentalOneConfigUiApi::class)
class HudStylesTest {
    private class PlainHud : TextHud("style-plain", "Style Plain HUD", Hud.Category.INFO, "", "") {
        init {
            showBackground = false
            pad(0f)
        }

        fun pad(value: Float) {
            padTop = value
            padBottom = value
            padLeft = value
            padRight = value
        }

        override fun getText(): String = "hi"
    }

    private val hud: PlainHud by lazy { PlainHud() }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        HudManager.register(hud, MOD)
    }

    @AfterEach
    fun tearDown() {
        HudManager.unregister(hud, true, false)
    }

    private fun paddings() = listOf(hud.padTop, hud.padBottom, hud.padLeft, hud.padRight).distinct()

    private fun sides(value: Float) =
        HudStyle(background = true, paddingTop = value, paddingBottom = value, paddingLeft = value, paddingRight = value)

    @Test
    fun stockValuesKeepTheBuiltInLook() {
        HudStyles.setDefault(MOD, sides(4f))
        assertFalse(hud.showBackground)
        assertEquals(listOf(0f), paddings())

        HudStyles.setDefault(MOD, sides(8f))
        assertEquals(listOf(8f), paddings())

        HudStyles.setDefault(MOD, sides(4f))
        assertEquals(listOf(0f), paddings())
    }

    @Test
    fun changedValuesAreKept() {
        hud.showBackground = true
        hud.pad(6f)
        HudStyles.setDefault(MOD, sides(8f))
        assertTrue(hud.showBackground)
        assertEquals(listOf(6f), paddings())
    }

    private companion object {
        const val MOD = "style-test.json"
    }
}
