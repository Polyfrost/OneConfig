@file:OptIn(InternalComposeUiApi::class, ExperimentalFoundationApi::class)

package org.polyfrost.oneconfig.internal.ui.hud.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutBoundsHolder
import androidx.compose.ui.layout.layoutBounds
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
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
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
        var measures = 0
        var failure: Throwable? = null
        private val supplier: () -> String = {
            measures++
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
            @Suppress("UNCHECKED_CAST") // the last argument of live is its draw callback
            (args.last() as (PolyRenderer) -> Unit)(proxy as PolyRenderer)
        }
        when (method.returnType) {
            Float::class.javaPrimitiveType -> 1f
            Int::class.javaPrimitiveType -> 0
            Boolean::class.javaPrimitiveType -> true
            else -> null
        }
    } as PolyRenderer

    private val menuPreviews = HudManager::class.java.getDeclaredField("menuPreviews").apply { isAccessible = true }

    private val editorPreviews = HudManager::class.java.getDeclaredField("editorPreviews").apply { isAccessible = true }

    private fun previewed(hud: Hud, inEditor: Boolean = false): Boolean =
        hud in (if (inEditor) editorPreviews else menuPreviews).get(HudManager) as Map<*, *>

    private fun tick(times: Int) = repeat(times) { EventManager.INSTANCE.post(TickEvent.End.INSTANCE) }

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
        @Suppress("UNCHECKED_CAST") // hudProviders holds Hud values under Any keys
        val registry = HudManager::class.java.getDeclaredField("hudProviders").apply { isAccessible = true }.get(HudManager) as MutableMap<Any, Hud>
        try {
            scene.setContent(content = content)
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
            HudManager.closeEditor()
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
        assertFalse(huds.any(::previewed), "released previews are not kept")
    }

    @Test
    fun emptyPreviewsUpdateEveryTenTicks() {
        val hud = TrackedHud(0, side = { 0f })
        var composed by mutableStateOf(true)
        scene(listOf(hud), { if (composed) rememberHudPreview(hud) }) { frame ->
            repeat(2) { frame() }
            val before = hud.updates
            repeat(20) { frame() }
            assertEquals(before, hud.updates, "no tick passed")

            tick(20)
            assertEquals(before + 2, hud.updates)

            HudManager.openEditor()
            tick(20)
            assertEquals(before + 2, hud.updates, "the menu is behind the editor")
            HudManager.closeEditor()

            composed = false
            Snapshot.sendApplyNotifications()
            repeat(2) { frame() }
            tick(20)
            assertEquals(before + 2, hud.updates)
        }
    }

    @Test
    fun previewsClippedByTheirListAreNotUpdated() {
        val huds = List(4) { TrackedHud(it) }
        val scroll = ScrollState(0)
        scene(huds, {
            val viewport = remember { LayoutBoundsHolder() }
            CompositionLocalProvider(LocalPreviewViewport provides viewport) {
                Column(Modifier.size(100.dp, 50.dp).layoutBounds(viewport).verticalScroll(scroll)) {
                    for (hud in huds) HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp, 50.dp))
                }
            }
        }) { frame ->
            repeat(3) { frame() }
            assertEquals(listOf(0), huds.indices.filter { previewed(huds[it]) }, "all four are inside the window")

            scroll.dispatchRawDelta(75f)
            repeat(3) { frame() }
            assertEquals(listOf(1, 2), huds.indices.filter { previewed(huds[it]) })
        }
    }

    @Test
    fun previewsPauseWhileTheOtherScreenIsOpen() {
        val shared = TrackedHud(0)
        val menuOnly = TrackedHud(1)
        var inMenu by mutableStateOf(true)
        var inEditor by mutableStateOf(true)
        scene(listOf(shared, menuOnly), {
            val state = rememberHudPreview(shared)
            if (inMenu) HudPreviewCanvas(state, 1f, false, Modifier.size(50.dp))
            if (inEditor) HudPreviewCanvas(state, 1f, false, Modifier.size(50.dp), inEditor = true)
            HudPreviewCanvas(rememberHudPreview(menuOnly), 1f, false, Modifier.size(50.dp))
        }) { frame ->
            repeat(3) { frame() }
            fun updatesIn(editor: Boolean): List<Int> {
                if (editor) HudManager.openEditor() else HudManager.closeEditor()
                val before = listOf(shared.updates, menuOnly.updates)
                repeat(3) { frame() }
                return listOf(shared.updates - before[0], menuOnly.updates - before[1])
            }
            repeat(2) {
                assertEquals(listOf(3, 0), updatesIn(editor = true))
                assertEquals(listOf(3, 3), updatesIn(editor = false), "resumes, and a HUD in both screens updates once a frame")
            }

            inMenu = false
            Snapshot.sendApplyNotifications()
            repeat(3) { frame() }
            assertFalse(previewed(shared))
            assertTrue(previewed(shared, inEditor = true), "hiding it in the menu keeps it in the editor")
            assertEquals(listOf(0, 3), updatesIn(editor = false))
            assertEquals(listOf(3, 0), updatesIn(editor = true))

            inEditor = false
            Snapshot.sendApplyNotifications()
            repeat(3) { frame() }
            assertFalse(previewed(shared, inEditor = true))
        }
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
    fun presetUpdatesOnlyMembersWithContent() {
        var side by mutableFloatStateOf(0f)
        val full = TrackedHud(0)
        val empty = TrackedHud(1) { side }
        var shown by mutableStateOf(true)
        scene(listOf(full, empty), {
            val parts = listOf(full, empty).map { HudPresetPart(rememberHudPreview(it), 0f, 0f, 1f) }
            if (shown) HudPresetPreviewCanvas(parts, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            assertTrue(previewed(full))
            assertFalse(previewed(empty))

            side = 50f
            tick(10)
            repeat(4) { frame() }
            assertTrue(previewed(full) && previewed(empty), "it is updated once it has content")
            assertEquals(empty.updates, empty.drawnUpdates)

            shown = false
            Snapshot.sendApplyNotifications()
            repeat(3) { frame() }
            assertFalse(previewed(full) || previewed(empty))
        }
    }

    @Test
    fun previewFitsItsContentAgainAfterAFixedSize() {
        val hud = TrackedHud(0)
        lateinit var state: HudPreviewState
        scene(listOf(hud), {
            state = rememberHudPreview(hud)
            HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            hud.staticW = 200f
            hud.staticH = 80f
            hud.staticWidth = true
            repeat(3) { frame() }
            assertEquals(200f to 80f, state.naturalWidth to state.naturalHeight)

            hud.staticWidth = false
            repeat(3) { frame() }
            assertEquals(50f to 50f, state.naturalWidth to state.naturalHeight)
        }
    }

    @Test
    fun newPreviewIsUpdatedOnce() {
        val hud = TrackedHud(0)
        scene(emptyList(), { HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp)) }) { frame ->
            repeat(3) { frame() }
            assertEquals(1, hud.updates)
        }
    }

    @Test
    fun emptyPreviewsAreShownOnceTheyHaveContent() {
        var side by mutableFloatStateOf(0f)
        val huds = List(3) { TrackedHud(it) { side } }
        lateinit var states: List<HudPreviewState>
        scene(huds, {
            states = huds.map { rememberHudPreview(it) }
            for (state in states) if (state.ready) HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            assertFalse(states.any { it.ready })

            side = 50f
            tick(10)
            repeat(4) { frame() }
            assertEquals(listOf(50f, 50f, 50f), states.map { it.naturalWidth })
            assertTrue(huds.all(::previewed))
            assertEquals(huds.map { it.updates }, huds.map { it.drawnUpdates })
        }
    }

    @Test
    fun visiblePlainFieldTextIsLaidOutWhenItChanges() {
        val changing = PlainFieldHud("changing")
        val still = PlainFieldHud("still")
        val hidden = PlainFieldHud("hidden")
        lateinit var states: List<HudPreviewState>
        scene(listOf(changing, still, hidden), {
            states = listOf(changing, still, hidden).map { rememberHudPreview(it) }
            HudPreviewCanvas(states[0], 1f, false, Modifier.size(100.dp))
            HudPreviewCanvas(states[1], 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            val before = states.map { it.revision }
            repeat(3) { frame() }
            assertEquals(before, states.map { it.revision }, "unchanged text does not redraw the previews")

            changing.text = "1"
            hidden.text = "1"
            EventManager.INSTANCE.post(TickEvent.End.INSTANCE)
            frame()
            assertEquals("1", changing.measuredText)
            assertEquals("0", hidden.measuredText, "a preview that is not on screen is not polled")
            assertEquals(listOf(before[0] + 1, before[1], before[2]), states.map { it.revision }, "only the changed preview is redrawn")
        }
    }

    @Test
    fun unchangedTextIsMeasuredOnceATick() {
        val hud = PlainFieldHud("polled")
        scene(listOf(hud), { HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp)) }) { frame ->
            repeat(3) { frame() }
            val before = hud.measures
            repeat(5) { frame() }
            assertEquals(before, hud.measures, "nothing changed and no tick passed")

            hud.text = "1"
            EventManager.INSTANCE.post(TickEvent.End.INSTANCE)
            repeat(5) { frame() }
            assertEquals("1", hud.measuredText)
            assertEquals(before + 1, hud.measures)
        }
    }

    @Test
    fun failedLayoutIsRetried() {
        val hud = PlainFieldHud("failing")
        lateinit var state: HudPreviewState
        scene(listOf(hud), {
            state = rememberHudPreview(hud)
            HudPreviewCanvas(state, 1f, false, Modifier.size(100.dp))
        }) { frame ->
            repeat(3) { frame() }
            val revision = state.revision
            hud.failure = IllegalStateException("test")
            hud.staticWidth = true
            hud.staticW = 80f
            hud.staticH = 60f
            frame()
            assertEquals(revision, state.revision)

            hud.failure = null
            EventManager.INSTANCE.post(TickEvent.End.INSTANCE)
            frame()
            assertEquals(revision + 1, state.revision)
            assertEquals(80f, state.naturalWidth, "the size whose layout failed is applied")
        }
    }

    @Test
    fun previewOfAPlacedCloneFollowsItsText() {
        val hud = PlainFieldHud("placed")
        scene(emptyList(), { HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp)) }) { frame ->
            repeat(3) { frame() }
            hud.text = "1"
            EventManager.INSTANCE.post(TickEvent.End.INSTANCE)
            frame()
            assertEquals("1", hud.measuredText, "a HUD that is not a registered provider is polled too")
        }
    }

    @Test
    fun previewRelaysOutWhenShownAfterHiddenRecomposition() {
        var side by mutableFloatStateOf(50f)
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
