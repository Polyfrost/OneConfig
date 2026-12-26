package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.focusRing
import org.polyfrost.oneconfig.api.ui.v1.a11y.isKeyboardMode
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.design.ui.components.ControlRow as KitControlRow
import org.polyfrost.design.ui.components.ToggleRow as KitToggleRow
import org.polyfrost.design.ui.components.ToggleRowDefaults as KitToggleRowDefaults

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(iconName: String, tooltip: String?, modifier: Modifier, onClick: () -> Unit) {
    LegacyIconButton(iconName, tooltip, TooltipPlacement.BelowStart, onClick, null, OneConfigTheme.current.textColor, null, modifier = modifier)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(
    iconName: String,
    tooltip: String?,
    label: String?,
    modifier: Modifier,
    background: Color?,
    tint: Color,
    placement: TooltipPlacement,
    onClick: () -> Unit,
) {
    LegacyIconButton(iconName, tooltip, placement, onClick, label, tint, background, modifier = modifier)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(
    tooltip: String?,
    label: String?,
    modifier: Modifier,
    background: Color?,
    placement: TooltipPlacement,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    LegacyIconButtonFrame(tooltip, label, background, placement, onClick, modifier = modifier, glyph = glyph)
}

@Composable
private fun LegacyIconButton(
    iconName: String,
    tooltip: String?,
    placement: TooltipPlacement,
    onClick: () -> Unit,
    label: String?,
    tint: Color,
    background: Color?,
    modifier: Modifier = Modifier,
) {
    LegacyIconButtonFrame(tooltip, label, background, placement, onClick, modifier = modifier) {
        Icon(iconName, null, Modifier.size(16.dp), tint)
    }
}

@Composable
private fun LegacyIconButtonFrame(
    tooltip: String?,
    label: String?,
    background: Color?,
    placement: TooltipPlacement,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: @Composable () -> Unit,
) {
    val theme = OneConfigTheme.current
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val keyboard = isKeyboardMode()
    val fill by animateColorAsState(background ?: Color.Transparent)
    val hairline by animateColorAsState(theme.borderColor.copy(alpha = if (hovered) theme.borderColor.alpha else 0f))
    val shape = theme.buttonShape
    Box(
        modifier = modifier
            .size(LEGACY_ICON_BUTTON_SIZE)
            .focusRing(shape)
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, hairline, shape)
            .hoverable(source)
            .onFocusChanged { focused = it.isFocused }
            .oneConfigClickable(label ?: tooltip, onClick, shape = shape, indication = false, interactionSource = source, focusRing = false),
        contentAlignment = Alignment.Center,
    ) {
        glyph()
        if (tooltip != null && (hovered || focused && keyboard)) TooltipPopup(tooltip, Modifier, placement)
    }
}
