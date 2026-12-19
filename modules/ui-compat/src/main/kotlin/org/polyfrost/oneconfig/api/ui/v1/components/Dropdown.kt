@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.DropdownMenu as KitDropdownMenu

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.DropdownMenu. This will be removed in a later release.", ReplaceWith("DropdownMenu(expanded = expanded, onDismiss = onDismiss, entries = entries, modifier = modifier, placement = placement, matchAnchorWidth = matchAnchorWidth, maxHeight = maxHeight, gap = gap, flip = flip, tabNavigation = tabNavigation, sound = sound, popupSounds = popupSounds)", "org.polyfrost.design.ui.components.DropdownMenu"))
@ExperimentalOneConfigUiApi
@Composable
public fun DropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    entries: List<MenuEntry>,
    modifier: Modifier = Modifier,
    placement: Placement = Placement.BelowStart,
    matchAnchorWidth: Boolean = false,
    maxHeight: Dp = popupMaxHeight(),
    gap: Dp = MenuDefaults.anchorGap,
    flip: Boolean = true,
    tabNavigation: Boolean = false,
    sound: UiSound? = UiSound.Click,
    popupSounds: Boolean = LocalPopupSounds.current,
) {
    KitDropdownMenu(expanded = expanded, onDismiss = onDismiss, entries = entries.map { it.toKit() }, modifier = modifier, placement = placement.toKit(), matchAnchorWidth = matchAnchorWidth, maxHeight = maxHeight, gap = gap, flip = flip, tabNavigation = tabNavigation, sound = sound?.toKit(), popupSounds = popupSounds)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.DropdownMenu. This will be removed in a later release.", ReplaceWith("DropdownMenu(expanded = expanded, onDismiss = onDismiss, modifier = modifier, placement = placement, matchAnchorWidth = matchAnchorWidth, gap = gap, flip = flip, tabNavigation = tabNavigation, sound = sound, popupSounds = popupSounds, content = content)", "org.polyfrost.design.ui.components.DropdownMenu"))
@ExperimentalOneConfigUiApi
@Composable
public fun DropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    placement: Placement = Placement.BelowStart,
    matchAnchorWidth: Boolean = false,
    gap: Dp = MenuDefaults.anchorGap,
    flip: Boolean = true,
    tabNavigation: Boolean = false,
    sound: UiSound? = UiSound.Click,
    popupSounds: Boolean = LocalPopupSounds.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitDropdownMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        modifier = modifier,
        placement = placement.toKit(),
        matchAnchorWidth = matchAnchorWidth,
        gap = gap,
        flip = flip,
        tabNavigation = tabNavigation,
        sound = sound?.toKit(),
        popupSounds = popupSounds,
    ) {
        CompositionLocalProvider(LocalMenuSound provides sound, LocalPopupSounds provides popupSounds) {
            content()
        }
    }
}
