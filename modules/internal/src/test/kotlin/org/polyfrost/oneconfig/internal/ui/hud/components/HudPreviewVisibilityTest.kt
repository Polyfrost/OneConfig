@file:OptIn(InternalComposeUiApi::class, ExperimentalFoundationApi::class)

package org.polyfrost.oneconfig.internal.ui.hud.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.FrameRecomposer
import androidx.compose.ui.platform.PlatformContext
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.scene.CanvasLayersComposeScene
import androidx.compose.ui.scene.SingleComposeSceneRenderingScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.backend.PolyCanvas
import org.polyfrost.compose.backend.PolyCompose
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeCanvas
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.render.PolyRenderer
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudPreviewSource
import java.lang.reflect.Proxy

private val VIEWPORT = IntSize(100, 200)

class HudPreviewVisibilityTest {
    private class TrackedHud(index: Int, private val changes: Boolean = true, private val side: () -> Float = { 50f }) :
        Hud(id = "tracked-$index", title = "Tracked $index", category = Category.INFO) {
        var updates = 0
        var drawnUpdates = -1
        var composed = false

        override fun update(): Boolean {
            updates++
            if (changes) contentChanged()
            return false
        }

        @Composable
        override fun Content() {
            NodeBox(PolyModifier.size(side(), side())) {
                NodeCanvas(PolyModifier.size(side(), side()), live = true) { _, _, _, _ -> drawnUpdates = updates }
            }
        }
    }

    private class PlainFieldHud(id: String) : Hud(id = id, title = id, category = Category.INFO) {
        var text = "0"
        var measuredText = ""
        var failure: Throwable? = null
        private val supplier: () -> String = {
            failure?.let { throw it }
            text.also { measuredText = it }
        }

        override fun update(): Boolean = false

        @Composable
        override fun Content() {
            NodeBox(PolyModifier.size(50f, 50f)) { NodeMcText(text = supplier, outlineColor = null) }
        }
    }

    private val renderer = Proxy.newProxyInstance(PolyRenderer::class.java.classLoader, arrayOf(PolyRenderer::class.java)) { proxy, method, args ->
        if (method.name == "live") {
            @Suppress("UNCHECKED_CAST")
            (args.last() as (PolyRenderer) -> Unit)(proxy as PolyRenderer)
        }
        when (method.returnType) {
            Float::class.javaPrimitiveType -> 1f
            Int::class.javaPrimitiveType -> 0
            Boolean::class.javaPrimitiveType -> true
            else -> null
        }
    } as PolyRenderer

    @Suppress("UNCHECKED_CAST")
    private val previews = HudManager::class.java.getDeclaredField("previewed").apply { isAccessible = true }.get(HudManager) as Map<Hud, HudPreviewSource>

    private fun previewed(hud: Hud): Boolean = previews[hud]?.isShown() == true

    private var screenActive = true

    private fun scene(providers: List<Hud>, content: @Composable () -> Unit, block: (frame: () -> Unit) -> Unit) {
        ConfigManager.active()
        PolyCompose.install()
        val recomposer = FrameRecomposer(Dispatchers.Unconfined) {}
        val scope = SingleComposeSceneRenderingScope {}
        val platform = object : PlatformContext.Empty() {
            override val windowInfo = object : WindowInfo {
                override val isWindowFocused = true
                override val containerSize = VIEWPORT
            }
        }
        val scene = CanvasLayersComposeScene(recomposer, density = Density(1f), size = VIEWPORT, platformContext = platform)
        @Suppress("UNCHECKED_CAST")
        val registry = HudManager::class.java.getDeclaredField("hudProviders").apply { isAccessible = true }.get(HudManager) as MutableMap<Any, Hud>
        try {
            scene.setContent { CompositionLocalProvider(LocalPreviewScreenActive provides { screenActive }, content = content) }
            val advance = HudManager::class.java.getDeclaredMethod("updateAndAdvance").apply { isAccessible = true }
            HudManager.isConfigUiOpen = true
            // providers are keyed by class and every TrackedHud has the same one, so they go in under their ids
            for (hud in providers) registry[hud.id] = hud
            block {
                advance.invoke(HudManager)
                with(scope) { scene.render(recomposer, PolyCanvas(renderer), System.nanoTime()) }
            }
        } finally {
            HudManager.isConfigUiOpen = false
            registry.keys.removeAll(providers.map { it.id }.toSet())
            scene.close()
            recomposer.close()
            releaseHudPreviews()
        }
    }

    @Test
    fun onlyPreviewsOnScreenAreUpdated() {
        val huds = List(20) { TrackedHud(it) }
        lateinit var list: LazyListState
        scene(huds, {
            list = rememberLazyListState()
            LazyColumn(Modifier.size(100.dp, 200.dp), list, cacheWindow = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 1f)) {
                items(huds.size, key = { it }) { i ->
                    val hud = huds[i]
                    DisposableEffect(Unit) {
                        hud.composed = true
                        onDispose { hud.composed = false }
                    }
                    HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp))
                }
            }
        }) { frame ->
            repeat(3) { frame() }
            assertEquals(listOf(0, 1), huds.indices.filter { previewed(huds[it]) })

            list.dispatchRawDelta(200f)
            frame()
            assertEquals(listOf(2, 3), huds.indices.filter { previewed(huds[it]) })
            assertTrue(huds[0].composed, "a row kept by the cache window is composed but not on screen")

            val before = huds[0].updates
            repeat(3) { frame() }
            assertEquals(before, huds[0].updates)

            list.dispatchRawDelta(-200f)
            repeat(3) { frame() }
            assertEquals(listOf(0, 1), huds.indices.filter { previewed(huds[it]) })
            assertTrue(huds[0].updates > before, "updates resume once it is shown again")
            assertEquals(huds[0].updates, huds[0].drawnUpdates, "and the canvas draws them")
        }
        assertFalse(huds.any { it in previews }, "released previews are not kept")
    }

    @Test
    fun previewsOfAScreenThatIsNotShowingAreNotUpdated() {
        var side by mutableStateOf(50f)
        val hud = TrackedHud(0) { side }
        lateinit var state: HudPreviewState
        scene(listOf(hud), {
            state = rememberHudPreview(hud)
            HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            assertTrue(previewed(hud))

            // a kept screen gets no frames while another one shows
            screenActive = false
            assertFalse(previewed(hud))
            side = 80f
            Snapshot.sendApplyNotifications()
            repeat(2) { frame() }
            assertEquals(50f, state.runtime.root.width, "a kept screen is not laid out")

            screenActive = true
            assertTrue(previewed(hud))
            repeat(2) { frame() }
            assertEquals(80f, state.naturalWidth)
        }
    }

    @Test
    fun emptyPreviewsKeepUpdating() {
        val hud = TrackedHud(0, side = { 0f })
        var composed by mutableStateOf(true)
        scene(listOf(hud), { if (composed) rememberHudPreview(hud) }) { frame ->
            repeat(2) { frame() }
            assertTrue(previewed(hud), "nothing can show it until an update gives it a size")

            composed = false
            Snapshot.sendApplyNotifications()
            repeat(2) { frame() }
            assertFalse(previewed(hud))
        }
        assertFalse(previewed(hud))
    }

    @Test
    fun hudShownByTwoCanvasesUpdatesUntilBothAreGone() {
        val hud = TrackedHud(0)
        var single by mutableStateOf(true)
        var preset by mutableStateOf(true)
        scene(listOf(hud), {
            val state = rememberHudPreview(hud)
            if (single) HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
            if (preset) HudPresetPreviewCanvas(remember { listOf(HudPresetPart(state, 0f, 0f, 1f)) }, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            single = false
            Snapshot.sendApplyNotifications()
            repeat(3) { frame() }
            assertTrue(previewed(hud), "the preset still shows it")

            preset = false
            Snapshot.sendApplyNotifications()
            repeat(3) { frame() }
            assertFalse(previewed(hud))
        }
    }

    @Test
    fun emptyPreviewIsLaidOutOnceItHasContent() {
        var side by mutableStateOf(0f)
        val hud = TrackedHud(0) { side }
        lateinit var state: HudPreviewState
        scene(listOf(hud), {
            state = rememberHudPreview(hud)
            if (state.ready) HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            assertFalse(state.ready)

            side = 50f
            hud.staticWidth = true
            hud.staticW = 80f
            hud.staticH = 60f
            Snapshot.sendApplyNotifications()
            repeat(4) { frame() }
            assertEquals(80f, state.naturalWidth, "the fixed size wins over the content size")
            assertEquals(60f, state.naturalHeight)

            hud.staticW = 40f
            repeat(2) { frame() }
            assertEquals(40f, state.naturalWidth, "a fixed size can shrink")

            hud.staticWidth = false
            side = 30f
            Snapshot.sendApplyNotifications()
            repeat(4) { frame() }
            assertEquals(30f, state.naturalWidth, "the fixed size is dropped with fixed sizing")
            assertEquals(hud.updates, hud.drawnUpdates)
        }
    }

    @Test
    fun visiblePlainFieldTextIsLaidOutWhenItChanges() {
        val shown = PlainFieldHud("shown")
        val hidden = PlainFieldHud("hidden")
        scene(listOf(shown, hidden), {
            HudPreviewCanvas(rememberHudPreview(shown), 1f, false, Modifier.size(100.dp))
            rememberHudPreview(hidden)
        }) { frame ->
            repeat(3) { frame() }
            val revision = HudManager.previewRevision.intValue
            repeat(3) { frame() }
            assertEquals(revision, HudManager.previewRevision.intValue, "unchanged text does not redraw the previews")

            shown.text = "1"
            hidden.text = "1"
            frame()
            assertEquals("1", shown.measuredText)
            assertEquals("0", hidden.measuredText, "a preview that is not on screen is not polled")
            assertEquals(revision + 1, HudManager.previewRevision.intValue, "changed text redraws the previews")
        }
    }

    @Test
    fun previewOfAPlacedCloneFollowsItsText() {
        val hud = PlainFieldHud("placed")
        scene(emptyList(), { HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp)) }) { frame ->
            repeat(3) { frame() }
            hud.text = "1"
            frame()
            assertEquals("1", hud.measuredText, "a HUD that is not a registered provider is polled too")
        }
    }

    @Test
    fun fixedSizeIsDroppedWhenFixedSizingEndsWhileHidden() {
        val hud = TrackedHud(0, changes = false)
        hud.staticWidth = true
        hud.staticW = 120f
        hud.staticH = 60f
        lateinit var state: HudPreviewState
        scene(listOf(hud), {
            state = rememberHudPreview(hud)
            HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            assertEquals(120f, state.naturalWidth)

            screenActive = false
            hud.staticWidth = false
            HudManager.previewRevision.intValue++
            repeat(2) { frame() }
            screenActive = true
            repeat(2) { frame() }
            assertEquals(50f, state.naturalWidth)
        }
    }

    @Test
    fun previewIsLaidOutAgainAfterItsTextFailed() {
        val hud = PlainFieldHud("failing")
        scene(listOf(hud), { HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp)) }) { frame ->
            repeat(3) { frame() }
            val revision = HudManager.previewRevision.intValue
            hud.failure = IllegalStateException("test")
            repeat(2) { frame() }
            assertEquals(revision, HudManager.previewRevision.intValue)

            hud.failure = null
            frame()
            assertEquals(revision + 1, HudManager.previewRevision.intValue)
        }
    }

    @Test
    fun previewRelaysOutWhenShownAfterHiddenRecomposition() {
        var side by mutableStateOf(50f)
        val huds = List(20) { TrackedHud(it, changes = false) { side } }
        lateinit var list: LazyListState
        lateinit var first: HudPreviewState
        scene(huds, {
            list = rememberLazyListState()
            LazyColumn(Modifier.size(100.dp, 200.dp), list, cacheWindow = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 1f)) {
                items(huds.size, key = { it }) { i ->
                    val state = rememberHudPreview(huds[i])
                    if (i == 0) first = state
                    HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
                }
            }
        }) { frame ->
            repeat(3) { frame() }
            list.dispatchRawDelta(200f)
            repeat(3) { frame() }
            side = 80f
            Snapshot.sendApplyNotifications()
            repeat(3) { frame() }
            assertEquals(50f, first.naturalWidth, "a hidden preview is not laid out")
            assertEquals(50f, first.runtime.root.width)
            list.dispatchRawDelta(-200f)
            repeat(3) { frame() }
            assertEquals(80f, first.naturalWidth, "a preview that skipped layout while hidden is laid out again once shown")
        }
    }
}
