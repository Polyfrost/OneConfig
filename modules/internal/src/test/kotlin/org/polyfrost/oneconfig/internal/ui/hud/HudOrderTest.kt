package org.polyfrost.oneconfig.internal.ui.hud

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HudOrderTest {
    @Test
    fun movesPastEveryOtherHud() {
        assertEquals(4, hudOrderShift(listOf(0), listOf(0, 3), HudOrder.Front))
        assertEquals(-3, hudOrderShift(listOf(0), listOf(0, -2), HudOrder.Back))
    }

    @Test
    fun movesPastTheNextHudOnly() {
        assertEquals(1, hudOrderShift(listOf(0), listOf(0, 3), HudOrder.Forward))
        assertEquals(3, hudOrderShift(listOf(1), listOf(0, 3), HudOrder.Forward))
        assertEquals(-2, hudOrderShift(listOf(1), listOf(0, 3), HudOrder.Backward))
    }

    @Test
    fun staysPutWhenAlreadyThere() {
        assertEquals(0, hudOrderShift(listOf(4), listOf(0, 3), HudOrder.Front))
        assertEquals(0, hudOrderShift(listOf(4), listOf(0, 3), HudOrder.Forward))
        assertEquals(0, hudOrderShift(listOf(-1), listOf(0, 3), HudOrder.Backward))
        assertEquals(0, hudOrderShift(listOf(-1), listOf(0, 3), HudOrder.Back))
    }

    @Test
    fun hudsMovedTogetherAllGetPast() {
        assertEquals(3, hudOrderShift(listOf(1, 5), listOf(0, 3), HudOrder.Front))
        assertEquals(-6, hudOrderShift(listOf(1, 5), listOf(0, 3), HudOrder.Back))
    }
}
