@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.GridReorderState as KitGridReorderState
import org.polyfrost.design.ui.components.rememberGridReorderState as kitRememberGridReorderState
import org.polyfrost.design.ui.components.reorderAutoScroll as kitReorderAutoScroll
import org.polyfrost.design.ui.components.reorderContainer as kitReorderContainer
import org.polyfrost.design.ui.components.reorderOverlay as kitReorderOverlay
import org.polyfrost.design.ui.components.reorderableItem as kitReorderableItem

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.GridReorderState. This will be removed in a later release.", ReplaceWith("GridReorderState", "org.polyfrost.design.ui.components.GridReorderState"))
@ExperimentalOneConfigUiApi
public class GridReorderState private constructor(
    internal val kit: KitGridReorderState,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitGridReorderState) : this(kit, Unit)

    public val draggingKey: Any?
        get() = kit.draggingKey

    public val overlayKey: Any?
        get() = kit.overlayKey

    public val isDragging: Boolean
         get() = kit.isDragging

    public fun cancel() {
        kit.cancel()
    }

    public fun moveBy(
        key: Any,
        delta: Int,
    ): Boolean = kit.moveBy(key = key, delta = delta)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberGridReorderState. This will be removed in a later release.", ReplaceWith("rememberGridReorderState(lazyState = lazyState, onMove = onMove, onDragEnd = onDragEnd, dropRange = dropRange, onClick = onClick, crossAxisPadding = crossAxisPadding, axisLock = axisLock, lift = lift, sound = sound, maxScrollSpeed = maxScrollSpeed, keyboardReorder = keyboardReorder)", "org.polyfrost.design.ui.components.rememberGridReorderState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberGridReorderState(
    lazyState: LazyGridState,
    onMove: (from: Int, to: Int) -> Unit,
    onDragEnd: () -> Unit = {},
    dropRange: (index: Int) -> IntRange? = { null },
    onClick: (key: Any) -> Unit = {},
    crossAxisPadding: Dp = 0.dp,
    axisLock: Boolean = false,
    lift: Boolean = true,
    sound: UiSound? = UiSound.SliderTick,
    maxScrollSpeed: Dp = DefaultAutoScrollMaxSpeed,
    keyboardReorder: Boolean = true,
): GridReorderState = kitRememberGridReorderState(lazyState = lazyState, onMove = onMove, onDragEnd = onDragEnd, dropRange = dropRange, onClick = onClick, crossAxisPadding = crossAxisPadding, axisLock = axisLock, lift = lift, sound = sound?.toKit(), maxScrollSpeed = maxScrollSpeed, keyboardReorder = keyboardReorder).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberGridReorderState. This will be removed in a later release.", ReplaceWith("rememberGridReorderState(lazyState = lazyState, onMove = onMove, onDragEnd = onDragEnd, dropRange = dropRange, onClick = onClick, crossAxisPadding = crossAxisPadding, axisLock = axisLock, lift = lift, sound = sound, maxScrollSpeed = maxScrollSpeed, keyboardReorder = keyboardReorder)", "org.polyfrost.design.ui.components.rememberGridReorderState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberGridReorderState(
    lazyState: LazyListState,
    onMove: (from: Int, to: Int) -> Unit,
    onDragEnd: () -> Unit = {},
    dropRange: (index: Int) -> IntRange? = { null },
    onClick: (key: Any) -> Unit = {},
    crossAxisPadding: Dp = 0.dp,
    axisLock: Boolean = false,
    lift: Boolean = true,
    sound: UiSound? = UiSound.SliderTick,
    maxScrollSpeed: Dp = DefaultAutoScrollMaxSpeed,
    keyboardReorder: Boolean = true,
): GridReorderState = kitRememberGridReorderState(lazyState = lazyState, onMove = onMove, onDragEnd = onDragEnd, dropRange = dropRange, onClick = onClick, crossAxisPadding = crossAxisPadding, axisLock = axisLock, lift = lift, sound = sound?.toKit(), maxScrollSpeed = maxScrollSpeed, keyboardReorder = keyboardReorder).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.reorderContainer. This will be removed in a later release.", ReplaceWith("this.reorderContainer(state = state)", "org.polyfrost.design.ui.components.reorderContainer"))
@ExperimentalOneConfigUiApi
public fun Modifier.reorderContainer(
    state: GridReorderState,
): Modifier = this.kitReorderContainer(state = state.toKit())

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.reorderableItem. This will be removed in a later release.", ReplaceWith("this.reorderableItem(state = state, key = key, index = index, enabled = enabled)", "org.polyfrost.design.ui.components.reorderableItem"))
@ExperimentalOneConfigUiApi
public fun Modifier.reorderableItem(
    state: GridReorderState,
    key: Any,
    index: Int,
    enabled: Boolean = true,
): Modifier = this.kitReorderableItem(state = state.toKit(), key = key, index = index, enabled = enabled)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.reorderOverlay. This will be removed in a later release.", ReplaceWith("this.reorderOverlay(state = state)", "org.polyfrost.design.ui.components.reorderOverlay"))
@ExperimentalOneConfigUiApi
public fun Modifier.reorderOverlay(
    state: GridReorderState,
): Modifier = this.kitReorderOverlay(state = state.toKit())

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.reorderAutoScroll. This will be removed in a later release.", ReplaceWith("this.reorderAutoScroll(state = state)", "org.polyfrost.design.ui.components.reorderAutoScroll"))
@ExperimentalOneConfigUiApi
public fun Modifier.reorderAutoScroll(
    state: GridReorderState,
): Modifier = this.kitReorderAutoScroll(state = state.toKit())

private val DefaultAutoScrollMaxSpeed = 3200.dp
