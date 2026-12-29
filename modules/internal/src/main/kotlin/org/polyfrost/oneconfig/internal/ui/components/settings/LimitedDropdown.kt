@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.a11y.A11y
import org.polyfrost.design.ui.a11y.A11yRole
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.ButtonDefaults
import org.polyfrost.design.ui.components.ControlDefaults
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.DropdownMenu
import org.polyfrost.design.ui.components.FieldDefaults
import org.polyfrost.design.ui.components.FieldState
import org.polyfrost.design.ui.components.MenuAction
import org.polyfrost.design.ui.components.SelectDefaults
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.components.fieldFrame
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated

private const val OPEN_TINT_ALPHA = 0.2f

/**
 * A [Dropdown] that grays out the options [unavailable] gives a reason for, and shows it when hovering them
 *
 * The design library's Select has no disabled options, so this puts its menu under a field that looks the same
 */
@Composable
internal fun LimitedDropdown(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    unavailable: (Int) -> String?,
    width: Dp,
    mixed: Boolean = false,
) {
    val theme = LocalTheme.current
    var open by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val source = rememberInteractionSource()
    val hovered by source.collectIsHoveredAsState()
    val fill = FieldDefaults.fill
    val color by Motion.animateColorAsState(
        when {
            mixed -> theme.mutedText
            hovered || open -> theme.textColor
            else -> theme.textColorSecondary
        },
        Motion.colorSpec(),
    )
    val chevron by Motion.animateFloatAsState(if (open) 0f else 180f)
    val label = if (mixed) "Mixed" else options[selected]
    val openState = if (open) translated("oneconfig.ui.select.expanded", "expanded") else translated("oneconfig.ui.select.collapsed", "collapsed")
    var spokenOpen by remember { mutableStateOf(open) }
    LaunchedEffect(open) {
        if (open == spokenOpen) return@LaunchedEffect
        spokenOpen = open
        if (!A11y.keyboardMode) A11y.announce(openState)
    }
    Box(Modifier.width(width), propagateMinConstraints = true) {
        Row(
            Modifier
                .focusRequester(focus)
                .onKeyEvent { event ->
                    val opens = !open && event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown
                    if (opens) open = true
                    opens
                }
                .heightIn(min = OptionControlHeight)
                .fieldFrame(
                    FieldState.of(hovered = false, focused = open),
                    if (open) Accent.copy(alpha = OPEN_TINT_ALPHA).compositeOver(fill) else fill,
                    FieldDefaults.shape,
                    hoverPull = true,
                )
                .control("$label, $openState", { open = !open }, role = A11yRole.Option, shape = FieldDefaults.shape, interactionSource = source, recipe = ControlDefaults.PressOnly)
                .padding(horizontal = SelectDefaults.horizontalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                Modifier.weight(1f, fill = false).padding(end = ButtonDefaults.contentSpacing),
                color = color,
                fontSize = ButtonDefaults.fontSize(ControlSize.Regular),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon("up", color = color, modifier = Modifier.size(ControlDefaults.metrics(ControlSize.Regular).iconSize).graphicsLayer { rotationZ = chevron })
        }
        val entries = options.mapIndexed { index, option ->
            val reason = unavailable(index)
            MenuAction(option, { onSelect(index) }, enabled = reason == null, disabledReason = reason, checked = !mixed && index == selected)
        }
        DropdownMenu(
            open,
            {
                open = false
                // keeps a controller or the keyboard on this option
                runCatching { focus.requestFocus() }
            },
            entries,
            matchAnchorWidth = true,
        )
    }
}
