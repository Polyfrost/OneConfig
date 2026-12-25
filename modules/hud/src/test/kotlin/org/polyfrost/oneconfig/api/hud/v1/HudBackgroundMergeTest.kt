package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager

class HudBackgroundMergeTest {
    class PlainHud(id: String) : TextHud(id, "Merge Hud", Hud.Category.INFO, "", "") {
        public override fun getText(): String = "hi"
    }

    @Test
    fun outerCornersKeepTheirOwnRadius() {
        val corners = corners(
            listOf(floatArrayOf(0f, 0f, 100f, 20f), floatArrayOf(0f, 20f, 100f, 20f)),
            4f, 10f
        )
        assertEquals(mapOf("0,0" to 4f, "100,0" to 4f, "100,40" to 10f, "0,40" to 10f), corners)
    }

    @Test
    fun stepTakesTheSmallerRadius() {
        val corners = corners(
            listOf(floatArrayOf(0f, 0f, 100f, 20f), floatArrayOf(0f, 20f, 60f, 20f)),
            10f, 4f
        )
        assertEquals(
            mapOf("0,0" to 10f, "100,0" to 10f, "100,20" to 10f, "60,20" to 4f, "60,40" to 4f, "0,40" to 4f),
            corners
        )
    }

    @Test
    fun steppedStackTracesOneClockwiseLoop() {
        val loops = HudBackgroundMerge.outlines(
            listOf(floatArrayOf(100f, 100f, 60f, 20f), floatArrayOf(100f, 121f, 40f, 20f)),
            floatArrayOf(0f, 0f)
        )
        assertEquals(1, loops.size)
        // clockwise with y down from the top-left corner, collinear points dropped and the 1px gap snapped shut
        assertArrayEquals(
            floatArrayOf(100f, 100f, 160f, 100f, 160f, 120.5f, 140f, 120.5f, 140f, 141f, 100f, 141f),
            fromTopLeft(loops[0].points)
        )
    }

    @Test
    fun stackedParentGrowingDoesNotShiftChild() {
        screen()
        val top = place("stack-top", HudAnchor.TopLeft, 100f, 100f, 100f, 20f)
        val bottom = place("stack-bottom", HudAnchor.TopLeft, 120f, 120f, 60f, 20f)
        val huds = listOf(top, bottom)
        assertEquals(1, link(huds))
        top.renderedW = 160f
        assertEquals(120f, bottom.x, 0.01f)
        assertEquals(1, link(huds))
        top.renderedW = 220f
        assertEquals(120f, bottom.x, 0.01f)
    }

    @Test
    fun mergedHudsClampedOnScreenMoveAsOne() {
        screen()
        val top = place("clamped-top", HudAnchor.TopLeft, 0f, 100f, 100f, 20f)
        val bottom = place("clamped-bottom", HudAnchor.TopLeft, 0f, 120f, 60f, 20f)
        storeLeftX(top, -30f)
        storeLeftX(bottom, -20f)
        assertEquals(1, link(listOf(top, bottom)))
        assertEquals(0f, top.x, 0.01f)
        assertEquals(10f, bottom.x, 0.01f)
    }

    @Test
    fun clampOnTheLiveScreenDoesNotMergeHudsApartInTheLayout() {
        screen()
        val top = place("ref-top", HudAnchor.TopLeft, 0f, 100f, 100f, 20f)
        val bottom = place("ref-bottom", HudAnchor.TopLeft, 0f, 120f, 100f, 20f)
        storeLeftX(top, 860f)
        storeLeftX(bottom, 1100f)
        HudManager.guiScreenWidth = 1200f
        try {
            assertEquals(0, link(listOf(top, bottom)))
            assertEquals(1100f, bottom.x, 0.01f)
        } finally {
            HudManager.guiScreenWidth = 960f
        }
    }

    @Test
    fun growthAnchorChangeKeepsTheClampedEdge() {
        screen()
        val hud = place("clamped-growth", HudAnchor.TopLeft, 0f, 100f, 100f, 20f)
        storeLeftX(hud, -10f)
        assertEquals(0f, hud.x, 0.01f)
        hud.setGrowthAnchorKeepingPosition(HudAnchor.TopRight)
        hud.renderedW = 50f
        assertEquals(50f, hud.x, 0.01f)
    }

    @Test
    fun stackedRightGrowingParentDoesNotShiftFlushChild() {
        screen()
        val top = place("flush-top", HudAnchor.TopRight, 100f, 100f, 100f, 20f)
        val bottom = place("flush-bottom", HudAnchor.TopLeft, 100f, 120f, 100f, 20f)
        val huds = listOf(top, bottom)
        assertEquals(1, link(huds))
        top.renderedW = 160f
        assertEquals(40f, top.x, 0.01f)
        assertEquals(100f, bottom.x, 0.01f)
    }

    @Test
    fun sideBySideGrowingDoesNotShiftNeighbour() {
        screen()
        val left = place("row-left", HudAnchor.TopLeft, 100f, 100f, 100f, 40f)
        val right = place("row-right", HudAnchor.TopLeft, 200f, 110f, 80f, 20f)
        val huds = listOf(left, right)
        assertEquals(1, link(huds))
        right.renderedW = 140f
        assertEquals(100f, left.x, 0.01f)
        assertEquals(200f, right.x, 0.01f)
        assertEquals(110f, right.y, 0.01f)
        assertEquals(1, link(huds))
        left.renderedW = 130f
        assertEquals(230f, right.x, 0.01f)
        assertEquals(110f, right.y, 0.01f)
    }

    @Test
    fun flushChildGrowingAgainstItsAnchorStaysMerged() {
        screen()
        val top = place("edge-top", HudAnchor.TopLeft, 100f, 100f, 100f, 20f)
        val bottom = place("edge-bottom", HudAnchor.TopRight, 100f, 120f, 50f, 20f)
        val huds = listOf(top, bottom)
        assertEquals(1, link(huds))
        bottom.renderedW = 100f
        assertEquals(100f, bottom.x, 0.01f)
        assertEquals(1, link(huds))
    }

    @Test
    fun growthAnchorChangeChangesLayoutKey() {
        screen()
        val a = place("key-a", HudAnchor.TopLeft, 100f, 100f, 100f, 20f)
        val b = place("key-b", HudAnchor.TopLeft, 100f, 120f, 100f, 20f)
        val huds = listOf(a, b)
        val before = HudBackgroundMerge.layoutKey(huds)
        b.setGrowthAnchorKeepingPosition(HudAnchor.TopRight)
        assertNotEquals(before, HudBackgroundMerge.layoutKey(huds))
    }

    @Test
    fun scaledHudsStillMerge() {
        ConfigManager.active()
        val a = PlainHud("merge-a")
        val b = PlainHud("merge-b")
        b.customScale = 1.35f
        assertTrue(HudManager.backgroundStylesMatch(a, b))
    }

    private companion object {

        private fun corners(rects: List<FloatArray>, vararg radii: Float): Map<String, Float> {
            val loops = HudBackgroundMerge.outlines(rects, radii)
            assertEquals(1, loops.size)
            val loop = loops[0]
            val out = HashMap<String, Float>()
            for (k in loop.radii.indices) {
                out[(loop.points[k * 2].toInt()).toString() + "," + loop.points[k * 2 + 1].toInt()] = loop.radii[k]
            }
            return out
        }

        private fun fromTopLeft(loop: FloatArray): FloatArray {
            var start = 0
            var k = 2
            while (k < loop.size) {
                if (loop[k] + loop[k + 1] < loop[start] + loop[start + 1]) start = k
                k += 2
            }
            val out = FloatArray(loop.size)
            for (k in loop.indices) out[k] = loop[(start + k) % loop.size]
            return out
        }

        private fun place(id: String, growth: HudAnchor, x: Float, y: Float, w: Float, h: Float): PlainHud {
            val hud = PlainHud(id)
            hud.hidden = false
            hud.renderedW = w
            hud.renderedH = h
            hud.growthAnchor = growth
            hud.setAbsolutePosition(x, y)
            return hud
        }

        private fun storeLeftX(hud: Hud, x: Float) {
            hud.section = Section.TopLeft
            HudManager.systemReposition = true
            try {
                hud.x = x
            } finally {
                HudManager.systemReposition = false
            }
        }

        private fun link(huds: List<Hud>): Int {
            val groups = HudBackgroundMerge.computeGroups(huds, 960f, 540f)
            for (group in groups) {
                for (l in group.links) {
                    l.child.applyMergeLink(l.parent, l.childPoint, l.parentPoint, l.axis)
                }
            }
            return groups.size
        }

        private fun screen() {
            ConfigManager.active()
            HudManager.guiScreenWidth = 960f
            HudManager.guiScreenHeight = 540f
        }
    }
}
