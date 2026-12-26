package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.snapshots.Snapshot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.ConfigManager

class HudPivotTest {
    open class PlainHud : TextHud("pivot-hud", "Pivot Hud", Hud.Category.INFO, "", "") {
        public override fun getText(): String = "hi"
    }

    class FixedXHud : PlainHud() {
        override var x: Float
            get() = 123f
            set(value) {
                super.x = value
            }
    }

    @Test
    fun overriddenXHoldsStill() {
        ConfigManager.active()
        val hud = FixedXHud()
        assertEquals(123f, hud.xForWidth(hud.scaledWidth + 50f))
        assertEquals(0f, hud.pivotFractionX)
    }

    class ForwardingXHud : PlainHud() {
        override var x: Float
            get() = super.x
            set(value) {
                super.x = value
            }
    }

    @Test
    fun forwardedXFollowsAnchor() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        val hud = ForwardingXHud()
        hud.growthAnchor = HudAnchor.TopRight
        hud.x = 500f
        val x = hud.x
        assertEquals(x - 100f, hud.xForWidth(hud.scaledWidth + 100f), 0.01f)
        assertEquals(1f, hud.pivotFractionX, 0.01f)
    }

    @Test
    fun predictionsObserveInstanceChanges() {
        ConfigManager.active()
        val hud = PlainHud()
        val reads = HashSet<Any>()
        Snapshot.observe({ reads.add(it) }, null) {
            hud.xForWidth(10f)
            hud.yForHeight(10f)
            null
        }
        assertTrue(reads.contains(HudManager.instancesRevision))
        assertTrue(reads.contains(HudManager.screenRevision))
    }
}
