package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.CapturingRenderer
import org.polyfrost.compose.render.PolyRenderer
import org.polyfrost.compose.render.RenderContext
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import java.lang.reflect.Proxy
import java.util.Arrays

class HudFrameCacheTest {
    class CacheHud : TextHud("cache-hud", "Cache Hud", Hud.Category.INFO, "", "") {
        public override fun getText(): String = "hi"
    }

    class ExternalHud : TextHud("external-hud", "External Hud", Hud.Category.INFO, "", "") {
        var externalX: Float = 10f
        var externalY: Float = 10f
        public override fun getText(): String = "ext"
        override var x: Float
            get() = externalX
            set(value) {
                super.x = value
            }
        override var y: Float
            get() = externalY
            set(value) {
                super.y = value
            }
    }

    open class StaticSizeHud : TextHud("static-size-hud", "Static Size Hud", Hud.Category.INFO, "", "") {
        var side: Float = 40f
        public override fun getText(): String = "size"
        override var staticW: Float
            get() = side
            set(value) {
                super.staticW = value
            }
        override var staticH: Float
            get() = side
            set(value) {
                super.staticH = value
            }
    }

    class LayoutFailsWhileCollapsedHud : StaticSizeHud() {
        override var staticW: Float
            get() = if (isCollapsed) error("content not available") else side
            set(value) {
                super.staticW = value
            }
    }

    class EmptyHud : Hud("empty-hud", "Empty Hud", Category.INFO) {
        @Composable
        override fun Content() {}
        override fun update(): Boolean = true
        override fun shouldShow(): Boolean = true
    }

    private var savedWidth: Float = 0f
    private var savedHeight: Float = 0f
    private var savedGuiOpen: Boolean = false
    private var savedConfigUiOpen: Boolean = false

    @BeforeEach
    fun saveGlobals() {
        savedWidth = HudManager.guiScreenWidth
        savedHeight = HudManager.guiScreenHeight
        savedGuiOpen = HudManager.isGuiScreenOpen
        savedConfigUiOpen = HudManager.isConfigUiOpen
    }

    @AfterEach
    fun restoreGlobals() {
        HudManager.guiScreenWidth = savedWidth
        HudManager.guiScreenHeight = savedHeight
        HudManager.isGuiScreenOpen = savedGuiOpen
        HudManager.isConfigUiOpen = savedConfigUiOpen
    }

    @Test
    fun frameCachesFollowStateWrites() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val hud = CacheHud()

        val stamp = hud.geometryStamp
        hud.hidden = true
        val hidden = hud.geometryStamp
        assertNotEquals(stamp, hidden, "a changing write invalidates the cache")
        hud.hidden = true
        assertEquals(hidden, hud.geometryStamp, "a write of the same value leaves the cache alone")

        hud.section = Section.TopRight
        hud.relativeX = 50f
        assertEquals(hud.x, hud.frameX, "position writes refresh the cached x")

        HudManager.guiScreenWidth = 1920f
        assertEquals(hud.x, hud.frameX, "a screen resize refreshes the cached x")
    }

    @Test
    fun geometryStampOnlyFollowsOwnChanges() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val hud = CacheHud()
        val other = CacheHud()

        val stamp = hud.geometryStamp
        other.relativeX = other.relativeX + 30f
        other.renderedW = other.renderedW + 30f
        assertEquals(stamp, hud.geometryStamp, "another HUD changing must not invalidate this one")

        hud.bgColor = 0xFF00FF00.toInt()
        val styled = hud.geometryStamp
        assertNotEquals(stamp, styled, "a background change must invalidate the merge check")
        hud.relativeX = hud.relativeX + 30f
        assertNotEquals(styled, hud.geometryStamp, "a move must invalidate it")
    }

    @Test
    fun chromaChangesRebuildMergedBackgrounds() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val hud = CacheHud()
        val huds = listOf(hud)

        val stamp = hud.geometryStamp
        val key = HudBackgroundMerge.layoutKey(huds)
        hud.bgChroma = true
        val chroma = hud.geometryStamp
        val chromaKey = HudBackgroundMerge.layoutKey(huds)
        assertNotEquals(stamp, chroma, "toggling chroma must invalidate the merge check")
        assertNotEquals(key, chromaKey, "toggling chroma must re-trace the fused background")

        hud.bgChromaSpeed = 2f
        assertNotEquals(chroma, hud.geometryStamp, "a chroma speed change must invalidate the merge check")
        assertNotEquals(chromaKey, HudBackgroundMerge.layoutKey(huds), "a chroma speed change must re-trace the fused background")
    }

    @Test
    fun cacheStaysOnWithScreenOpenUntilEditing() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = true
        HudManager.isConfigUiOpen = false
        val hud = CacheHud()

        val stamp = hud.geometryStamp
        assertNotEquals(-1, stamp, "a plain screen like chat keeps the cache on")
        assertEquals(stamp, hud.geometryStamp, "nothing changed so the cached geometry is reused")
        hud.relativeX = hud.relativeX + 30f
        assertNotEquals(stamp, hud.geometryStamp, "a move still invalidates it")
        assertEquals(hud.x, hud.frameX)

        HudManager.isConfigUiOpen = true
        assertEquals(-1, hud.geometryStamp, "editing turns the cache off")
    }

    @Test
    fun hudWhichIsNoLongerDrawnDropsItsLastDraw() {
        ConfigManager.active()
        val viewport = HudManager.viewport
        HudManager.viewport = HudViewport(0f, 0f, 960f, 540f, 1f)
        HudManager.isGuiScreenOpen = false
        val hud = EmptyHud()
        HudManager.activeInstances.add(hud)
        try {
            val ctx = RenderContext(capturingRenderer())
            HudManager.render(ctx, 960f, 540f)
            assertNotNull(hud.lastDraw, "setup: a drawn HUD keeps what it drew for the next frame")

            hud.hidden = true
            HudManager.render(ctx, 960f, 540f)
            assertNull(hud.lastDraw, "what a hidden HUD drew can hold large images")

            hud.hidden = false
            hud.zOrder = -1
            HudManager.render(ctx, 960f, 540f, layer = HudManager.LAYER_UNDER_CHAT)
            assertNotNull(hud.lastDraw)

            // without HUDs behind chat, that layer isn't rendered anymore
            hud.hidden = true
            HudManager.render(ctx, 960f, 540f)
            assertNull(hud.lastDraw, "the layer a HUD was drawn in is not always the one rendered without it")
        } finally {
            HudManager.activeInstances.remove(hud)
            hud.runtimeOrNull?.dispose()
            HudManager.viewport = viewport
        }
    }

    // draws nothing, and accepts whatever it captured before
    private fun capturingRenderer(): PolyRenderer = Proxy.newProxyInstance(
        javaClass.classLoader,
        arrayOf(PolyRenderer::class.java, CapturingRenderer::class.java),
    ) { _, method, _ ->
        when (method.returnType) {
            Boolean::class.javaPrimitiveType -> true
            Any::class.java -> "captured"
            else -> null
        }
    } as PolyRenderer

    @Test
    fun overriddenGeometryIsReadLive() {
        ConfigManager.active()
        HudManager.isGuiScreenOpen = false
        val hud = ExternalHud()
        assertEquals(10f, hud.frameX)
        hud.externalX = 42f
        assertEquals(42f, hud.frameX, "a class overriding x never serves a stale cached value")
    }

    @Test
    fun overriddenStaticSizeKeepsTheCacheAndIsPolled() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val hud = StaticSizeHud()
        hud.section = Section.TopRight

        val stamp = hud.geometryStamp
        assertNotEquals(-1, stamp, "a custom static size leaves the rest of the geometry cacheable")
        assertEquals(hud.x, hud.frameX)

        hud.side = 80f
        nextFrame()
        assertNotEquals(stamp, hud.geometryStamp, "a new static size invalidates the cache without any state write")
        assertEquals(hud.x, hud.frameX, "the cached x follows the new width")
    }

    @Test
    fun frameFlagsFollowOwnWrites() {
        ConfigManager.active()
        HudManager.isGuiScreenOpen = false
        val hud = StaticSizeHud()

        assertFalse(hud.frameHidden)
        assertFalse(hud.frameAlwaysRedraw)
        hud.hidden = true
        assertTrue(hud.frameHidden)
        hud.textChroma = true
        assertTrue(hud.frameAlwaysRedraw)
        hud.textChroma = false
        assertFalse(hud.frameAlwaysRedraw)
        hud.bgChroma = true
        assertTrue(hud.frameAlwaysRedraw)
        hud.bgChroma = false
        hud.shadowChroma = true
        assertTrue(hud.frameAlwaysRedraw)
        hud.customScale = 2f
        assertEquals(2f, hud.frameEffectiveScale)
    }

    @Test
    fun snapshotWritesRefreshOnApply() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val hud = CacheHud()
        hud.frameX

        val snapshot = Snapshot.takeMutableSnapshot(null, null)
        try {
            snapshot.enter { hud.relativeX = 120f }
            assertEquals(0f, hud.frameX)
            snapshot.apply().check()
        } finally {
            snapshot.dispose()
        }
        assertEquals(120f, hud.x)
        assertEquals(hud.x, hud.frameX, "applying the snapshot refreshes the cached x")
    }

    @Test
    fun cachedPositionFollowsEachAxisMergeParent() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val left = CacheHud()
        val above = CacheHud()
        val child = CacheHud()
        left.setAbsolutePosition(100f, 300f)
        above.setAbsolutePosition(300f, 100f)
        child.setAbsolutePosition(300f, 300f)

        child.applyMergeLink(left, HudAnchor.Left, HudAnchor.Right, MergeAxis.X)
        child.applyMergeLink(above, HudAnchor.Top, HudAnchor.Bottom, MergeAxis.Y)

        val before = child.frameY
        assertEquals(child.y, before, 0.001f)
        above.setAbsolutePosition(300f, 150f)
        assertNotEquals(before, child.y, 0.001f, "the Y merge parent moved so the child must move")
        assertEquals(child.y, child.frameY, 0.001f, "the Y merge parent's move must refresh the cached y")
    }

    @Test
    fun cachedPositionFollowsEveryExternalMergeParent() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val left = ExternalHud()
        val above = ExternalHud()
        val child = CacheHud()
        left.externalX = 100f
        left.externalY = 300f
        above.externalX = 300f
        above.externalY = 100f
        child.setAbsolutePosition(300f, 300f)

        child.applyMergeLink(left, HudAnchor.Left, HudAnchor.Right, MergeAxis.X)
        child.applyMergeLink(above, HudAnchor.Top, HudAnchor.Bottom, MergeAxis.Y)

        val before = child.frameY
        assertEquals(child.y, before, 0.001f)

        above.externalY = 150f
        val frameId = HudManager::class.java.getDeclaredField("frameId")
        frameId.isAccessible = true
        frameId.setLong(HudManager, frameId.getLong(HudManager) + 1)
        assertNotEquals(before, child.y, 0.001f, "the Y merge parent moved so the child must move")
        assertEquals(child.y, child.frameY, 0.001f, "a move of any external parent must refresh the cached y")
    }

    @Test
    fun releasedMergeLinkIgnoresCollapsedParent() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val above = CacheHud()
        val child = CacheHud()
        above.renderedW = 60f
        above.renderedH = 30f
        child.renderedW = 60f
        child.renderedH = 20f
        above.setAbsolutePosition(10f, 10f)
        child.setAbsolutePosition(10f, 40f)

        child.applyMergeLink(above, HudAnchor.TopLeft, HudAnchor.BottomLeft, MergeAxis.Y)
        child.keepMergedPosition()
        val merged = child.y
        above.renderedH = 5f
        child.releaseMergeLinks(false, true)
        assertEquals(merged, child.y, 0.001f, "losing the merge parent must not move the HUD")
    }

    @Test
    fun hiddenMergedHudKeepsItsStoredPlaceOnAnotherScreenSize() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val left = StaticSizeHud()
        val right = StaticSizeHud()
        val shown = StaticSizeHud()
        for (hud in arrayOf(left, right, shown)) {
            hud.side = 40f
            hud.staticWidth = true
            hud.renderedW = hud.staticW
            hud.renderedH = hud.staticH
        }
        left.setAbsolutePosition(270f, 10f)
        right.setAbsolutePosition(310f, 10f)
        shown.setAbsolutePosition(10f, 300f)
        assertTrue(left.section != right.section, "setup: the two must sit in different sections")
        val huds = Arrays.asList(left, right, shown)
        HudManager.activeInstances.addAll(huds)
        try {
            val groups = HudManager::class.java.getDeclaredMethod("updateBackgroundGroups", List::class.java, Float::class.java, Float::class.java, Float::class.java)
            groups.isAccessible = true
            groups.invoke(HudManager, huds, 960f, 540f, 1f)
            val linked = if (right.mergeLinkX != null) right else left
            assertTrue(linked.mergeLinkX != null, "setup: the two must be merged")
            val stored = linked.relativeX

            HudManager.guiScreenWidth = 480f
            HudManager.guiScreenHeight = 270f
            groups.invoke(HudManager, listOf(shown), 480f, 270f, 1f)
            assertTrue(linked.mergeLinkX != null, "a hidden HUD must stay merged")
            assertEquals(stored, linked.relativeX, 0.001f)

            val parent = if (linked === right) left else right
            HudManager.guiScreenWidth = 960f
            HudManager.guiScreenHeight = 540f
            linked.applyMergeLink(shown, HudAnchor.TopLeft, HudAnchor.BottomLeft, MergeAxis.Y)
            shown.setAbsolutePosition(10f, 350f)
            linked.keepMergedPosition { it !== parent }
            assertEquals(stored, linked.relativeX, 0.001f)
            val y = linked.y
            linked.releaseMergeLinks(clearX = false, clearY = true)
            assertEquals(y, linked.y, 0.6f, "an axis with a shown parent keeps its place")
        } finally {
            HudManager.guiScreenWidth = 960f
            HudManager.guiScreenHeight = 540f
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test

    fun releasedHudDoesNotDragHudItTouchedWhileStale() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val above = StaticSizeHud()
        val child = StaticSizeHud()
        val other = StaticSizeHud()
        above.side = 40f
        child.side = 60f
        other.side = 20f
        for (hud in arrayOf<Hud>(above, child, other)) {
            hud.staticWidth = true
            hud.renderedW = hud.staticW
            hud.renderedH = hud.staticH
        }
        above.setAbsolutePosition(10f, 10f)
        child.setAbsolutePosition(10f, 50f)
        other.setAbsolutePosition(70f, 20f)
        val huds = Arrays.asList(above, child, other)
        HudManager.activeInstances.addAll(huds)
        try {
            val groups = HudManager::class.java.getDeclaredMethod("updateBackgroundGroups", List::class.java, Float::class.java, Float::class.java, Float::class.java)
            groups.isAccessible = true
            groups.invoke(HudManager, huds, 960f, 540f, 1f)
            assertTrue(child.mergeLinkY != null && child.mergeLinkY?.parent === above, "child must hang under the HUD above it")

            above.side = 0f
            above.renderedH = 0f
            assertTrue(child.layoutY(540f) < 30f, "setup: the collapsed parent must pull the child beside the other HUD")
            groups.invoke(HudManager, huds, 960f, 540f, 1f)
            assertEquals(50f, child.y, 0.001f, "losing the merge parent must not move the HUD")
            assertEquals(20f, other.y, 0.001f, "a HUD the stale child brushed past must stay put")
            assertTrue(other.mergeLinkY == null && other.mergeLinkX == null, "the brushed HUD must not stay merged")
        } finally {
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test

    fun mergedChildFollowsCollapsedParentAndKeepsItsStoredPlace() {
        ConfigManager.active()
        HudManager.guiScreenWidth = 960f
        HudManager.guiScreenHeight = 540f
        HudManager.isGuiScreenOpen = false
        val above = StaticSizeHud()
        val child = StaticSizeHud()
        above.side = 40f
        child.side = 60f
        for (hud in arrayOf<Hud>(above, child)) {
            hud.staticWidth = true
            hud.renderedW = hud.staticW
            hud.renderedH = hud.staticH
        }
        above.setAbsolutePosition(10f, 10f)
        child.setAbsolutePosition(10f, 50f)
        val huds = Arrays.asList(above, child)
        HudManager.activeInstances.addAll(huds)
        try {
            val groups = HudManager::class.java.getDeclaredMethod("updateBackgroundGroups", List::class.java, Float::class.java, Float::class.java, Float::class.java)
            groups.isAccessible = true
            groups.invoke(HudManager, huds, 960f, 540f, 1f)
            assertTrue(child.mergeLinkY != null && child.mergeLinkY?.parent === above, "child must hang under the HUD above it")

            above.setCollapsed(true)
            groups.invoke(HudManager, huds, 960f, 540f, 1f)
            assertTrue(child.mergeLinkY != null && child.mergeLinkY?.parent === above, "a collapsed parent must keep its merged child")
            assertEquals(10f, child.y, 0.001f, "the child must close the gap")

            above.setCollapsed(false)
            groups.invoke(HudManager, huds, 960f, 540f, 1f)
            assertEquals(50f, child.y, 0.001f, "the child must return below its parent")
            child.dropMergeLinks()
            assertEquals(50f, child.y, 0.001f, "the closed-up place must never be stored")
        } finally {
            above.setCollapsed(false)
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test
    fun collapsedMiddleHudKeepsFollowingTheHudAboveIt() {
        ConfigManager.active()
        val huds = stack(40f, 40f, 40f)
        val top = huds[0] as StaticSizeHud
        val middle = huds[1]
        val bottom = huds[2]
        try {
            mergeGroups(top, middle, bottom)
            middle.setCollapsed(true)
            mergeGroups(top, bottom)
            assertSame(top, middle.mergeLinkY?.parent, "a collapsed HUD keeps its own link")
            assertSame(middle, bottom.mergeLinkY?.parent)
            assertEquals(50f, bottom.y, 0.001f, "the HUD below closes up to the top HUD")

            top.side = 60f
            top.renderedH = 60f
            assertEquals(70f, bottom.y, 0.001f, "the HUD below follows the top HUD growing")
        } finally {
            middle.setCollapsed(false)
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test
    fun childOfAHudCollapsedFromTheStartClosesUp() {
        ConfigManager.active()
        val huds = stack(40f, 40f)
        val top = huds[0]
        val below = huds[1]
        try {
            top.setCollapsed(true)
            mergeGroups(below)
            assertEquals(10f, below.y, 0.001f, "the gap closes before the top HUD was ever shown")

            top.setCollapsed(false)
            mergeGroups(top, below)
            assertEquals(50f, below.y, 0.001f)
        } finally {
            top.setCollapsed(false)
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test
    fun childOfAHudNeverMeasuredClosesUp() {
        ConfigManager.active()
        val huds = stack(40f, 40f)
        val top = huds[0]
        val below = huds[1]
        try {
            top.renderedW = 0f
            top.renderedH = 0f
            top.setCollapsed(true)
            mergeGroups(below)
            assertEquals(10f, below.y, 0.001f, "the gap closes before the top HUD was ever measured")
        } finally {
            top.setCollapsed(false)
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test
    fun collapsingAnUndrawnHudRebuildsTheMerge() {
        ConfigManager.active()
        val huds = stack(40f, 40f)
        val top = huds[0]
        val below = huds[1]
        try {
            mergeGroups(below)
            top.setCollapsed(true)
            mergeGroups(below)
            assertEquals(10f, below.y, 0.001f, "collapsing a HUD that was already undrawn must close the gap")
        } finally {
            top.setCollapsed(false)
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test
    fun restylingACollapsedParentOutsideTheEditorReleasesItsChild() {
        ConfigManager.active()
        val huds = stack(40f, 40f)
        val top = huds[0]
        val below = huds[1]
        try {
            mergeGroups(top, below)
            top.setCollapsed(true)
            mergeGroups(below)
            assertSame(top, below.mergeLinkY?.parent)

            top.bgColor = top.bgColor xor 0x00FFFFFF
            mergeGroups(below)
            assertEquals(null, below.mergeLinkY, "a child must let go of a collapsed parent it no longer matches")
        } finally {
            top.setCollapsed(false)
            HudManager.activeInstances.removeAll(huds)
        }
    }

    @Test
    fun aCollapsedHudWhoseLayoutFailsDoesNotStopTheMerge() {
        ConfigManager.active()
        val huds = stack(40f, 40f)
        val broken = LayoutFailsWhileCollapsedHud()
        broken.staticWidth = true
        broken.setAbsolutePosition(200f, 10f)
        HudManager.activeInstances.add(broken)
        val top = huds[0]
        val below = huds[1]
        try {
            broken.setCollapsed(true)
            top.setCollapsed(true)
            mergeGroups(below)
            assertEquals(10f, below.y, 0.001f, "other HUDs must still close up")
        } finally {
            broken.setCollapsed(false)
            top.setCollapsed(false)
            HudManager.activeInstances.remove(broken)
            HudManager.activeInstances.removeAll(huds)
        }
    }

    private companion object {

        private fun nextFrame() {
            val frameId = HudManager::class.java.getDeclaredField("frameId")
            frameId.isAccessible = true
            frameId.setLong(HudManager, frameId.getLong(HudManager) + 1)
        }

        private fun stack(vararg sides: Float): List<Hud> {
            HudManager.guiScreenWidth = 960f
            HudManager.guiScreenHeight = 540f
            HudManager.isGuiScreenOpen = false
            val huds = ArrayList<Hud>()
            var y = 10f
            for (side in sides) {
                val hud = StaticSizeHud()
                hud.side = side
                hud.staticWidth = true
                hud.renderedW = side
                hud.renderedH = side
                hud.setAbsolutePosition(10f, y)
                y += side
                huds.add(hud)
            }
            HudManager.activeInstances.addAll(huds)
            return huds
        }

        private fun mergeGroups(vararg drawn: Hud) {
            val groups = HudManager::class.java.getDeclaredMethod("updateBackgroundGroups", List::class.java, Float::class.java, Float::class.java, Float::class.java)
            groups.isAccessible = true
            groups.invoke(HudManager, drawn.asList(), 960f, 540f, 1f)
        }
    }
}
