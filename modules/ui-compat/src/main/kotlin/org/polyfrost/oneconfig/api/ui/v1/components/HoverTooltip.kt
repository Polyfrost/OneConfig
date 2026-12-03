@file:OptIn(ExperimentalOneConfigUiApi::class)
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.TooltipBox as KitTooltipBox
import org.polyfrost.design.ui.components.TooltipChildHover as KitTooltipChildHover
import org.polyfrost.design.ui.components.TooltipDefaults as KitTooltipDefaults
import org.polyfrost.design.ui.components.TooltipPopup as KitTooltipPopup

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipPlacement.", ReplaceWith("TooltipPlacement", "org.polyfrost.design.ui.components.TooltipPlacement"))
@ExperimentalOneConfigUiApi
public enum class TooltipPlacement {
    AboveCenter,
    AboveStart,
    AboveEnd,
    BelowCenter,
    BelowStart,
    BelowEnd;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipDefaults.", ReplaceWith("TooltipDefaults", "org.polyfrost.design.ui.components.TooltipDefaults"))
@ExperimentalOneConfigUiApi
public object TooltipDefaults {
    public val maxWidth: Dp
        get() = KitTooltipDefaults.maxWidth

    @JvmField
    public val delayMillis: Long = KitTooltipDefaults.delayMillis

    public val descriptionMaxWidth: Dp
        get() = KitTooltipDefaults.descriptionMaxWidth

    public val placement: TooltipPlacement
        get() = KitTooltipDefaults.placement.toOld()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipPopup.", ReplaceWith("TooltipPopup(text = text, modifier = modifier, placement = placement, maxWidth = maxWidth)", "org.polyfrost.design.ui.components.TooltipPopup"))
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipPopup(
    text: String,
    modifier: Modifier = Modifier,
    placement: TooltipPlacement = TooltipDefaults.placement,
    maxWidth: Dp = TooltipDefaults.maxWidth,
) {
    KitTooltipPopup(text = text, modifier = modifier, placement = placement.toKit(), maxWidth = maxWidth)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipPopup(text: String, placement: TooltipPlacement) {
    TooltipPopup(text, Modifier, placement, TooltipDefaults.maxWidth)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipPopup(text: String, placement: TooltipPlacement, maxWidth: Dp) {
    TooltipPopup(text, Modifier, placement, maxWidth)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipBox.", ReplaceWith("TooltipBox(text = text, modifier = modifier, placement = placement, maxWidth = maxWidth, showOnFocus = showOnFocus, delayMillis = delayMillis, offset = offset, hideWhileChildHovered = hideWhileChildHovered, content = content)", "org.polyfrost.design.ui.components.TooltipBox"))
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipBox(
    text: String?,
    modifier: Modifier = Modifier,
    placement: TooltipPlacement = TooltipDefaults.placement,
    maxWidth: Dp = TooltipDefaults.maxWidth,
    showOnFocus: Boolean = true,
    delayMillis: Long = TooltipDefaults.delayMillis,
    offset: DpOffset = DpOffset.Zero,
    hideWhileChildHovered: Boolean = false,
    content: @Composable () -> Unit,
) {
    KitTooltipBox(text = text, modifier = modifier, placement = placement.toKit(), maxWidth = maxWidth, showOnFocus = showOnFocus, delayMillis = delayMillis, offset = offset, hideWhileChildHovered = hideWhileChildHovered, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipBox.", ReplaceWith("TooltipBox(text = text, modifier = modifier, placement = placement, maxWidth = maxWidth, showOnFocus = showOnFocus, delayMillis = delayMillis, offset = offset, hideWhileChildHovered = hideWhileChildHovered, content = content)", "org.polyfrost.design.ui.components.TooltipBox"))
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipBox(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    placement: TooltipPlacement = TooltipDefaults.placement,
    maxWidth: Dp = TooltipDefaults.maxWidth,
    showOnFocus: Boolean = true,
    delayMillis: Long = TooltipDefaults.delayMillis,
    offset: DpOffset = DpOffset.Zero,
    hideWhileChildHovered: Boolean = false,
    content: @Composable () -> Unit,
) {
    KitTooltipBox(text = text, modifier = modifier, placement = placement.toKit(), maxWidth = maxWidth, showOnFocus = showOnFocus, delayMillis = delayMillis, offset = offset, hideWhileChildHovered = hideWhileChildHovered, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipBox.", ReplaceWith("TooltipBox(tooltip = tooltip, modifier = modifier, placement = placement, maxWidth = maxWidth, showOnFocus = showOnFocus, delayMillis = delayMillis, offset = offset, hideWhileChildHovered = hideWhileChildHovered, content = content)", "org.polyfrost.design.ui.components.TooltipBox"))
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipBox(
    tooltip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    placement: TooltipPlacement = TooltipDefaults.placement,
    maxWidth: Dp = TooltipDefaults.maxWidth,
    showOnFocus: Boolean = true,
    delayMillis: Long = TooltipDefaults.delayMillis,
    offset: DpOffset = DpOffset.Zero,
    hideWhileChildHovered: Boolean = false,
    content: @Composable () -> Unit,
) {
    KitTooltipBox(tooltip = tooltip, modifier = modifier, placement = placement.toKit(), maxWidth = maxWidth, showOnFocus = showOnFocus, delayMillis = delayMillis, offset = offset, hideWhileChildHovered = hideWhileChildHovered, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipBox.", ReplaceWith("TooltipBox(text = text, maxWidth = maxWidth, modifier = modifier, placement = placement, delayMillis = delayMillis, content = content)", "org.polyfrost.design.ui.components.TooltipBox"))
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipBox(
    text: String?,
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    placement: TooltipPlacement = TooltipDefaults.placement,
    delayMillis: Long = TooltipDefaults.delayMillis,
    content: @Composable () -> Unit,
) {
    KitTooltipBox(text = text, maxWidth = maxWidth, modifier = modifier, placement = placement.toKit(), delayMillis = delayMillis, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TooltipChildHover.", ReplaceWith("TooltipChildHover(hovered = hovered)", "org.polyfrost.design.ui.components.TooltipChildHover"))
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipChildHover(
    hovered: Boolean,
) {
    KitTooltipChildHover(hovered = hovered)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipBox(text: String?, modifier: Modifier, content: @Composable () -> Unit) {
    TooltipBox(text, modifier, TooltipDefaults.placement, TooltipDefaults.maxWidth, true, content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TooltipBox(text: String?, modifier: Modifier, placement: TooltipPlacement, maxWidth: Dp, content: @Composable () -> Unit) {
    TooltipBox(text, modifier, placement, maxWidth, true, content = content)
}
