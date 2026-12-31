package org.polyfrost.oneconfig.internal.ui.compose

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PreviewGuiSizeTest {
    @Test
    fun roundsUpToWholeGuiUnits() {
        assertEquals(100, previewGuiSize(199, 1f, 2))
        assertEquals(100, previewGuiSize(200, 1f, 2))
        assertEquals(67, previewGuiSize(199, 1f, 3))
        assertEquals(199, previewGuiSize(199, 1f, 1))
        assertEquals(1, previewGuiSize(3, 1f, 4))
    }

    @Test
    fun usesFramebufferPixels() {
        assertEquals(100, previewGuiSize(100, 2f, 2))
        assertEquals(134, previewGuiSize(200, 2f, 3))
        assertEquals(150, previewGuiSize(199, 1.5f, 2))
    }

    @Test
    fun coversThePanelWithLessThanOneUnitLeftOver() {
        for (scale in 1..8) for (ratio in floatArrayOf(1f, 1.25f, 1.5f, 2f)) for (size in 1..600) {
            val leftOver = previewGuiSize(size, ratio, scale) * scale - size * ratio
            assertTrue(leftOver >= 0f && leftOver < scale, "$size at pixel ratio $ratio and GUI scale $scale leaves $leftOver")
        }
    }
}
