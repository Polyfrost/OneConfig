@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.IconButton as KitIconButton
import org.polyfrost.design.ui.components.IconButtonDefaults as KitIconButtonDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.IconButtonStyle. This will be removed in a later release.", ReplaceWith("IconButtonStyle", "org.polyfrost.design.ui.components.IconButtonStyle"))
@ExperimentalOneConfigUiApi
public enum class IconButtonStyle {
    Ghost,
    Framed,
    Filled,
    Overlay,
    Hairline,
    Glass;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.IconButton. This will be removed in a later release.", ReplaceWith("IconButton(icon = icon, contentDescription = contentDescription, onClick = onClick, modifier = modifier, enabled = enabled, style = style, size = size, selected = selected, danger = danger, tooltip = tooltip, tooltipPlacement = tooltipPlacement, tint = tint, interactionSource = interactionSource, shape = shape, restTint = restTint, active = active, frameSize = frameSize, iconSize = iconSize, sound = sound, glass = glass, focusRing = focusRing, dangerColor = dangerColor)", "org.polyfrost.design.ui.components.IconButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(
    icon: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: IconButtonStyle = IconButtonStyle.Ghost,
    size: ControlSize = ControlSize.Regular,
    selected: Boolean = false,
    danger: Boolean = false,
    tooltip: String? = contentDescription,
    tooltipPlacement: TooltipPlacement = TooltipPlacement.BelowCenter,
    tint: Color = Color.Unspecified,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = IconButtonDefaults.shape(style),
    restTint: Color = Color.Unspecified,
    active: Boolean = false,
    frameSize: Dp = Dp.Unspecified,
    iconSize: Dp = Dp.Unspecified,
    sound: UiSound? = UiSound.Click,
    glass: Boolean = true,
    focusRing: Boolean = true,
    dangerColor: Color = Color.Unspecified,
) {
    KitIconButton(icon = icon, contentDescription = contentDescription, onClick = onClick, modifier = modifier, enabled = enabled, style = style.toKit(), size = size.toKit(), selected = selected, danger = danger, tooltip = tooltip, tooltipPlacement = tooltipPlacement.toKit(), tint = tint, interactionSource = interactionSource, shape = shape, restTint = restTint, active = active, frameSize = frameSize, iconSize = iconSize, sound = sound?.toKit(), glass = glass, focusRing = focusRing, dangerColor = dangerColor)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.IconButton. This will be removed in a later release.", ReplaceWith("IconButton(painter = painter, contentDescription = contentDescription, onClick = onClick, modifier = modifier, enabled = enabled, style = style, size = size, selected = selected, danger = danger, tooltip = tooltip, tooltipPlacement = tooltipPlacement, tint = tint, interactionSource = interactionSource, shape = shape, restTint = restTint, active = active, frameSize = frameSize, iconSize = iconSize, sound = sound, glass = glass, focusRing = focusRing, dangerColor = dangerColor)", "org.polyfrost.design.ui.components.IconButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: IconButtonStyle = IconButtonStyle.Ghost,
    size: ControlSize = ControlSize.Regular,
    selected: Boolean = false,
    danger: Boolean = false,
    tooltip: String? = contentDescription,
    tooltipPlacement: TooltipPlacement = TooltipPlacement.BelowCenter,
    tint: Color = Color.Unspecified,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = IconButtonDefaults.shape(style),
    restTint: Color = Color.Unspecified,
    active: Boolean = false,
    frameSize: Dp = Dp.Unspecified,
    iconSize: Dp = Dp.Unspecified,
    sound: UiSound? = UiSound.Click,
    glass: Boolean = true,
    focusRing: Boolean = true,
    dangerColor: Color = Color.Unspecified,
) {
    KitIconButton(painter = painter, contentDescription = contentDescription, onClick = onClick, modifier = modifier, enabled = enabled, style = style.toKit(), size = size.toKit(), selected = selected, danger = danger, tooltip = tooltip, tooltipPlacement = tooltipPlacement.toKit(), tint = tint, interactionSource = interactionSource, shape = shape, restTint = restTint, active = active, frameSize = frameSize, iconSize = iconSize, sound = sound?.toKit(), glass = glass, focusRing = focusRing, dangerColor = dangerColor)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.IconButton. This will be removed in a later release.", ReplaceWith("IconButton(contentDescription = contentDescription, onClick = onClick, modifier = modifier, enabled = enabled, style = style, size = size, selected = selected, danger = danger, tooltip = tooltip, tooltipPlacement = tooltipPlacement, interactionSource = interactionSource, shape = shape, restTint = restTint, active = active, frameSize = frameSize, sound = sound, glass = glass, focusRing = focusRing, dangerColor = dangerColor, content = content)", "org.polyfrost.design.ui.components.IconButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun IconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: IconButtonStyle = IconButtonStyle.Ghost,
    size: ControlSize = ControlSize.Regular,
    selected: Boolean = false,
    danger: Boolean = false,
    tooltip: String? = contentDescription,
    tooltipPlacement: TooltipPlacement = TooltipPlacement.BelowCenter,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = IconButtonDefaults.shape(style),
    restTint: Color = Color.Unspecified,
    active: Boolean = false,
    frameSize: Dp = Dp.Unspecified,
    sound: UiSound? = UiSound.Click,
    glass: Boolean = true,
    focusRing: Boolean = true,
    dangerColor: Color = Color.Unspecified,
    content: @Composable (tint: Color) -> Unit,
) {
    KitIconButton(contentDescription = contentDescription, onClick = onClick, modifier = modifier, enabled = enabled, style = style.toKit(), size = size.toKit(), selected = selected, danger = danger, tooltip = tooltip, tooltipPlacement = tooltipPlacement.toKit(), interactionSource = interactionSource, shape = shape, restTint = restTint, active = active, frameSize = frameSize, sound = sound?.toKit(), glass = glass, focusRing = focusRing, dangerColor = dangerColor, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.IconButtonDefaults. This will be removed in a later release.", ReplaceWith("IconButtonDefaults", "org.polyfrost.design.ui.components.IconButtonDefaults"))
@ExperimentalOneConfigUiApi
public object IconButtonDefaults {
    public val style: IconButtonStyle
        get() = KitIconButtonDefaults.style.toOld()

    public val size: ControlSize
        get() = KitIconButtonDefaults.size.toOld()

    public val tooltipPlacement: TooltipPlacement
        get() = KitIconButtonDefaults.tooltipPlacement.toOld()

    public const val DANGER_HOVER_ALPHA: Float = 0.15f

    public const val DANGER_BORDER_ALPHA: Float = 0.5f

    @Composable
    public fun shape(
        style: IconButtonStyle,
    ): Shape = KitIconButtonDefaults.shape(style = style.toKit())

    public fun iconSize(
        size: ControlSize,
    ): Dp = KitIconButtonDefaults.iconSize(size = size.toKit())

    public fun indication(
        style: IconButtonStyle,
        selected: Boolean = false,
        danger: Boolean = false,
    ): ControlIndication = KitIconButtonDefaults.indication(style = style.toKit(), selected = selected, danger = danger).toOld()

    @Composable
    public fun contentColor(
        style: IconButtonStyle,
        hovered: Boolean,
        selected: Boolean = false,
        danger: Boolean = false,
        restTint: Color = Color.Unspecified,
        dangerColor: Color = Color.Unspecified,
    ): Color = KitIconButtonDefaults.contentColor(style = style.toKit(), hovered = hovered, selected = selected, danger = danger, restTint = restTint, dangerColor = dangerColor)
}
