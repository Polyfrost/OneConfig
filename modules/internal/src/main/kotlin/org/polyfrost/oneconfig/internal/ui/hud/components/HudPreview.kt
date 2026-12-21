package org.polyfrost.oneconfig.internal.ui.hud.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.compose.runtime.PolyComposeHost
import org.polyfrost.compose.runtime.PolyComposeRuntime
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.localizedValue

private const val MAX_PREVIEW_SCALE = 2f

private const val MEASURE_BOUNDS = 2000f
private val LOGGER = LogManager.getLogger("OneConfig/HUD-Preview")

@Suppress("DEPRECATION")
private fun Throwable.isFatalPreviewFailure(): Boolean = this is VirtualMachineError

private fun Hud.updateForPreview() {
    try {
        update()
    } catch (failure: Throwable) {
        if (failure.isFatalPreviewFailure()) throw failure
        LOGGER.error("Failed to update HUD preview for $title", failure)
    }
}

@OptIn(InternalOneConfigUiApi::class)
internal class HudPreviewState(private val hud: Hud, val runtime: PolyComposeRuntime) {
    var naturalWidth by mutableStateOf(0f)
        internal set
    var naturalHeight by mutableStateOf(0f)
        internal set
    var measured by mutableStateOf(false)
        internal set

    val ready: Boolean get() = naturalWidth > 0f && naturalHeight > 0f

    private var visibleCanvases = 0
    private var consumers = 0
    private var disposed = false
    private var skippedLayout = false

    fun attach() {
        consumers++
        refreshPreviewed()
    }

    fun detach() {
        consumers--
        refreshPreviewed()
    }

    fun onShown() {
        if (disposed || visibleCanvases++ > 0) return
        refreshPreviewed()
        // a global recomposition may have happened while hidden, so force a layout pass on the next frame
        if (skippedLayout) HudManager.previewRevision.intValue++
    }

    fun onHidden() {
        if (disposed) return
        visibleCanvases--
        refreshPreviewed()
    }

    fun measure() {
        hud.updateForPreview()
        if (static) {
            runtime.frame(hud.staticW, hud.staticH)
            naturalWidth = hud.staticW
            naturalHeight = hud.staticH
        } else {
            runtime.frame(MEASURE_BOUNDS, MEASURE_BOUNDS)
            naturalWidth = runtime.root.width
            naturalHeight = runtime.root.height
        }
        // Zero-size previews still count as measured so they don't block shortcut navigation
        measured = true
        refreshPreviewed()
    }

    fun layout() {
        // hidden previews keep their size, the next update after they are shown lays them out
        if (ready && visibleCanvases == 0) {
            skippedLayout = true
            return
        }
        skippedLayout = false
        // text is read outside composition, so even fixed-size previews need a layout pass to pick up new values
        if (static) {
            runtime.layout(hud.staticW, hud.staticH)
            naturalWidth = hud.staticW
            naturalHeight = hud.staticH
            return refreshPreviewed()
        }
        runtime.layout(MEASURE_BOUNDS, MEASURE_BOUNDS)
        // Values like FPS widen after the first measure. Never shrink, or the library reflows
        // whenever a value flips between digit counts.
        naturalWidth = maxOf(naturalWidth, runtime.root.width)
        naturalHeight = maxOf(naturalHeight, runtime.root.height)
        refreshPreviewed()
    }

    fun dispose() {
        disposed = true
        HudManager.setPreviewed(hud, false)
        runtime.dispose()
    }

    private val static: Boolean get() = hud.staticWidth && hud.staticW > 0f && hud.staticH > 0f

    // a zero-size preview has no canvas yet, and only gets one once an update gives it content
    private fun refreshPreviewed() {
        if (!disposed) HudManager.setPreviewed(hud, visibleCanvases > 0 || (!ready && consumers > 0))
    }
}

private object HudPreviewCache {
    private val cache = HashMap<Hud, HudPreviewState>()
    private var generation = Int.MIN_VALUE

    fun get(hud: Hud, revision: Int, build: () -> HudPreviewState): HudPreviewState {
        if (revision != generation) {
            releaseAll()
            generation = revision
        }
        return cache.getOrPut(hud, build)
    }

    fun releaseAll() {
        if (cache.isEmpty()) return
        for (state in cache.values) {
            try {
                state.dispose()
            } catch (failure: Throwable) {
                if (failure.isFatalPreviewFailure()) throw failure
                LOGGER.warn("Failed to dispose HUD preview", failure)
            }
        }
        cache.clear()
    }
}

// counts the releases, so that what remembers a preview makes a new one instead of showing a disposed one
private var released by mutableIntStateOf(0)

/**
 * Disposes the previews made so far, for before Hotwire turns mods off: it takes the ones of their HUDs out of the
 * cache, which could then never dispose them
 */
fun releaseHudPreviews() {
    HudPreviewCache.releaseAll()
    released++
}

@Composable
internal fun rememberHudPreview(hud: Hud): HudPreviewState {
    val revision = HudManager.revision
    val state = remember(hud, revision, released) {
        HudPreviewCache.get(hud, revision) {
            hud.updateForPreview()
            HudPreviewState(
                hud,
                PolyComposeRuntime(PolyComposeHost.previews).also { rt ->
                    rt.setContent { hud.Content() }
                }
            )
        }
    }
    DisposableEffect(state) {
        state.attach()
        onDispose { state.detach() }
    }
    LaunchedEffect(state) {
        if (!state.ready) state.measure()
        snapshotFlow { HudManager.previewRevision.intValue }.collect { state.layout() }
    }
    return state
}

internal fun hudPreviewScale(naturalW: Float, naturalH: Float, availableW: Float, availableH: Float): Float {
    if (naturalW <= 0f || naturalH <= 0f) return MAX_PREVIEW_SCALE
    return minOf(MAX_PREVIEW_SCALE, availableW / naturalW, availableH / naturalH).coerceAtLeast(0.05f)
}

@Composable
private fun rememberRedrawTick(alwaysRedraw: Boolean): State<Int> {
    val revision = remember { mutableIntStateOf(0) }
    LaunchedEffect(alwaysRedraw) {
        if (!alwaysRedraw) return@LaunchedEffect
        while (true) {
            withFrameNanos { revision.intValue++ }
        }
    }
    return revision
}

private fun Modifier.updatesWhileVisible(states: List<HudPreviewState>): Modifier =
    onVisibilityChanged(minFractionVisible = 0f) { visible ->
        for (state in states) if (visible) state.onShown() else state.onHidden()
    }

@Composable
internal fun HudPreviewCanvas(
    state: HudPreviewState,
    scale: Float,
    alwaysRedraw: Boolean,
    modifier: Modifier = Modifier
) {
    val tick = rememberRedrawTick(alwaysRedraw)

    // a new state gets a new node, so that the old one is told it is hidden
    key(state) {
        Canvas(modifier.updatesWhileVisible(listOf(state))) {
            HudManager.previewRevision.intValue
            if (alwaysRedraw) tick.value
            val w = size.width
            val h = size.height
            drawPoly { ctx ->
                val r = ctx.renderer
                r.save()
                r.clipRect(0f, 0f, w, h)
                r.scale(scale, scale)
                Snapshot.withoutReadObservation { state.runtime.root.render(ctx) }
                r.restore()
            }
        }
    }
}

internal class HudPresetPart(val state: HudPreviewState, val x: Float, val y: Float, val scale: Float)

@Composable
internal fun HudPresetPreviewCanvas(
    parts: List<HudPresetPart>,
    scale: Float,
    alwaysRedraw: Boolean,
    modifier: Modifier = Modifier
) {
    val tick = rememberRedrawTick(alwaysRedraw)
    val states = remember(parts) { parts.map { it.state } }

    // a new state gets a new node, so that the old one is told it is hidden
    key(states) {
        Canvas(modifier.updatesWhileVisible(states)) {
            HudManager.previewRevision.intValue
            if (alwaysRedraw) tick.value
            val w = size.width
            val h = size.height
            drawPoly { ctx ->
                val r = ctx.renderer
                r.save()
                r.clipRect(0f, 0f, w, h)
                r.scale(scale, scale)
                for (part in parts) {
                    r.save()
                    r.translate(part.x, part.y)
                    r.scale(part.scale, part.scale)
                    Snapshot.withoutReadObservation { part.state.runtime.root.render(ctx) }
                    r.restore()
                }
                r.restore()
            }
        }
    }
}

private object IntrinsicSafeMeasurePolicy : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val placeables = measurables.map { it.measure(constraints) }
        val width = placeables.maxOfOrNull { it.width } ?: constraints.minWidth
        val height = placeables.maxOfOrNull { it.height } ?: constraints.minHeight
        return layout(width, height) { placeables.forEach { it.place(0, 0) } }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = 0
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = 0
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = 0
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = 0
}

@Composable
internal fun HudPreview(hud: Hud, modifier: Modifier = Modifier) {
    val state = rememberHudPreview(hud)
    val density = LocalDensity.current.density

    Layout(modifier = modifier, measurePolicy = IntrinsicSafeMeasurePolicy, content = {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val availableW = maxWidth.value * density
            val availableH = maxHeight.value * density
            if (!state.ready || availableW <= 0f || availableH <= 0f) {
                Text(
                    localizedValue(hud.title) ?: hud.title,
                    color = LocalTheme.current.textColor,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
                return@BoxWithConstraints
            }
            val scale = hudPreviewScale(state.naturalWidth, state.naturalHeight, availableW, availableH)
            val w = (state.naturalWidth * scale / density).dp
            val h = (state.naturalHeight * scale / density).dp
            HudPreviewCanvas(state, scale, hud.alwaysRedraw, Modifier.size(w, h))
        }
    })
}
