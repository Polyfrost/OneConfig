@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.ArrowKey as KitArrowKey
import org.polyfrost.design.ui.components.ArrowKeys as KitArrowKeys
import org.polyfrost.design.ui.components.KeyCap as KitKeyCap
import org.polyfrost.design.ui.components.MouseGlyph as KitMouseGlyph

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ArrowDirection. This will be removed in a later release.", ReplaceWith("ArrowDirection", "org.polyfrost.design.ui.components.ArrowDirection"))
@ExperimentalOneConfigUiApi
public enum class ArrowDirection {
    Left,
    Up,
    Down,
    Right;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MouseGesture. This will be removed in a later release.", ReplaceWith("MouseGesture", "org.polyfrost.design.ui.components.MouseGesture"))
@ExperimentalOneConfigUiApi
public enum class MouseGesture {
    Click,
    Drag,
    Hover;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.KeyCap. This will be removed in a later release.", ReplaceWith("KeyCap(modifier = modifier, width = width, height = height, tint = tint, content = content)", "org.polyfrost.design.ui.components.KeyCap"))
@Composable
@ExperimentalOneConfigUiApi
public fun KeyCap(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp? = null,
    tint: Color? = null,
    content: @Composable () -> Unit,
) {
    KitKeyCap(modifier = modifier, width = width, height = height, tint = tint, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.KeyCap. This will be removed in a later release.", ReplaceWith("KeyCap(label = label, modifier = modifier, width = width, height = height, tint = tint)", "org.polyfrost.design.ui.components.KeyCap"))
@Composable
@ExperimentalOneConfigUiApi
public fun KeyCap(
    label: String,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp? = null,
    tint: Color? = null,
) {
    KitKeyCap(label = label, modifier = modifier, width = width, height = height, tint = tint)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ArrowKey. This will be removed in a later release.", ReplaceWith("ArrowKey(direction = direction, modifier = modifier, size = size, tint = tint)", "org.polyfrost.design.ui.components.ArrowKey"))
@Composable
@ExperimentalOneConfigUiApi
public fun ArrowKey(
    direction: ArrowDirection,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    tint: Color? = null,
) {
    KitArrowKey(direction = direction.toKit(), modifier = modifier, size = size, tint = tint)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ArrowKeys. This will be removed in a later release.", ReplaceWith("ArrowKeys(modifier = modifier)", "org.polyfrost.design.ui.components.ArrowKeys"))
@Composable
@ExperimentalOneConfigUiApi
public fun ArrowKeys(
    modifier: Modifier = Modifier,
) {
    KitArrowKeys(modifier = modifier)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MouseGlyph. This will be removed in a later release.", ReplaceWith("MouseGlyph(gesture = gesture, modifier = modifier)", "org.polyfrost.design.ui.components.MouseGlyph"))
@Composable
@ExperimentalOneConfigUiApi
public fun MouseGlyph(
    gesture: MouseGesture,
    modifier: Modifier = Modifier,
) {
    KitMouseGlyph(gesture = gesture.toKit(), modifier = modifier)
}
