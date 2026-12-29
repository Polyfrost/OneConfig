package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import kotlin.Pair

class HudSnapEdgeTest {
    open class GrowHud(var extra: Float) : TextHud("snap-edge-hud", "Snap Edge Hud", Hud.Category.INFO, "", "") {
        public override fun getText(): String = "hi"
        override fun minimumSize(): Pair<Float, Float> {
            val base = super.minimumSize()
            return Pair<Float, Float>(base.first + extra, base.second)
        }
    }

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        HudManager.guiScreenWidth = SW
        HudManager.guiScreenHeight = 540f
    }

    @Test
    fun recordingAnEdgeDoesNotMoveTheHud() {
        val hud = hud(100f)
        hud.setAbsolutePosition(95f, 300f)
        hud.setSnapEdgesKeepingPosition(HudSnapEdge.End, HudSnapEdge.Center)
        assertEquals(95f, hud.x, 0.01f)
        assertEquals(300f, hud.y, 0.01f)
    }

    @Test
    fun centreSnapOutsideTheCentreThirdHoldsTheCentre() {
        val hud = hud(100f)
        hud.setAbsolutePosition(150f - hud.scaledWidth / 2f, 300f)
        hud.setSnapEdgesKeepingPosition(HudSnapEdge.Center, HudSnapEdge.None)
        grow(hud)
        assertEquals(150f, centre(hud), 0.01f)
    }

    @Test
    fun endSnapInTheCentreThirdHoldsTheRightEdge() {
        val hud = hud(100f)
        hud.setAbsolutePosition(520f - hud.scaledWidth, 300f)
        hud.setSnapEdgesKeepingPosition(HudSnapEdge.End, HudSnapEdge.None)
        grow(hud)
        assertEquals(520f, right(hud), 0.01f)
    }

    @Test
    fun snapOutranksAPickedAnchor() {
        val hud = hud(100f)
        hud.setGrowthAnchorKeepingPosition(HudAnchor.TopLeft)
        hud.setAbsolutePosition(SW / 2f - hud.scaledWidth / 2f, 200f)
        hud.setSnapEdgesKeepingPosition(HudSnapEdge.Center, HudSnapEdge.None)
        assertEquals(HudAnchor.Top, hud.effectiveGrowthAnchor)
        grow(hud)
        assertEquals(SW / 2f, centre(hud), 0.01f)
    }

    @Test
    fun pickingAnAnchorReplacesTheSnap() {
        val hud = hud(100f)
        hud.setAbsolutePosition(150f - hud.scaledWidth / 2f, 300f)
        hud.setSnapEdgesKeepingPosition(HudSnapEdge.Center, HudSnapEdge.Center)
        val x = hud.x
        hud.setGrowthAnchorKeepingPosition(HudAnchor.TopRight)
        assertEquals(HudSnapEdge.None, hud.snapEdgeX)
        assertEquals(HudSnapEdge.None, hud.snapEdgeY)
        assertEquals(x, hud.x, 0.01f)
        val right = right(hud)
        grow(hud)
        assertEquals(right, right(hud), 0.01f)
    }

    @Test
    fun movingOffTheLineForgetsOnlyThatAxis() {
        val hud = hud(100f)
        hud.setAbsolutePosition(150f, 300f)
        hud.setSnapEdgesKeepingPosition(HudSnapEdge.Center, HudSnapEdge.End)
        hud.setAbsolutePosition(400f, 300f)
        assertEquals(HudSnapEdge.None, hud.snapEdgeX)
        assertEquals(HudSnapEdge.End, hud.snapEdgeY)
        assertEquals(400f, hud.x, 0.01f)
        assertEquals(300f, hud.y, 0.01f)
        hud.y = 120f
        assertEquals(HudSnapEdge.None, hud.snapEdgeY)
        assertEquals(120f, hud.y, 0.01f)
    }

    class DefaultHud : GrowHud(100f) {
        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(700f, 300f)
    }

    @Test
    fun positionDefaultsIgnoreTheSnap() {
        val provider = DefaultHud()
        val plain = provider.make(null)
        plain.capturePositionDefaults()

        val snapped = provider.make(null)
        snapped.setAbsolutePosition(700f, 300f)
        snapped.setSnapEdgesKeepingPosition(HudSnapEdge.Start, HudSnapEdge.End)
        val x = snapped.x
        val y = snapped.y
        val relX = snapped.relativeX
        val relY = snapped.relativeY
        snapped.capturePositionDefaults()

        for (id in POSITION_IDS) {
            val expected = plain.tree.getProp(id)?.getMetadata<Any>("default")
            assertNotNull(expected, id)
            assertEquals(expected, snapped.tree.getProp(id)?.getMetadata<Any>("default"), id)
        }
        assertEquals(HudSnapEdge.Start, snapped.snapEdgeX)
        assertEquals(HudSnapEdge.End, snapped.snapEdgeY)
        assertEquals(relX, snapped.relativeX, 0.0001f)
        assertEquals(relY, snapped.relativeY, 0.0001f)
        assertEquals(x, snapped.x, 0.01f)
        assertEquals(y, snapped.y, 0.01f)

        snapped.setSnapEdgesKeepingPosition(HudSnapEdge.None, HudSnapEdge.None)
        snapped.section = snapped.tree.getProp("section")?.getMetadata<Any>("default") as Section
        snapped.relativeX = (snapped.tree.getProp("relativeX")?.getMetadata<Any>("default") as Number).toFloat()
        snapped.relativeY = (snapped.tree.getProp("relativeY")?.getMetadata<Any>("default") as Number).toFloat()
        assertEquals(700f, snapped.x, 0.01f)
        assertEquals(300f, snapped.y, 0.01f)
    }

    private companion object {

        private const val SW = 960f
        private const val GROWTH = 60f

        // the minimum size is cached per frame, so a new width only shows on the next one
        private fun nextFrame() {
            val frameId = HudManager::class.java.getDeclaredField("frameId")
            frameId.isAccessible = true
            frameId.setLong(HudManager, frameId.getLong(HudManager) + 1)
        }

        private fun hud(width: Float): GrowHud {
            val hud = GrowHud(width)
            nextFrame()
            return hud
        }

        private fun grow(hud: GrowHud) {
            hud.extra += GROWTH
            nextFrame()
        }

        private fun centre(hud: Hud): Float = hud.x + hud.scaledWidth / 2f

        private fun right(hud: Hud): Float = hud.x + hud.scaledWidth

        private val POSITION_IDS: Array<String> = arrayOf("section", "relativeX", "relativeY")
    }
}
