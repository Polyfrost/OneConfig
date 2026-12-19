package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.Icon
import org.polyfrost.design.ui.components.popupSurface
import org.polyfrost.design.ui.internal.components.polyGlassSurface
import org.polyfrost.design.ui.internal.themes.GlassTintColor
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.internal.ui.components.ContentSlide
import org.polyfrost.oneconfig.internal.ui.components.translated
import kotlin.math.exp
import kotlin.math.roundToInt

object ConfigPreviewHost {
    @Volatile
    var content: (@Composable (callback: Any, glow: Float, shape: Shape, modifier: Modifier) -> Unit)? = null
}

private val PreviewMargin = 16.dp
private val PreviewSnapDistance = 48.dp
private const val PREVIEW_LIFT_SCALE = 1.04f

private val PreviewHiddenGap = 24.dp
private const val PREVIEW_REVEAL_MILLIS = 350

private const val PREVIEW_FOLLOW_GRABBED = 35f
private const val PREVIEW_FOLLOW_SETTLE = 14f

private const val PREVIEW_MIN_SIDE = 64f
private const val PREVIEW_MIN_SCALE = 0.75f
private const val PREVIEW_MAX_SCALE = 1.5f
private val PreviewCorner = 18.dp

private val PreviewTabHeight = 22.dp
private val PreviewTabButton = 22.dp
private val PreviewTabGripWidth = 26.dp
private val PreviewTabButtonInset = 3.dp

private val PreviewElevation = 16.dp

private class PreviewPanelState {
    var target by mutableStateOf(Offset.Zero)

    var scale by mutableFloatStateOf(1f)
    var hidden by mutableStateOf(false)
}

private val previewPanels = HashMap<String, PreviewPanelState>()

internal enum class PanelEdge { Left, Right, Top, Bottom }

@Composable
internal fun PreviewPanel(callback: Any, tree: Tree, id: String) {
    val density = LocalDensity.current
    val state = remember(id) { previewPanels.getOrPut(id, ::PreviewPanelState) }
    val baseWidth = (tree.getMetadata<Number>("previewWidth")?.toFloat() ?: 160f).coerceAtLeast(PREVIEW_MIN_SIDE).dp
    val baseHeight = (tree.getMetadata<Number>("previewHeight")?.toFloat() ?: 160f).coerceAtLeast(PREVIEW_MIN_SIDE).dp
    val glow = tree.getMetadata<Number>("previewGlow")?.toFloat() ?: 0f
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(active) {
        val spec = if (active) tween<Float>(
            PREVIEW_REVEAL_MILLIS,
            easing = FastOutSlowInEasing
        ) else tween(ContentSlide.millis(), easing = FastOutLinearInEasing)
        reveal.animateTo(if (active) 1f else 0f, Motion.spec(spec))
    }
    val collapse = Motion.animateFloatAsState(
        if (state.hidden) 1f else 0f,
        tween(PREVIEW_REVEAL_MILLIS, easing = FastOutSlowInEasing),
        "PreviewCollapse"
    )
    val hiddenGap = with(density) { (PreviewMargin + PreviewHiddenGap).toPx() }
    val margin = with(density) { PreviewMargin.toPx() }
    val basePx = with(density) { Size(baseWidth.toPx(), baseHeight.toPx()) }
    val gripWidth = PreviewTabGripWidth * (1f - collapse.value)
    val sizeButtonWidth = PreviewTabButton * (1f - collapse.value)
    val tabPx = with(density) { Size((gripWidth + PreviewTabButton + sizeButtonWidth).toPx(), PreviewTabHeight.toPx()) }
    val theme = PolyTheme.current
    val cornerRadius =
        with(density) { theme.popupShape.createOutline(Size(100f, 100f), LocalLayoutDirection.current, this) }
            .let { (it as? Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f }
    val tabRadius = minOf(cornerRadius, tabPx.height / 2f)
    val tabRadiusDp = with(density) { tabRadius.toDp() }

    BoxWithConstraints(Modifier.fillMaxSize().padding(PreviewMargin)) {
        val area = with(density) { Size(maxWidth.toPx(), maxHeight.toPx() - tabPx.height) }
        val scaleRange by rememberUpdatedState(previewScaleRange(basePx, area))
        val scale = state.scale.coerceIn(scaleRange.start, scaleRange.endInclusive)
        val panelPx = Size(basePx.width * scale, basePx.height * scale)
        val limits by rememberUpdatedState(
            Offset(
                (area.width - panelPx.width).coerceAtLeast(0f),
                (area.height - panelPx.height).coerceAtLeast(0f)
            )
        )
        val snap = with(density) { PreviewSnapDistance.toPx() }
        val shown = remember(id) { mutableStateOf(state.target) }
        var grabbed by remember { mutableStateOf(false) }
        val lift = Motion.animateFloatAsState(
            if (grabbed && !Motion.reduced) PREVIEW_LIFT_SCALE else 1f,
            spring(),
            "PreviewLift"
        )

        fun clampedTarget() = Offset(state.target.x.coerceIn(-limits.x, 0f), state.target.y.coerceIn(-limits.y, 0f))

        //ease towards cursor
        LaunchedEffect(id) {
            while (true) {
                snapshotFlow { clampedTarget() != shown.value }.first { it }
                var last = 0L
                while (shown.value != clampedTarget()) {
                    withFrameNanos { now ->
                        val dt = if (last == 0L) 1f / 60f else ((now - last) / 1e9f).coerceIn(0f, 0.1f)
                        last = now
                        val goal = clampedTarget()
                        val gap = goal - shown.value
                        val rate = if (grabbed) PREVIEW_FOLLOW_GRABBED else PREVIEW_FOLLOW_SETTLE
                        shown.value =
                            if (Motion.reduced || gap.getDistance() < 0.5f) goal else shown.value + gap * (1f - exp(-rate * dt))
                    }
                }
            }
        }

        fun awayOffset(): Offset =
            hideOffset(shown.value, -limits, Size(panelPx.width, panelPx.height + tabPx.height), hiddenGap)

        fun attachedTab(): Offset {
            val away = awayOffset() * collapse.value
            return Offset(
                area.width - panelPx.width + shown.value.x + away.x + (panelPx.width - tabPx.width) / 2f,
                area.height - panelPx.height + shown.value.y + away.y,
            )
        }

        fun restingTab(): Offset = attachedTab().let {
            Offset(
                it.x.coerceIn(-margin, area.width + margin - tabPx.width),
                it.y.coerceIn(-margin, area.height + margin)
            )
        }

        val detached by remember(
            area,
            panelPx,
            tabPx,
            margin
        ) { derivedStateOf { (restingTab() - attachedTab()).getDistance() > 0.5f } }

        fun Modifier.dragsPanel(coordinates: Array<LayoutCoordinates?>): Modifier = pointerInput(state) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (state.hidden) return@awaitEachGesture
                val start =
                    coordinates[0]?.takeIf { it.isAttached }?.localToRoot(down.position) ?: return@awaitEachGesture
                val from = clampedTarget()
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Scroll) continue
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val at = coordinates[0]?.takeIf { it.isAttached }?.localToRoot(change.position) ?: break
                        val delta = at - start
                        if (!grabbed && delta.getDistance() > viewConfiguration.touchSlop) grabbed = true
                        if (grabbed) {
                            state.target = Offset(
                                (from.x + delta.x).coerceIn(-limits.x, 0f),
                                (from.y + delta.y).coerceIn(-limits.y, 0f)
                            )
                            change.consume()
                        }
                    }
                } finally {
                    if (grabbed) state.target = snapToNearestEdge(clampedTarget(), -limits, snap)
                    grabbed = false
                }
            }
        }

        fun Modifier.resizesPanel(right: Boolean, bottom: Boolean, coordinates: Array<LayoutCoordinates?>): Modifier =
            pointerInput(state, basePx, right, bottom) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val start =
                        coordinates[0]?.takeIf { it.isAttached }?.localToRoot(down.position) ?: return@awaitEachGesture
                    val fromScale = state.scale.coerceIn(scaleRange.start, scaleRange.endInclusive)
                    val from = clampedTarget()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val at = coordinates[0]?.takeIf { it.isAttached }?.localToRoot(change.position) ?: break
                            val next = resizedScale(fromScale, at - start, right, bottom, basePx, scaleRange)
                            state.scale = next
                            val grown = Offset(basePx.width * (next - fromScale), basePx.height * (next - fromScale))
                            state.target =
                                Offset(from.x + if (right) grown.x else 0f, from.y + if (bottom) grown.y else 0f)
                            shown.value = clampedTarget()
                            change.consume()
                        }
                    } finally {
                        state.target = snapToNearestEdge(clampedTarget(), -limits, snap)
                    }
                }
            }

        val dotColor = theme.textColorSecondary
        val glass = LocalTheme.current.isPolyGlass
        val panelShape = remember(theme.popupShape, detached, tabPx, density) {
            PanelWithTabShape(theme.popupShape, if (detached) null else tabPx.width, tabPx.height, tabRadius)
        }
        val panel = remember { arrayOfNulls<LayoutCoordinates>(1) }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .zIndex(1f)
                .offset {
                    val away = awayOffset() * maxOf(collapse.value, 1f - reveal.value)
                    IntOffset((shown.value.x + away.x).roundToInt(), (shown.value.y + away.y).roundToInt())
                }
                .graphicsLayer {
                    scaleX = lift.value
                    scaleY = lift.value
                }
                .size(with(density) { panelPx.width.toDp() }, with(density) { (panelPx.height + tabPx.height).toDp() }),
        ) {
            //polycompose needs to allow more shapes for the glass
            if (theme.shadowEnabled) {
                Box(
                    Modifier.padding(top = PreviewTabHeight).fillMaxSize().shadow(
                        PreviewElevation,
                        theme.popupShape,
                        ambientColor = theme.shadowColor,
                        spotColor = theme.shadowColor
                    )
                )
            }
            if (glass) {
                Box(Modifier.padding(top = PreviewTabHeight).fillMaxSize().polyGlassSurface(theme.popupShape))
                if (!detached) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .drawBehind {
                                clipRect(bottom = tabPx.height) {
                                    drawOutline(
                                        panelShape.createOutline(size, layoutDirection, this),
                                        GlassTintColor.fill
                                    )
                                }
                            },
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val outline = panelShape.createOutline(size, layoutDirection, this)
                        drawOutline(outline, theme.popupBackground)
                        drawContent()
                        drawOutline(outline, theme.borderColor, style = Stroke(1.dp.toPx()))
                    },
            ) {
                Box(
                    Modifier
                        .padding(top = PreviewTabHeight)
                        .fillMaxSize()
                        .clip(theme.popupShape)
                        .onPlaced { panel[0] = it }
                        .dragsPanel(panel),
                ) {
                    if (collapse.value < 1f) ConfigPreviewHost.content?.invoke(
                        callback,
                        glow,
                        theme.popupShape,
                        Modifier.fillMaxSize()
                    )
                    for (right in listOf(false, true)) for (bottom in listOf(false, true)) {
                        val corner =
                            if (bottom) (if (right) Alignment.BottomEnd else Alignment.BottomStart) else (if (right) Alignment.TopEnd else Alignment.TopStart)
                        val hover = remember { MutableInteractionSource() }
                        val cornerAt = remember { arrayOfNulls<LayoutCoordinates>(1) }
                        val hovered by hover.collectIsHoveredAsState()
                        val grip by Motion.animateFloatAsState(
                            if (hovered) 1f else 0f,
                            tween(Motion.standard),
                            "PreviewGrip"
                        )
                        Box(
                            Modifier
                                .align(corner)
                                .size(PreviewCorner)
                                .hoverable(hover)
                                .drawBehind {
                                    if (grip > 0f) resizeGrip(
                                        right,
                                        bottom,
                                        dotColor.copy(alpha = dotColor.alpha * grip),
                                        cornerRadius
                                    )
                                }
                                .onPlaced { cornerAt[0] = it }
                                .resizesPanel(right, bottom, cornerAt),
                        )
                    }
                }
            }
        }

        val tab = remember { arrayOfNulls<LayoutCoordinates>(1) }
        val label = if (state.hidden) translated(
            "oneconfig.preview.show",
            "Show preview"
        ) else translated("oneconfig.preview.hide", "Hide preview")
        val large = state.scale > (scaleRange.start + scaleRange.endInclusive) / 2f
        val sizeLabel = if (large) translated(
            "oneconfig.preview.smaller",
            "Shrink preview"
        ) else translated("oneconfig.preview.larger", "Enlarge preview")
        val scope = rememberCoroutineScope()
        val sizeJob = remember { arrayOfNulls<Job>(1) }
        fun toggleSize() {
            val from = state.scale.coerceIn(scaleRange.start, scaleRange.endInclusive)
            val to = if (large) scaleRange.start else scaleRange.endInclusive
            val start = clampedTarget()
            val keepLeft = start.x - (-limits.x) < -start.x
            val keepTop = start.y - (-limits.y) < -start.y
            sizeJob[0]?.cancel()
            sizeJob[0] = scope.launch {
                animate(
                    from,
                    to,
                    animationSpec = Motion.spec(tween(PREVIEW_REVEAL_MILLIS, easing = FastOutSlowInEasing))
                ) { value, _ ->
                    state.scale = value
                    val grown = Offset(basePx.width * (value - from), basePx.height * (value - from))
                    state.target =
                        Offset(start.x + if (keepLeft) grown.x else 0f, start.y + if (keepTop) grown.y else 0f)
                    shown.value = clampedTarget()
                }
            }
        }
        Row(
            Modifier
                .align(Alignment.TopStart)
                .zIndex(2f)
                .offset {
                    val at = restingTab() + awayOffset() * (1f - reveal.value)
                    IntOffset(at.x.roundToInt(), at.y.roundToInt())
                }
                .graphicsLayer {
                    if (!detached) {
                        scaleX = lift.value
                        scaleY = lift.value
                        transformOrigin = TransformOrigin(0.5f, 0.5f + panelPx.height / tabPx.height / 2f)
                    }
                }
                .size(with(density) { tabPx.width.toDp() }, PreviewTabHeight)
                .then(
                    if (!detached) {
                        Modifier.clip(RoundedCornerShape(topStart = tabRadiusDp, topEnd = tabRadiusDp))
                    } else {
                        Modifier
                            .then(
                                if (theme.shadowEnabled) Modifier.shadow(
                                    PreviewElevation,
                                    RoundedCornerShape(tabRadiusDp),
                                    ambientColor = theme.shadowColor,
                                    spotColor = theme.shadowColor
                                ) else Modifier
                            )
                            .popupSurface(RoundedCornerShape(tabRadiusDp))
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val hoverShape = RoundedCornerShape((tabRadiusDp - PreviewTabButtonInset).coerceAtLeast(0.dp))
            TabButton(
                if (state.hidden) "eye" else "eye-off",
                label,
                dotColor,
                hoverShape,
                onClick = { state.hidden = !state.hidden },
                modifier = Modifier.size(PreviewTabButton),
            )
            Box(
                Modifier
                    .size(gripWidth, PreviewTabHeight)
                    .onPlaced { tab[0] = it }
                    .dragsPanel(tab)
                    .then(if (state.hidden) Modifier else Modifier.pointerHoverIcon(PointerIcon.Hand))
                    .drawBehind { dragGrip(dotColor.copy(alpha = dotColor.alpha * (1f - collapse.value))) },
            )
            TabButton(
                "arrows-diagonal",
                sizeLabel,
                dotColor.copy(alpha = dotColor.alpha * (1f - collapse.value)),
                hoverShape,
                onClick = { toggleSize() },
                modifier = Modifier.size(sizeButtonWidth, PreviewTabButton),
                enabled = !state.hidden,
            )
        }
    }
}

@Composable
private fun TabButton(
    icon: String,
    label: String,
    tint: Color,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val hover = remember { MutableInteractionSource() }
    val press = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Box(
        modifier
            .hoverable(hover)
            .clickable(
                press,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick
            )
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (hovered && enabled) Box(
            Modifier.matchParentSize().padding(PreviewTabButtonInset)
                .background(tint.copy(alpha = tint.alpha * 0.2f), shape)
        )
        Icon(icon, label, Modifier.size(14.dp), tint = tint)
    }
}

private fun DrawScope.dragGrip(color: Color) {
    val dot = 1.dp.toPx()
    val step = 4.dp.toPx()
    val left = size.width / 2f - step
    val top = size.height / 2f - step / 2f
    for (row in 0..1) for (col in 0..2) drawCircle(color, dot, Offset(left + col * step, top + row * step))
}

private fun DrawScope.resizeGrip(right: Boolean, bottom: Boolean, color: Color, cornerRadius: Float) {
    val dot = 1.dp.toPx()
    val step = 3.5.dp.toPx()
    val inset = 3.dp.toPx() + cornerRadius * 0.4f
    for (a in 0..2) for (b in 0..2 - a) {
        val x = inset + a * step
        val y = inset + b * step
        drawCircle(color, dot, Offset(if (right) size.width - x else x, if (bottom) size.height - y else y))
    }
}

private class PanelWithTabShape(
    private val base: Shape,
    private val tabWidth: Float?,
    private val tabHeight: Float,
    private val tabRadius: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val panel = Size(size.width, size.height - tabHeight)
        val radius = ((base.createOutline(
            panel,
            layoutDirection,
            density
        ) as? Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f)
            .coerceAtMost(minOf(panel.width, panel.height) / 2f)
        val path = Path()
        val top = tabHeight
        val k = 0.5523f
        fun corner(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) =
            path.cubicTo(x0 + (cx - x0) * k, y0 + (cy - y0) * k, x1 + (cx - x1) * k, y1 + (cy - y1) * k, x1, y1)
        path.moveTo(0f, top + radius)
        corner(0f, top + radius, 0f, top, radius, top)
        if (tabWidth != null) {
            val left = (size.width - tabWidth) / 2f
            val right = left + tabWidth
            val r = tabRadius.coerceAtMost(minOf(tabWidth, tabHeight) / 2f)
            val fillet = minOf(r, left - radius).coerceAtLeast(0f)
            path.lineTo(left - fillet, top)
            corner(left - fillet, top, left, top, left, top - fillet)
            path.lineTo(left, r)
            corner(left, r, left, 0f, left + r, 0f)
            path.lineTo(right - r, 0f)
            corner(right - r, 0f, right, 0f, right, r)
            path.lineTo(right, top - fillet)
            corner(right, top - fillet, right, top, right + fillet, top)
        }
        path.lineTo(size.width - radius, top)
        corner(size.width - radius, top, size.width, top, size.width, top + radius)
        path.lineTo(size.width, size.height - radius)
        corner(size.width, size.height - radius, size.width, size.height, size.width - radius, size.height)
        path.lineTo(radius, size.height)
        corner(radius, size.height, 0f, size.height, 0f, size.height - radius)
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        other is PanelWithTabShape && other.base == base && other.tabWidth == tabWidth && other.tabHeight == tabHeight && other.tabRadius == tabRadius

    override fun hashCode(): Int =
        ((base.hashCode() * 31 + tabWidth.hashCode()) * 31 + tabHeight.hashCode()) * 31 + tabRadius.hashCode()
}

internal fun hideOffset(at: Offset, min: Offset, panel: Size, gap: Float): Offset = when (nearestEdge(at, min)) {
    PanelEdge.Right -> Offset(-at.x + panel.width + gap, 0f)
    PanelEdge.Left -> Offset(-(at.x - min.x + panel.width + gap), 0f)
    PanelEdge.Bottom -> Offset(0f, -at.y + panel.height + gap)
    PanelEdge.Top -> Offset(0f, -(at.y - min.y + panel.height + gap))
}

internal fun previewScaleRange(base: Size, area: Size): ClosedFloatingPointRange<Float> {
    val max = minOf(PREVIEW_MAX_SCALE, area.width / base.width, area.height / base.height)
    return minOf(PREVIEW_MIN_SCALE, max)..max
}

internal fun resizedScale(
    from: Float,
    delta: Offset,
    right: Boolean,
    bottom: Boolean,
    base: Size,
    range: ClosedFloatingPointRange<Float>
): Float {
    val dx = if (right) delta.x else -delta.x
    val dy = if (bottom) delta.y else -delta.y
    return (from + (dx / base.width + dy / base.height) / 2f).coerceIn(range.start, range.endInclusive)
}

internal fun nearestEdge(at: Offset, min: Offset): PanelEdge {
    val toRight = -at.x
    val toLeft = at.x - min.x
    val toBottom = -at.y
    val toTop = at.y - min.y
    return if (minOf(toRight, toLeft) <= minOf(toBottom, toTop)) {
        if (toRight <= toLeft) PanelEdge.Right else PanelEdge.Left
    } else {
        if (toBottom <= toTop) PanelEdge.Bottom else PanelEdge.Top
    }
}

private fun snapToEdge(value: Float, min: Float, distance: Float): Float = when {
    value > -distance -> 0f
    value < min + distance -> min
    else -> value
}

internal fun snapToNearestEdge(at: Offset, min: Offset, cornerDistance: Float): Offset = when (nearestEdge(at, min)) {
    PanelEdge.Right -> Offset(0f, snapToEdge(at.y, min.y, cornerDistance))
    PanelEdge.Left -> Offset(min.x, snapToEdge(at.y, min.y, cornerDistance))
    PanelEdge.Bottom -> Offset(snapToEdge(at.x, min.x, cornerDistance), 0f)
    PanelEdge.Top -> Offset(snapToEdge(at.x, min.x, cornerDistance), min.y)
}
