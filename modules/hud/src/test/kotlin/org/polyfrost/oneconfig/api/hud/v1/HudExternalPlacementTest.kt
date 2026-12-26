package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager

class HudExternalPlacementTest {
    open class PlainHud : TextHud("plain-hud", "Plain Hud", Hud.Category.INFO, "", "") {
        public override fun getText(): String = "hi"
    }

    class MovedHud : PlainHud() {
        override val externalPlacement: ExternalPlacement
            get() = ExternalPlacement("HUDMover", true, false)
    }

    @Test
    fun externalPlacementDefaultsToNull() {
        ConfigManager.active()
        assertNull(PlainHud().externalPlacement)
    }

    @Test
    fun externalPlacementCanBeOverridden() {
        ConfigManager.active()
        val placement = MovedHud().externalPlacement
        assertEquals("HUDMover", placement.mod)
        assertEquals(ExternalPlacement("HUDMover", true, false), placement)
    }
}
