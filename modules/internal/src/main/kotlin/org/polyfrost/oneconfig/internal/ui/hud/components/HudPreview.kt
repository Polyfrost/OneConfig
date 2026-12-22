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
import androidx.compose.runtime.staticCompositionLocalOf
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
import org.polyfrost.oneconfig.api.hud.v1.HudPreviewSource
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

internal class HudPreviewState(private val hud: Hud, val runtime: PolyComposeRuntime) : HudPreviewSource {
    var naturalWidth by mutableStateOf(0f)
        internal set
    var naturalHeight by mutableStateOf(0f)
        internal set
    var measured by mutableStateOf(false)
        internal set

    val ready: Boolean get() = naturalWidth > 0f && naturalHeight > 0f

    private val viewers = ArrayList<() -> Boolean>()
    private val consumers = ArrayList<() -> Boolean>()
    private var disposed = false
    private var skippedLayout = false
    private var layoutFailing = false

    private val static: Boolean get() = hud.staticWidth && hud.staticW > 0f && hud.staticH > 0f
    private val boundsWidth: Float get() = if (static) hud.staticW else MEASURE_BOUNDS
    private val boundsHeight: Float get() = if (static) hud.staticH else MEASURE_BOUNDS
    private val contentWidth: Float get() = if (static) hud.staticW else runtime.root.width
    private val contentHeight: Float get() = if (static) hud.staticH else runtime.root.height

    fun attach(screenActive: () -> Boolean) {
        consumers.add(screenActive)
    }

    fun detach(screenActive: () -> Boolean) {
        consumers.remove(screenActive)
    }

    fun onShown(screenActive: () -> Boolean) {
        if (disposed) return
        viewers.add(screenActive)
        // a global recomposition may have happened while hidden, so force a layout pass on the next frame
        if (skippedLayout) HudManager.previewRevision.intValue++
    }

    fun onHidden(screenActive: () -> Boolean) {
        viewers.remove(screenActive)
    }

    fun measure() {
        hud.updateForPreview()
        runtime.frame(boundsWidth, boundsHeight)
        naturalWidth = contentWidth
        naturalHeight = contentHeight
        // Zero-size previews still count as measured so they don't block shortcut navigation
        measured = true
    }

    fun layout() {
        // hidden previews keep their size, the next update after they are shown lays them out
        if (ready && viewers.isEmpty()) {
            skippedLayout = true
            return
        }
        skippedLayout = false
        // text is read outside composition, so even fixed-size previews need a layout pass to pick up new values
        runtime.layout(boundsWidth, boundsHeight)
        // Values like FPS widen after the first measure. Never shrink, or the library reflows
        // whenever a value flips between digit counts.
        naturalWidth = maxOf(naturalWidth, contentWidth)
        naturalHeight = maxOf(naturalHeight, contentHeight)
    }

    fun dispose() {
        disposed = true
        HudManager.setPreviewed(hud, null)
        runtime.dispose()
    }

    // a screen that is kept while another one shows gets no frames, so each update asks its screen instead of being told
    // a zero-size preview has no canvas yet, and only gets one once an update gives it content
    override fun isShown(): Boolean = viewers.any { it() } || (!ready && consumers.any { it() })

    // text suppliers can read plain fields, which nothing reports as changed
    override fun layoutIfChanged(): Boolean = try {
        runtime.layoutIfChanged(boundsWidth, boundsHeight).also { layoutFailing = false }
    } catch (failure: Throwable) {
        if (failure.isFatalPreviewFailure()) throw failure
        if (!layoutFailing) LOGGER.error("Failed to lay out HUD preview for ${hud.title}", failure)
        layoutFailing = true
        false
    }

    init {
        HudManager.setPreviewed(hud, this)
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
    val screenActive = LocalPreviewScreenActive.current
    DisposableEffect(state, screenActive) {
        state.attach(screenActive)
        onDispose { state.detach(screenActive) }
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

/** Whether the screen showing the previews below is the one on screen, for screens that are kept while another shows */
internal val LocalPreviewScreenActive = staticCompositionLocalOf<() -> Boolean> { { true } }

internal val MenuScreenActive: () -> Boolean = { HudManager.isConfigUiOpen }

internal val EditorScreenActive: () -> Boolean = { HudManager.isEditorOpen }

private fun Modifier.updatesWhileVisible(states: List<HudPreviewState>, screenActive: () -> Boolean): Modifier =
    onVisibilityChanged(minFractionVisible = 0f) { visible ->
        for (state in states) if (visible) state.onShown(screenActive) else state.onHidden(screenActive)
    }

@Composable
internal fun HudPreviewCanvas(
    state: HudPreviewState,
    scale: Float,
    alwaysRedraw: Boolean,
    modifier: Modifier = Modifier
) {
    val tick = rememberRedrawTick(alwaysRedraw)

    val screenActive = LocalPreviewScreenActive.current

    key(state, screenActive) {
        Canvas(modifier.updatesWhileVisible(listOf(state), screenActive)) {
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

    val screenActive = LocalPreviewScreenActive.current

    key(states, screenActive) {
        Canvas(modifier.updatesWhileVisible(states, screenActive)) {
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
