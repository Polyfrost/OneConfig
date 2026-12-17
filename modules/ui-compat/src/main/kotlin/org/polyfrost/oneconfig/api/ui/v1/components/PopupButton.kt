@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalVersionOverloading::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.AnchoredPopupButton as KitAnchoredPopupButton
import org.polyfrost.design.ui.components.ProvidePopupSounds as KitProvidePopupSounds

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.AnchoredPopupButton. This will be removed in a later release.", ReplaceWith("AnchoredPopupButton(icon = icon, contentDescription = contentDescription, modifier = modifier, placement = placement, gap = gap, enabled = enabled, style = style, size = size, interactionSource = interactionSource, selectedWhenOpen = selectedWhenOpen, tooltip = tooltip, tooltipPlacement = tooltipPlacement, sound = sound, popupSounds = popupSounds, content = content)", "org.polyfrost.design.ui.components.AnchoredPopupButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun AnchoredPopupButton(
    icon: String,
    contentDescription: String,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    @IntroducedAt("1.8.0") placement: Placement = Placement.BelowEnd,
    @IntroducedAt("1.8.0") gap: Dp = POPUP_GAP,
    @IntroducedAt("1.8.0") enabled: Boolean = true,
    @IntroducedAt("1.8.0") style: IconButtonStyle = IconButtonStyle.Ghost,
    @IntroducedAt("1.8.0") size: ControlSize = ControlSize.Regular,
    @IntroducedAt("1.8.0") interactionSource: MutableInteractionSource? = null,
    @IntroducedAt("1.8.0") selectedWhenOpen: Boolean = false,
    @IntroducedAt("1.8.0") tooltip: String? = contentDescription,
    @IntroducedAt("1.8.0") tooltipPlacement: TooltipPlacement = TooltipPlacement.BelowCenter,
    @IntroducedAt("1.8.0") sound: UiSound? = UiSound.Click,
    @IntroducedAt("1.8.0") popupSounds: Boolean = LocalPopupSounds.current,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    KitAnchoredPopupButton(icon = icon, contentDescription = contentDescription, modifier = modifier, placement = placement.toKit(), gap = gap, enabled = enabled, style = style.toKit(), size = size.toKit(), interactionSource = interactionSource, selectedWhenOpen = selectedWhenOpen, tooltip = tooltip, tooltipPlacement = tooltipPlacement.toKit(), sound = sound?.toKit(), popupSounds = popupSounds, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.AnchoredPopupButton. This will be removed in a later release.", ReplaceWith("AnchoredPopupButton(painter = painter, contentDescription = contentDescription, modifier = modifier, placement = placement, gap = gap, enabled = enabled, style = style, size = size, interactionSource = interactionSource, selectedWhenOpen = selectedWhenOpen, tooltip = tooltip, tooltipPlacement = tooltipPlacement, sound = sound, popupSounds = popupSounds, content = content)", "org.polyfrost.design.ui.components.AnchoredPopupButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun AnchoredPopupButton(
    painter: Painter,
    contentDescription: String,
    modifier: Modifier = Modifier,
    placement: Placement = Placement.BelowEnd,
    gap: Dp = POPUP_GAP,
    enabled: Boolean = true,
    style: IconButtonStyle = IconButtonStyle.Ghost,
    size: ControlSize = ControlSize.Regular,
    interactionSource: MutableInteractionSource? = null,
    selectedWhenOpen: Boolean = false,
    tooltip: String? = contentDescription,
    tooltipPlacement: TooltipPlacement = TooltipPlacement.BelowCenter,
    sound: UiSound? = UiSound.Click,
    popupSounds: Boolean = LocalPopupSounds.current,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    KitAnchoredPopupButton(painter = painter, contentDescription = contentDescription, modifier = modifier, placement = placement.toKit(), gap = gap, enabled = enabled, style = style.toKit(), size = size.toKit(), interactionSource = interactionSource, selectedWhenOpen = selectedWhenOpen, tooltip = tooltip, tooltipPlacement = tooltipPlacement.toKit(), sound = sound?.toKit(), popupSounds = popupSounds, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.AnchoredPopupButton. This will be removed in a later release.", ReplaceWith("AnchoredPopupButton(contentDescription = contentDescription, trigger = trigger, modifier = modifier, placement = placement, gap = gap, enabled = enabled, popupSounds = popupSounds, content = content)", "org.polyfrost.design.ui.components.AnchoredPopupButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun AnchoredPopupButton(
    contentDescription: String,
    trigger: @Composable (open: Boolean, toggle: () -> Unit, triggerModifier: Modifier) -> Unit,
    modifier: Modifier = Modifier,
    placement: Placement = Placement.BelowEnd,
    gap: Dp = POPUP_GAP,
    enabled: Boolean = true,
    popupSounds: Boolean = LocalPopupSounds.current,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    KitAnchoredPopupButton(contentDescription = contentDescription, trigger = trigger, modifier = modifier, placement = placement.toKit(), gap = gap, enabled = enabled, popupSounds = popupSounds, content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun AnchoredPopupButton(
    icon: String,
    tooltip: String,
    modifier: Modifier,
    alignment: Alignment.Horizontal,
    gap: Dp,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    val placement = when (alignment) {
        Alignment.Start -> Placement.BelowStart
        Alignment.CenterHorizontally -> Placement.BelowCenter
        else -> Placement.BelowEnd
    }
    AnchoredPopupButton(icon, tooltip, modifier, placement, gap, content = content)
}

private val POPUP_GAP = 6.dp

internal val LocalPopupSounds = staticCompositionLocalOf { false }

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ProvidePopupSounds. This will be removed in a later release.", ReplaceWith("ProvidePopupSounds(enabled = enabled, content = content)", "org.polyfrost.design.ui.components.ProvidePopupSounds"))
@ExperimentalOneConfigUiApi
@Composable
public fun ProvidePopupSounds(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalPopupSounds provides enabled) {
        KitProvidePopupSounds(enabled = enabled, content = content)
    }
}
