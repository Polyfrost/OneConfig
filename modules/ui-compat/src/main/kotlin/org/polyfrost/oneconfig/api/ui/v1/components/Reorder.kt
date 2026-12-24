@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.ReorderState as KitReorderState
import org.polyfrost.design.ui.components.rememberReorderState as kitRememberReorderState
import org.polyfrost.design.ui.components.reorderHandle as kitReorderHandle
import org.polyfrost.design.ui.components.reorderItem as kitReorderItem
import org.polyfrost.design.ui.components.withItemMoved as kitWithItemMoved

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.withItemMoved. This will be removed in a later release.", ReplaceWith("this.withItemMoved(from = from, to = to)", "org.polyfrost.design.ui.components.withItemMoved"))
@ExperimentalOneConfigUiApi
public fun <T> List<T>.withItemMoved(
    from: Int,
    to: Int,
): List<T>? = this.kitWithItemMoved(from = from, to = to)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ReorderState. This will be removed in a later release.", ReplaceWith("ReorderState", "org.polyfrost.design.ui.components.ReorderState"))
@ExperimentalOneConfigUiApi
public class ReorderState private constructor(
    internal val kit: KitReorderState,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitReorderState) : this(kit, Unit)

    public val draggingKey: Any?
        get() = kit.draggingKey

    public val isDragging: Boolean
         get() = kit.isDragging
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberReorderState. This will be removed in a later release.", ReplaceWith("rememberReorderState(onMove = onMove)", "org.polyfrost.design.ui.components.rememberReorderState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberReorderState(
    onMove: (from: Int, to: Int) -> Unit,
): ReorderState = kitRememberReorderState(onMove = onMove).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberReorderState. This will be removed in a later release.", ReplaceWith("rememberReorderState(orientation = orientation, onMove = onMove, onDragEnd = onDragEnd)", "org.polyfrost.design.ui.components.rememberReorderState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberReorderState(
    orientation: Orientation,
    onMove: (from: Int, to: Int) -> Unit,
    onDragEnd: (() -> Unit)?,
): ReorderState = kitRememberReorderState(orientation = orientation, onMove = onMove, onDragEnd = onDragEnd).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberReorderState. This will be removed in a later release.", ReplaceWith("rememberReorderState(orientation = orientation, onMove = onMove, onDragEnd = onDragEnd, sound = sound)", "org.polyfrost.design.ui.components.rememberReorderState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberReorderState(
    orientation: Orientation,
    onMove: (from: Int, to: Int) -> Unit,
    onDragEnd: (() -> Unit)?,
    sound: UiSound?,
): ReorderState = kitRememberReorderState(orientation = orientation, onMove = onMove, onDragEnd = onDragEnd, sound = sound?.toKit()).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.reorderItem. This will be removed in a later release.", ReplaceWith("this.reorderItem(state = state, key = key, index = index)", "org.polyfrost.design.ui.components.reorderItem"))
@ExperimentalOneConfigUiApi
public fun Modifier.reorderItem(
    state: ReorderState,
    key: Any,
    index: Int,
): Modifier = this.kitReorderItem(state = state.toKit(), key = key, index = index)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.reorderItem. This will be removed in a later release.", ReplaceWith("this.reorderItem(state = state, key = key, index = index, enabled = enabled)", "org.polyfrost.design.ui.components.reorderItem"))
@ExperimentalOneConfigUiApi
public fun Modifier.reorderItem(
    state: ReorderState,
    key: Any,
    index: Int,
    enabled: Boolean,
): Modifier = this.kitReorderItem(state = state.toKit(), key = key, index = index, enabled = enabled)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.reorderHandle. This will be removed in a later release.", ReplaceWith("this.reorderHandle(state = state, key = key, enabled = enabled)", "org.polyfrost.design.ui.components.reorderHandle"))
@ExperimentalOneConfigUiApi
public fun Modifier.reorderHandle(
    state: ReorderState,
    key: Any,
    enabled: Boolean = true,
): Modifier = this.kitReorderHandle(state = state.toKit(), key = key, enabled = enabled)
