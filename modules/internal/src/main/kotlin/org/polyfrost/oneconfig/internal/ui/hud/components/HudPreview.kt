package org.polyfrost.oneconfig.internal.ui.hud.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.layout.LayoutBoundsHolder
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
import kotlinx.coroutines.flow.first
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.compose.render.FontManager
import org.polyfrost.compose.runtime.PolyComposeClock
import org.polyfrost.compose.runtime.PolyComposeRuntime
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.event.v1.eventHandler
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.localizedValue

private const val MAX_PREVIEW_SCALE = 2f

private const val MEASURE_BOUNDS = 2000f

private const val EMPTY_POLL_TICKS = 10

private val LOGGER = LogManager.getLogger("OneConfig/HUD-Preview")

private fun Throwable.isFatalPreviewFailure(): Boolean = this is VirtualMachineError

private object ClientTicks {
    var count = 0
        private set

    init {
        eventHandler { _: TickEvent.End -> count++ }
    }
}

/** Previews without a size have no canvas that could show them, so they are only checked for content now and then */
private object EmptyPreviews {
    private class Entry(val state: HudPreviewState, val inEditor: Boolean)

    private var entries = emptyList<Entry>()
    private var ticks = 0

    init {
        eventHandler { _: TickEvent.End ->
            if (++ticks % EMPTY_POLL_TICKS == 0 && HudManager.isEditing) {
                for (entry in entries) if (entry.inEditor == HudManager.isEditorOpen) entry.state.poll()
            }
        }
    }

    suspend fun awaitContent(state: HudPreviewState, inEditor: Boolean) {
        val entry = Entry(state, inEditor)
        entries += entry
        try {
            snapshotFlow { state.ready }.first { it }
        } finally {
            entries -= entry
        }
    }

    fun remove(state: HudPreviewState) {
        entries = entries.filter { it.state !== state }
    }
}

internal class HudPreviewState(private val hud: Hud) {
    // a clock of its own, so that measuring one preview doesn't run a frame for all of them
    private val clock = PolyComposeClock()
    val runtime = PolyComposeRuntime(clock).also { rt -> rt.setContent { hud.Content() } }

    var naturalWidth by mutableFloatStateOf(0f)
        private set
    var naturalHeight by mutableFloatStateOf(0f)
        private set
    var measured by mutableStateOf(false)
        private set
    var revision by mutableIntStateOf(0)
        private set

    val ready: Boolean get() = naturalWidth > 0f && naturalHeight > 0f

    private val static: Boolean get() = hud.staticWidth && hud.staticW > 0f && hud.staticH > 0f
    private val boundsWidth: Float get() = if (static) hud.staticW else MEASURE_BOUNDS
    private val boundsHeight: Float get() = if (static) hud.staticH else MEASURE_BOUNDS

    private var menuViewers = 0
    private var editorViewers = 0
    private var contentStamp = -1
    private var polledTick = 0
    private var laidOutWidth = 0f
    private var laidOutHeight = 0f
    private var laidOutFonts = 0
    private var stale = true
    private var failing = false
    private var fittedStatic = false
    private val onFrame: (Int) -> Unit = ::update

    fun onShown(inEditor: Boolean) {
        if ((if (inEditor) editorViewers++ else menuViewers++) > 0) return
        stale = true
        HudManager.showPreview(hud, inEditor, onFrame)
    }

    fun onHidden(inEditor: Boolean) {
        if ((if (inEditor) --editorViewers else --menuViewers) == 0) HudManager.hidePreview(hud, inEditor, onFrame)
    }

    fun measure() {
        runtime.frame(boundsWidth, boundsHeight)
        fitContent()
        // Zero-size previews still count as measured so they don't block shortcut navigation
        measured = true
    }

    fun poll() {
        HudManager.updateIfDue(hud)
        try {
            measure()
            failing = false
        } catch (failure: Throwable) {
            layoutFailed(failure)
        }
    }

    private fun update(stamp: Int) {
        try {
            if (clock.frame(notify = false)) stale = true
            if (stamp != contentStamp) {
                contentStamp = stamp
                runtime.contentChanged()
                stale = true
            }
            val width = boundsWidth
            val height = boundsHeight
            val fonts = FontManager.revision
            // text can come from plain fields, which nothing reports as changed, so it is polled once a tick
            val tick = ClientTicks.count
            if (!stale && tick == polledTick && width == laidOutWidth && height == laidOutHeight && fonts == laidOutFonts) return
            stale = false
            polledTick = tick
            laidOutWidth = width
            laidOutHeight = height
            laidOutFonts = fonts
            if (!runtime.layoutIfChanged(width, height)) return
            fitContent()
            failing = false
            revision++
        } catch (failure: Throwable) {
            layoutFailed(failure)
        }
    }

    private fun layoutFailed(failure: Throwable) {
        if (failure.isFatalPreviewFailure()) throw failure
        if (!failing) LOGGER.error("Failed to lay out HUD preview for ${hud.title}", failure)
        failing = true
        // the runtime already counts the changes of the failed layout as laid out
        runtime.invalidateLayout()
    }

    private fun fitContent() {
        val width = runtime.root.width
        val height = runtime.root.height
        if (static) {
            naturalWidth = hud.staticW
            naturalHeight = hud.staticH
            fittedStatic = true
        } else if (fittedStatic && width > 0f && height > 0f) {
            naturalWidth = width
            naturalHeight = height
            fittedStatic = false
        } else {
            // Values like FPS widen after the first measure. Never shrink, or the library reflows
            // whenever a value flips between digit counts.
            naturalWidth = maxOf(naturalWidth, width)
            naturalHeight = maxOf(naturalHeight, height)
        }
    }

    fun dispose() {
        HudManager.hidePreview(hud, false, onFrame)
        HudManager.hidePreview(hud, true, onFrame)
        EmptyPreviews.remove(this)
        runtime.dispose()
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
internal fun rememberHudPreview(hud: Hud, inEditor: Boolean = false): HudPreviewState {
    val revision = HudManager.revision
    val state = remember(hud, revision, released) {
        HudPreviewCache.get(hud, revision) {
            HudManager.updateIfDue(hud)
            HudPreviewState(hud)
        }
    }
    LaunchedEffect(state) {
        if (state.ready) return@LaunchedEffect
        state.measure()
        if (!state.ready) EmptyPreviews.awaitContent(state, inEditor)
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

/** Bounds of the list around a preview, which can clip it while it is still inside the window */
internal val LocalPreviewViewport = staticCompositionLocalOf<LayoutBoundsHolder?> { null }

@Composable
private fun Modifier.updatesWhileVisible(states: List<HudPreviewState>, inEditor: Boolean): Modifier =
    onVisibilityChanged(minFractionVisible = 0f, viewportBounds = LocalPreviewViewport.current) { visible ->
        for (state in states) if (visible) state.onShown(inEditor) else state.onHidden(inEditor)
    }

@Composable
internal fun HudPreviewCanvas(
    state: HudPreviewState,
    scale: Float,
    alwaysRedraw: Boolean,
    modifier: Modifier = Modifier,
    inEditor: Boolean = false,
) {
    val tick = rememberRedrawTick(alwaysRedraw)

    key(state) {
        Canvas(modifier.updatesWhileVisible(listOf(state), inEditor)) {
            state.revision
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
    modifier: Modifier = Modifier,
    inEditor: Boolean = false,
) {
    val tick = rememberRedrawTick(alwaysRedraw)
    val states = parts.map { it.state }.filter { it.ready }

    key(states) {
        Canvas(modifier.updatesWhileVisible(states, inEditor)) {
            for (state in states) state.revision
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
