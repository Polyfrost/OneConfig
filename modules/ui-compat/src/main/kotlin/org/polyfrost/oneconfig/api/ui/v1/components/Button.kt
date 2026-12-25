@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.Motion
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(iconName: String, modifier: Modifier, onClick: () -> Unit) {
    BareIconButton(iconName, OneConfigTheme.current.textColor.copy(alpha = 0.7f), OneConfigTheme.current.textColor, true, false, onClick, modifier = modifier)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(iconName: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val textColor = OneConfigTheme.current.textColor
    BareIconButton(iconName, textColor.copy(alpha = 0.7f), textColor, enabled, false, onClick, modifier = modifier)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(
    iconName: String,
    modifier: Modifier,
    foreground: Color,
    hoveredForeground: Color,
    enabled: Boolean,
    hoverBorder: Boolean,
    onClick: () -> Unit,
) {
    BareIconButton(iconName, foreground, hoveredForeground, enabled, hoverBorder, onClick, modifier = modifier)
}

private const val BARE_DISABLED_ALPHA = 0.35f

@Composable
private fun BareIconButton(
    iconName: String,
    foreground: Color,
    hoveredForeground: Color,
    enabled: Boolean,
    hoverBorder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = OneConfigTheme.current
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val tint by Motion.animateColorAsState(
        when {
            !enabled -> theme.textColorSecondary.copy(alpha = BARE_DISABLED_ALPHA)
            hovered -> hoveredForeground
            else -> foreground
        },
        label = "bareIconTint",
    )
    val outline by Motion.animateColorAsState(
        if (hoverBorder && enabled && hovered) theme.borderColor else theme.borderColor.copy(alpha = 0f),
        label = "bareIconBorder",
    )
    val shape = theme.buttonShape
    Icon(
        iconName,
        null,
        Modifier
            .oneConfigClickable(null, onClick, enabled = enabled, shape = shape, indication = false, interactionSource = source)
            .then(modifier)
            .then(if (hoverBorder) Modifier.border(1.dp, outline, shape).padding(4.dp) else Modifier),
        tint,
    )
}
