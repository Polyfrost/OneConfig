@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.ScrollContainer as KitScrollContainer
import org.polyfrost.design.ui.components.Scrollbar as KitScrollbar
import org.polyfrost.design.ui.components.fadingEdgesMask as kitFadingEdgesMask
import org.polyfrost.design.ui.components.smoothWheelScroll as kitSmoothWheelScroll
import org.polyfrost.design.ui.components.themedScrollbarStyle as kitThemedScrollbarStyle

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.smoothWheelScroll. This will be removed in a later release.", ReplaceWith("this.smoothWheelScroll(state = state, orientation = orientation)", "org.polyfrost.design.ui.components.smoothWheelScroll"))
@ExperimentalOneConfigUiApi
public fun Modifier.smoothWheelScroll(
    state: ScrollableState,
    orientation: Orientation = Orientation.Vertical,
): Modifier = this.kitSmoothWheelScroll(state = state, orientation = orientation)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ScrollContainer. This will be removed in a later release.", ReplaceWith("ScrollContainer(state = state, modifier = modifier, orientation = orientation, scrollbar = scrollbar, fadingEdges = fadingEdges, gutter = gutter, smoothWheel = smoothWheel, content = content)", "org.polyfrost.design.ui.components.ScrollContainer"))
@ExperimentalOneConfigUiApi
@Composable
public fun ScrollContainer(
    state: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Vertical,
    scrollbar: Boolean = true,
    fadingEdges: Boolean = false,
    gutter: Dp? = null,
    smoothWheel: Boolean = true,
    content: @Composable () -> Unit,
) {
    KitScrollContainer(state = state, modifier = modifier, orientation = orientation, scrollbar = scrollbar, fadingEdges = fadingEdges, gutter = gutter, smoothWheel = smoothWheel, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ScrollContainer. This will be removed in a later release.", ReplaceWith("ScrollContainer(state = state, modifier = modifier, gutter = gutter, scrollbar = scrollbar, fadingEdges = fadingEdges, adapter = adapter, reserveGutter = reserveGutter, smoothWheel = smoothWheel, content = content)", "org.polyfrost.design.ui.components.ScrollContainer"))
@ExperimentalOneConfigUiApi
@Composable
public fun ScrollContainer(
    state: LazyListState,
    modifier: Modifier = Modifier,
    gutter: Dp? = null,
    scrollbar: Boolean = true,
    fadingEdges: Boolean = false,
    adapter: ScrollbarAdapter? = null,
    reserveGutter: Boolean = false,
    smoothWheel: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    KitScrollContainer(state = state, modifier = modifier, gutter = gutter, scrollbar = scrollbar, fadingEdges = fadingEdges, adapter = adapter, reserveGutter = reserveGutter, smoothWheel = smoothWheel, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ScrollContainer. This will be removed in a later release.", ReplaceWith("ScrollContainer(state = state, modifier = modifier, gutter = gutter, scrollbar = scrollbar, fadingEdges = fadingEdges, adapter = adapter, reserveGutter = reserveGutter, smoothWheel = smoothWheel, content = content)", "org.polyfrost.design.ui.components.ScrollContainer"))
@ExperimentalOneConfigUiApi
@Composable
public fun ScrollContainer(
    state: LazyGridState,
    modifier: Modifier = Modifier,
    gutter: Dp? = null,
    scrollbar: Boolean = true,
    fadingEdges: Boolean = false,
    adapter: ScrollbarAdapter? = null,
    reserveGutter: Boolean = false,
    smoothWheel: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    KitScrollContainer(state = state, modifier = modifier, gutter = gutter, scrollbar = scrollbar, fadingEdges = fadingEdges, adapter = adapter, reserveGutter = reserveGutter, smoothWheel = smoothWheel, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Scrollbar. This will be removed in a later release.", ReplaceWith("Scrollbar(state = state, modifier = modifier)", "org.polyfrost.design.ui.components.Scrollbar"))
@ExperimentalOneConfigUiApi
@Composable
public fun Scrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    KitScrollbar(state = state, modifier = modifier)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Scrollbar. This will be removed in a later release.", ReplaceWith("Scrollbar(state = state, modifier = modifier)", "org.polyfrost.design.ui.components.Scrollbar"))
@ExperimentalOneConfigUiApi
@Composable
public fun Scrollbar(
    state: LazyGridState,
    modifier: Modifier = Modifier,
) {
    KitScrollbar(state = state, modifier = modifier)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.fadingEdgesMask. This will be removed in a later release.", ReplaceWith("this.fadingEdgesMask(state = state, length = length)", "org.polyfrost.design.ui.components.fadingEdgesMask"))
@ExperimentalOneConfigUiApi
public fun Modifier.fadingEdgesMask(
    state: ScrollableState,
    length: Dp = 24.dp,
): Modifier = this.kitFadingEdgesMask(state = state, length = length)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.themedScrollbarStyle. This will be removed in a later release.", ReplaceWith("themedScrollbarStyle()", "org.polyfrost.design.ui.components.themedScrollbarStyle"))
@ExperimentalOneConfigUiApi
@Composable
public fun themedScrollbarStyle(): ScrollbarStyle = kitThemedScrollbarStyle()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.themedScrollbarStyle. This will be removed in a later release.", ReplaceWith("themedScrollbarStyle(color = color, shape = shape, thickness = thickness, minimalHeight = minimalHeight, hoverDurationMillis = hoverDurationMillis)", "org.polyfrost.design.ui.components.themedScrollbarStyle"))
@ExperimentalOneConfigUiApi
public fun themedScrollbarStyle(
    color: Color,
    shape: Shape,
    thickness: Dp = ScrollbarThickness,
    minimalHeight: Dp = ScrollbarMinimalHeight,
    hoverDurationMillis: Int = SCROLLBAR_HOVER_MILLIS,
): ScrollbarStyle = kitThemedScrollbarStyle(color = color, shape = shape, thickness = thickness, minimalHeight = minimalHeight, hoverDurationMillis = hoverDurationMillis)

private const val SCROLLBAR_HOVER_MILLIS = 300

private val ScrollbarThickness = 8.dp

private val ScrollbarMinimalHeight = 24.dp

private val MaskOpaque = Color.Black

internal fun Modifier.fadingEdgesMask(state: ScrollableState, length: Dp, orientation: Orientation?): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val vertical = (orientation ?: orientationOf(state)) == Orientation.Vertical
            val extent = if (vertical) size.height else size.width
            val edge = length.toPx().coerceAtMost(extent / 2f)
            if (edge <= 0f) return@drawWithContent
            val start = (backwardDistance(state) / edge).coerceIn(0f, 1f)
            val end = (forwardDistance(state, vertical) / edge).coerceIn(0f, 1f)
            if (start == 0f && end == 0f) return@drawWithContent
            val stops = arrayOf(
                0f to MaskOpaque.copy(alpha = 1f - start),
                edge / extent to MaskOpaque,
                1f - edge / extent to MaskOpaque,
                1f to MaskOpaque.copy(alpha = 1f - end),
            )
            val brush = if (vertical) Brush.verticalGradient(*stops) else Brush.horizontalGradient(*stops)
            drawRect(brush, blendMode = BlendMode.DstIn)
        }

private fun orientationOf(state: ScrollableState): Orientation = when (state) {
    is LazyListState -> state.layoutInfo.orientation
    is LazyGridState -> state.layoutInfo.orientation
    else -> Orientation.Vertical
}

private fun backwardDistance(state: ScrollableState): Float {
    if (!state.canScrollBackward) return 0f
    return when (state) {
        is ScrollState -> state.value.toFloat()
        is LazyListState -> if (state.firstVisibleItemIndex > 0) Float.POSITIVE_INFINITY else state.firstVisibleItemScrollOffset.toFloat()
        is LazyGridState -> if (state.firstVisibleItemIndex > 0) Float.POSITIVE_INFINITY else state.firstVisibleItemScrollOffset.toFloat()
        else -> Float.POSITIVE_INFINITY
    }
}

private fun forwardDistance(state: ScrollableState, vertical: Boolean): Float {
    if (!state.canScrollForward) return 0f
    return when (state) {
        is ScrollState -> (state.maxValue - state.value).toFloat()
        is LazyListState -> {
            val info = state.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            if (last == null || last.index < info.totalItemsCount - 1) {
                Float.POSITIVE_INFINITY
            } else {
                (last.offset + last.size + info.afterContentPadding - info.viewportEndOffset).toFloat()
            }
        }
        is LazyGridState -> {
            val info = state.layoutInfo
            val items = info.visibleItemsInfo
            if (items.isEmpty() || items.maxOf { it.index } < info.totalItemsCount - 1) {
                Float.POSITIVE_INFINITY
            } else {
                val end = items.maxOf { if (vertical) it.offset.y + it.size.height else it.offset.x + it.size.width }
                (end + info.afterContentPadding - info.viewportEndOffset).toFloat()
            }
        }
        else -> Float.POSITIVE_INFINITY
    }
}
