@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.MoreButton as KitMoreButton
import org.polyfrost.design.ui.components.MoreButtonDefaults as KitMoreButtonDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MoreButtonDefaults. This will be removed in a later release.", ReplaceWith("MoreButtonDefaults", "org.polyfrost.design.ui.components.MoreButtonDefaults"))
@ExperimentalOneConfigUiApi
public object MoreButtonDefaults {
    public val contentDescription: String
        @Composable get() = KitMoreButtonDefaults.contentDescription
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MoreButton. This will be removed in a later release.", ReplaceWith("MoreButton(entries = entries, modifier = modifier, contentDescription = contentDescription, style = style, size = size, selectedWhenOpen = selectedWhenOpen, sound = sound, popupSounds = popupSounds, tooltip = tooltip, menuSound = menuSound)", "org.polyfrost.design.ui.components.MoreButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun MoreButton(
    entries: List<MenuEntry>,
    modifier: Modifier = Modifier,
    contentDescription: String = MoreButtonDefaults.contentDescription,
    style: IconButtonStyle = IconButtonStyle.Ghost,
    size: ControlSize = ControlSize.Compact,
    selectedWhenOpen: Boolean = false,
    sound: UiSound? = UiSound.Click,
    popupSounds: Boolean = LocalPopupSounds.current,
    tooltip: String? = contentDescription,
    menuSound: UiSound? = UiSound.Click,
) {
    KitMoreButton(entries = entries.map { it.toKit() }, modifier = modifier, contentDescription = contentDescription, style = style.toKit(), size = size.toKit(), selectedWhenOpen = selectedWhenOpen, sound = sound?.toKit(), popupSounds = popupSounds, tooltip = tooltip, menuSound = menuSound?.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MoreButton. This will be removed in a later release.", ReplaceWith("MoreButton(entries = entries, expanded = expanded, onExpandedChange = onExpandedChange, modifier = modifier, contentDescription = contentDescription, style = style, size = size, selectedWhenOpen = selectedWhenOpen, sound = sound, popupSounds = popupSounds, tooltip = tooltip, menuSound = menuSound)", "org.polyfrost.design.ui.components.MoreButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun MoreButton(
    entries: List<MenuEntry>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = MoreButtonDefaults.contentDescription,
    style: IconButtonStyle = IconButtonStyle.Ghost,
    size: ControlSize = ControlSize.Compact,
    selectedWhenOpen: Boolean = false,
    sound: UiSound? = UiSound.Click,
    popupSounds: Boolean = LocalPopupSounds.current,
    tooltip: String? = contentDescription,
    menuSound: UiSound? = UiSound.Click,
) {
    KitMoreButton(entries = entries.map { it.toKit() }, expanded = expanded, onExpandedChange = onExpandedChange, modifier = modifier, contentDescription = contentDescription, style = style.toKit(), size = size.toKit(), selectedWhenOpen = selectedWhenOpen, sound = sound?.toKit(), popupSounds = popupSounds, tooltip = tooltip, menuSound = menuSound?.toKit())
}
