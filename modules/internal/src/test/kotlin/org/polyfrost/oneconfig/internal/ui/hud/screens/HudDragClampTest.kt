package org.polyfrost.oneconfig.internal.ui.hud.screens

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.TextHud

class HudDragClampTest {
    private class PlainHud(id: String) : TextHud(id, "Drag Clamp Hud", Hud.Category.INFO, "", "") {
        override fun getText(): String = "hi"
    }

    private fun place(id: String, x: Float): Hud = PlainHud(id).apply {
        hidden = false
        renderedW = 50f
        renderedH = 20f
        setAbsolutePosition(x, 100f)
    }

    @Test
    fun `dragging independent HUDs into the screen edge keeps their spacing`() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        val left = place("drag-clamp-left", 0f)
        val right = place("drag-clamp-right", 100f)

        moveHudsFrom(mapOf(left to (left.x to left.y), right to (right.x to right.y)), -20f, 0f)

        assertEquals(0f, left.x, 0.01f)
        assertEquals(100f, right.x, 0.01f)
    }
}
