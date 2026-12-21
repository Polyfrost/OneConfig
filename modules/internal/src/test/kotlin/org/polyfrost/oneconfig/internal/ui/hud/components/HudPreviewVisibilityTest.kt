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
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.FrameRecomposer
import androidx.compose.ui.scene.CanvasLayersComposeScene
import androidx.compose.ui.scene.SingleComposeSceneRenderingScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.backend.PolyCanvas
import org.polyfrost.compose.backend.PolyCompose
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeCanvas
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.render.PolyRenderer
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import java.lang.reflect.Proxy
import java.util.function.BooleanSupplier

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
    private fun previewed(hud: Hud): Boolean =
        (HudManager::class.java.getDeclaredField("previewedProviders").apply { isAccessible = true }.get(HudManager) as Map<Hud, BooleanSupplier>)[hud]?.asBoolean == true

    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).also { it.currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }

    private val owner = Owner()
    private var screenActive = true

    private fun scene(providers: List<Hud>, content: @Composable () -> Unit, block: (frame: () -> Unit) -> Unit) {
        ConfigManager.active()
        PolyCompose.install()
        val recomposer = FrameRecomposer(Dispatchers.Unconfined) {}
        val scope = SingleComposeSceneRenderingScope {}
        val scene = CanvasLayersComposeScene(recomposer, density = Density(1f), size = VIEWPORT)
        @Suppress("UNCHECKED_CAST")
        val registry = HudManager::class.java.getDeclaredField("hudProviders").apply { isAccessible = true }.get(HudManager) as MutableMap<Any, Hud>
        try {
            scene.setContent { CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalPreviewScreenActive provides { screenActive }, content = content) }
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
                    PreviewVisibleWhen(i, { list.layoutInfo.visibleItemsInfo.any { it.key == i } }) {
                        HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp))
                    }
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
        assertFalse(huds.any(::previewed))
    }

    @Test
    fun previewsOfAScreenThatIsNotShowingAreNotUpdated() {
        val hud = TrackedHud(0)
        scene(listOf(hud), { HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp)) }) { frame ->
            repeat(3) { frame() }
            assertTrue(previewed(hud))

            // a kept screen gets no frames while another one shows
            screenActive = false
            assertFalse(previewed(hud))

            screenActive = true
            assertTrue(previewed(hud))
        }
    }

    @Test
    fun previewsInAStoppedPageAreNotUpdated() {
        val hud = TrackedHud(0)
        scene(listOf(hud), { HudPreviewCanvas(rememberHudPreview(hud), 1f, false, Modifier.size(100.dp)) }) { frame ->
            repeat(3) { frame() }
            owner.registry.currentState = Lifecycle.State.CREATED
            repeat(2) { frame() }
            assertFalse(previewed(hud))

            owner.registry.currentState = Lifecycle.State.RESUMED
            repeat(2) { frame() }
            assertTrue(previewed(hud))
        }
    }

    @Test
    fun emptyPreviewsKeepUpdating() {
        val hud = TrackedHud(0, side = { 0f })
        scene(listOf(hud), { rememberHudPreview(hud) }) { frame ->
            repeat(2) { frame() }
            assertTrue(previewed(hud), "nothing can show it until an update gives it a size")
        }
        assertFalse(previewed(hud))
    }

    @Test
    fun previewRelaysOutWhenShownAfterHiddenRecomposition() {
        val huds = List(20) { TrackedHud(it, changes = false) }
        lateinit var list: LazyListState
        scene(huds, {
            list = rememberLazyListState()
            LazyColumn(Modifier.size(100.dp, 200.dp), list, cacheWindow = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 1f)) {
                items(huds.size, key = { it }) { i ->
                    PreviewVisibleWhen(i, { list.layoutInfo.visibleItemsInfo.any { it.key == i } }) {
                        HudPreviewCanvas(rememberHudPreview(huds[i]), 1f, false, Modifier.size(100.dp))
                    }
                }
            }
        }) { frame ->
            repeat(3) { frame() }
            list.dispatchRawDelta(200f)
            repeat(3) { frame() }
            HudManager.previewRevision.intValue++
            repeat(3) { frame() }
            val settled = HudManager.previewRevision.intValue
            list.dispatchRawDelta(-200f)
            frame()
            assertTrue(HudManager.previewRevision.intValue > settled, "a preview that skipped layout while hidden is laid out again once shown")
        }
    }
}
