package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HudHintPlacementTest {
    private val root = IntSize(1920, 1080)
    private val pill = IntSize(240, 50)
    private val placement = HudHintPlacement(root, pill, 32f)

    private fun covers(slot: Offset, obstacle: Rect) =
        Rect(slot.x, slot.y, slot.x + pill.width, slot.y + pill.height).overlaps(obstacle)

    private val everySlotTaken = listOf(
        Rect(700f, 980f, 1220f, 1080f),
        Rect(800f, 0f, 1120f, 90f),
        Rect(0f, 900f, 500f, 1080f),
        Rect(1600f, 900f, 1920f, 1080f),
        Rect(0f, 0f, 560f, 20f),
        Rect(0f, 24f, 120f, 50f),
        Rect(1500f, 0f, 1920f, 400f),
    )

    @Test
    fun `an empty canvas uses the bottom centre`() {
        assertEquals(Offset(840f, 998f), placement.findClear(emptyList()))
    }

    @Test
    fun `a gap along an edge is used when every corner and centre is taken`() {
        val slot = placement.findClear(everySlotTaken)
        assertNotNull(slot)
        assertTrue(everySlotTaken.none { covers(slot!!, it) })
    }

    @Test
    fun `no slot is given when HUDs line every edge`() {
        val ring = listOf(
            Rect(0f, 0f, 1920f, 100f),
            Rect(0f, 980f, 1920f, 1080f),
            Rect(0f, 0f, 100f, 1080f),
            Rect(1820f, 0f, 1920f, 1080f),
        )
        assertNull(placement.findClear(ring))
    }

    @Test
    fun `a HUD growing a little towards the hint does not move it`() {
        val hud = Rect(0f, 980f, 1000f, 1080f)
        val slot = Offset(hud.right + 32f, 998f)
        assertTrue(placement.canStay(slot, listOf(hud)))
        assertTrue(placement.canStay(slot, listOf(hud.copy(right = hud.right + 20f))))
        assertFalse(placement.canStay(slot, listOf(hud.copy(right = hud.right + 40f))))
    }

    @Test
    fun `a slot outside a shrunken window is given up`() {
        val slot = placement.findClear(emptyList())!!
        assertFalse(HudHintPlacement(IntSize(1280, 720), pill, 32f).canStay(slot, emptyList()))
    }

    @Test
    fun `the button moves only once a HUD reaches it`() {
        val slots = HudHintSlots()
        assertTrue(slots.placeButton(placement, emptyList()) { emptyList() })
        val start = slots.button!!
        val beside = Rect(0f, 980f, start.x - 10f, 1080f)
        assertTrue(slots.placeButton(placement, listOf(beside)) { listOf(beside) })
        assertEquals(start, slots.button)
        val under = Rect(start.x, start.y, start.x + 10f, start.y + 10f)
        assertTrue(slots.placeButton(placement, listOf(under)) { listOf(under) })
        assertFalse(covers(slots.button!!, under))
    }
}
