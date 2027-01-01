package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Options
import org.polyfrost.oneconfig.api.platform.v1.Platform
import java.lang.reflect.Proxy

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

    @Test
    fun fixedSizeLinkedChildKeepsPixelsAcrossGuiScales() {
        val field = Platform::class.java.getDeclaredField("compatibilityPlatform")
        field.isAccessible = true
        val saved = field.get(null)
        field.set(null, fakeCompat())
        guiScale = 3f
        try {
            screen()
            val top = fixed("fixed-top", 0f, 100f, 60f, 20f)
            val bottom = fixed("fixed-bottom", 15f, 120f, 30f, 20f)
            assertEquals(1, link(listOf(top, bottom)))
            for (gui in floatArrayOf(4f, 2f, 1f, 3f)) {
                rescale(gui, top, bottom)
                assertEquals(45f, bottom.x * gui, 0.01f, "child x in pixels at gui $gui")
                assertEquals(360f, bottom.y * gui, 0.01f, "child y in pixels at gui $gui")
                bottom.keepMergedPosition()
            }
            rescale(4f, top, bottom)
            bottom.keepMergedPosition()
            bottom.dropMergeLinks()
            assertEquals(45f, bottom.x * 4f, 0.01f, "unlinked child keeps its pixels")
        } finally {
            field.set(null, saved)
            guiScale = 3f
        }
    }

    @Test
    fun fixedSizePairsStayMergedAcrossGuiScales() {
        val field = Platform::class.java.getDeclaredField("compatibilityPlatform")
        field.isAccessible = true
        val saved = field.get(null)
        field.set(null, fakeCompat())
        guiScale = 4f
        try {
            screen()
            val top = fixed("pixel-top", 10f, 9f, 60f, 17f)
            val bottom = fixed("pixel-bottom", 10f, 26f, 60f, 20f)
            val left = fixed("cross-left", 0f, 100f, 80f, 20f)
            val center = fixed("cross-center", 0f, 100f, 80f, 20f)
            for (hud in listOf(top, bottom, left, center)) hud.fixedGuiScale = 4f
            left.section = Section.TopLeft
            left.relativeX = 400f
            center.section = Section.TopCenter
            center.relativeX = 0f
            HudManager.layoutRefGuiScale = 4f
            for (gui in floatArrayOf(1f, 3f)) {
                rescale(gui, top, bottom, left, center)
                assertEquals(1, HudBackgroundMerge.computeGroups(listOf(left, center), 960f, 540f).size, "other section at gui $gui")
                assertEquals(1, HudBackgroundMerge.computeGroups(listOf(top, bottom), 960f, 540f).size, "stacked at gui $gui")
            }
            rescale(1f, top, bottom)
            top.relativeY = 9f / 4f
            bottom.relativeY = 26f / 4f
            assertEquals(9f, top.y, 0.01f)
            assertEquals(26f, bottom.y, 0.01f)
        } finally {
            HudManager.layoutRefGuiScale = 0f
            field.set(null, saved)
            guiScale = 3f
        }
    }

    private companion object {
        private var guiScale = 3f

        private fun fakeCompat(): Any {
            val options = object : Options {
                override val guiScale: Float get() = Companion.guiScale
            }
            return Proxy.newProxyInstance(CompatibilityPlatform::class.java.classLoader, arrayOf(CompatibilityPlatform::class.java)) { _, method, _ ->
                if (method.name == "options") options else throw UnsupportedOperationException(method.name)
            }
        }

        private fun fixed(id: String, x: Float, y: Float, w: Float, h: Float): PlainHud {
            val hud = place(id, HudAnchor.TopLeft, x, y, w, h)
            hud.useGuiScale = false
            hud.fixedGuiScale = 3f
            return hud
        }

        private fun rescale(gui: Float, vararg huds: PlainHud) {
            val old = guiScale
            guiScale = gui
            for (hud in huds) {
                hud.renderedW = hud.renderedW * old / gui
                hud.renderedH = hud.renderedH * old / gui
            }
        }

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
