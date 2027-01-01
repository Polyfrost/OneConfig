package org.polyfrost.oneconfig.internal.ui.hud

import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.geometry.Rect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class VanillaHudFootprintTest {
    private val chat = Rect(0f, 400f, 330f, 480f)
    private val sidebar = Rect(820f, 180f, 960f, 340f)
    private val hotbar = Rect(390f, 500f, 570f, 540f)
    private val uncached = Rect(470f, 260f, 490f, 280f)

    private fun frame(pass: Int, vararg elements: Rect): Set<Rect> {
        VanillaHudFootprint.begin(false, pass)
        for (r in elements) VanillaHudFootprint.add(r.left, r.top, r.right, r.bottom)
        VanillaHudFootprint.end(960f, 540f)
        return VanillaHudFootprint.rects.toSet()
    }

    @BeforeEach
    fun reset() {
        VanillaHudFootprint.reset()
        frame(VanillaHudFootprint.FULL_CAPTURE)
    }

    @Test
    fun `a full capture is published at once`() {
        assertEquals(setOf(chat, hotbar), frame(VanillaHudFootprint.FULL_CAPTURE, chat, hotbar))
    }

    @Test
    fun `passes keep every element on every frame`() {
        val all = setOf(chat, sidebar, hotbar, uncached)
        frame(1, hotbar, uncached)
        frame(2, uncached)
        frame(3, chat, sidebar, uncached)
        repeat(3) {
            assertEquals(all, frame(0, uncached))
            assertEquals(all, frame(0, uncached))
            assertEquals(all, frame(1, hotbar, uncached))
            assertEquals(all, frame(2, uncached))
            assertEquals(all, frame(3, chat, sidebar, uncached))
        }
    }

    @Test
    fun `a cycle counts when its first pass draws nothing`() {
        frame(1)
        frame(2, hotbar)
        assertEquals(setOf(hotbar), frame(0))
    }

    @Test
    fun `an element that stops drawing is gone after the next cycle`() {
        frame(1, hotbar)
        frame(2, chat)
        frame(1, hotbar)
        frame(2)
        assertEquals(setOf(hotbar), frame(0))
    }

    @Test
    fun `frames outside a cycle are not captured`() {
        frame(1, hotbar)
        frame(0)
        VanillaHudFootprint.begin(false, 0)
        assertFalse(VanillaHudFootprint.isCapturing())
        VanillaHudFootprint.begin(false, 2)
        assertFalse(VanillaHudFootprint.isCapturing())
    }

    @Test
    fun `sampling between passes does not cut the cycle short`() {
        frame(1, hotbar)
        VanillaHudFootprint.begin(true)
        VanillaHudFootprint.add(sidebar.left, sidebar.top, sidebar.right, sidebar.bottom)
        VanillaHudFootprint.end(960f, 540f)
        frame(2, chat)
        assertEquals(setOf(hotbar, chat), frame(0))
    }

    @Test
    fun `a cycle joined halfway or left open is not published`() {
        val before = frame(VanillaHudFootprint.FULL_CAPTURE, chat, hotbar)
        frame(2, chat)
        assertEquals(before, frame(0))
        frame(1, hotbar)
        VanillaHudFootprint.reset()
        assertEquals(before, frame(1, hotbar))
    }

    @Test
    fun `a full capture drops the open cycle and the next one is published`() {
        frame(1, hotbar)
        VanillaHudFootprint.begin(false, 2)
        val full = frame(VanillaHudFootprint.FULL_CAPTURE, chat, hotbar)
        assertEquals(setOf(chat, hotbar), full)
        assertEquals(full, frame(3, sidebar))
        assertEquals(full, frame(0))
        frame(1, hotbar)
        frame(2, sidebar)
        assertEquals(setOf(hotbar, sidebar), frame(0))
    }

    @Test
    fun `readers of the measured size see it change`() {
        VanillaHudFootprint.begin()
        VanillaHudFootprint.end(1920f, 1080f)
        val size = derivedStateOf { VanillaHudFootprint.measuredWidth to VanillaHudFootprint.measuredHeight }
        assertEquals(1920f to 1080f, size.value)
        frame(VanillaHudFootprint.FULL_CAPTURE)
        assertEquals(960f to 540f, size.value)
    }
}
