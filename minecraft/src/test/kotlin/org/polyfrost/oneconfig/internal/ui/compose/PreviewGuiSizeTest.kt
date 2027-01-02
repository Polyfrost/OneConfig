package org.polyfrost.oneconfig.internal.ui.compose

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PreviewGuiSizeTest {
    @Test
    fun roundsUpToWholeGuiUnits() {
        assertEquals(100, previewGuiSize(199, 1, 1, 2))
        assertEquals(100, previewGuiSize(200, 1, 1, 2))
        assertEquals(67, previewGuiSize(199, 1, 1, 3))
        assertEquals(199, previewGuiSize(199, 1, 1, 1))
        assertEquals(1, previewGuiSize(3, 1, 1, 4))
    }

    @Test
    fun usesFramebufferPixels() {
        assertEquals(100, previewGuiSize(100, 2, 1, 2))
        assertEquals(134, previewGuiSize(200, 2, 1, 3))
        assertEquals(150, previewGuiSize(199, 3, 2, 2))
        assertEquals(102, previewGuiSize(170, 1920, 1600, 2))
    }

    @Test
    fun coversThePanelWithLessThanOneUnitLeftOver() {
        for (scale in 1..8) for (viewport in listOf(4, 5, 6, 8)) for (size in 1..600) {
            val leftOver = previewGuiSize(size, viewport, 4, scale) * scale * 4 - size * viewport
            assertTrue(leftOver in 0 until scale * 4, "$size at pixel ratio $viewport/4 and GUI scale $scale leaves $leftOver/4")
        }
    }
}
