@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.A11yRole
import org.polyfrost.oneconfig.api.ui.v1.a11y.focusRing
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigUITheme
import org.polyfrost.design.ui.components.control as kitControl
import org.polyfrost.design.ui.components.controlInteraction as kitControlInteraction
import org.polyfrost.design.ui.components.hiddenUntilHover as kitHiddenUntilHover
import org.polyfrost.design.ui.components.playUiSound as kitPlayUiSound
import org.polyfrost.design.ui.components.rememberHoverState as kitRememberHoverState

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.UiSound. This will be removed in a later release.", ReplaceWith("UiSound", "org.polyfrost.design.ui.components.UiSound"))
@ExperimentalOneConfigUiApi
public enum class UiSound {
    Click,
    Open,
    Close,
    SliderTick,
    HudSelect,
    HudDragStart,
    HudDragEnd,
    HudResizeStart,
    HudResizeEnd;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.playUiSound. This will be removed in a later release.", ReplaceWith("playUiSound(sound = sound)", "org.polyfrost.design.ui.components.playUiSound"))
@ExperimentalOneConfigUiApi
public fun playUiSound(
    sound: UiSound,
) {
    kitPlayUiSound(sound = sound.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.OverlayTone. This will be removed in a later release.", ReplaceWith("OverlayTone", "org.polyfrost.design.ui.components.OverlayTone"))
@ExperimentalOneConfigUiApi
public enum class OverlayTone {
    Auto,
    Darken,
    Lighten;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.OverlayLayer. This will be removed in a later release.", ReplaceWith("OverlayLayer", "org.polyfrost.design.ui.components.OverlayLayer"))
@ExperimentalOneConfigUiApi
public enum class OverlayLayer {
    Over,
    Behind;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ControlIndication. This will be removed in a later release.", ReplaceWith("ControlIndication", "org.polyfrost.design.ui.components.ControlIndication"))
@ExperimentalOneConfigUiApi
@Immutable
public class ControlIndication(
    public val hoverAlpha: Float? = null,
    public val pressedAlpha: Float? = null,
    public val tone: OverlayTone = OverlayTone.Auto,
    public val layer: OverlayLayer = OverlayLayer.Over,
    public val hoverBorder: Boolean = false,
    public val borderWidth: Dp = 1.dp,
) {
    public fun hoverAlpha(
        theme: OneConfigUITheme,
    ): Float = toKit().hoverAlpha(theme = theme.toKit())

    public fun pressedAlpha(
        theme: OneConfigUITheme,
    ): Float = toKit().pressedAlpha(theme = theme.toKit())

    public fun toneColor(
        theme: OneConfigUITheme,
    ): Color = toKit().toneColor(theme = theme.toKit())

    public fun copy(
        hoverAlpha: Float? = this.hoverAlpha,
        pressedAlpha: Float? = this.pressedAlpha,
        tone: OverlayTone = this.tone,
        layer: OverlayLayer = this.layer,
        hoverBorder: Boolean = this.hoverBorder,
        borderWidth: Dp = this.borderWidth,
    ): ControlIndication = toKit().copy(hoverAlpha = hoverAlpha, pressedAlpha = pressedAlpha, tone = tone.toKit(), layer = layer.toKit(), hoverBorder = hoverBorder, borderWidth = borderWidth).toOld()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.controlInteraction. This will be removed in a later release.", ReplaceWith("this.controlInteraction(interactionSource = interactionSource, shape = shape, recipe = recipe, enabled = enabled, focusRing = focusRing, pointerIcon = pointerIcon)", "org.polyfrost.design.ui.components.controlInteraction"))
@ExperimentalOneConfigUiApi
public fun Modifier.controlInteraction(
    interactionSource: InteractionSource,
    shape: Shape? = null,
    recipe: ControlIndication = ControlDefaults.Bare,
    enabled: Boolean = true,
    focusRing: Boolean = true,
    pointerIcon: PointerIcon? = PointerIcon.Hand,
): Modifier = this.kitControlInteraction(interactionSource = interactionSource, shape = shape, recipe = recipe.toKit(), enabled = enabled, focusRing = focusRing, pointerIcon = pointerIcon)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.control. This will be removed in a later release.", ReplaceWith("this.control(label = label, onClick = onClick, role = role, enabled = enabled, selected = selected, checked = checked, shape = shape, indication = indication, sound = sound, interactionSource = interactionSource, recipe = recipe, pointerIcon = pointerIcon, focusRing = focusRing)", "org.polyfrost.design.ui.components.control"))
@ExperimentalOneConfigUiApi
public fun Modifier.oneConfigClickable(
    label: String?,
    onClick: () -> Unit,
    role: A11yRole = A11yRole.Button,
    enabled: Boolean = true,
    selected: Boolean? = null,
    checked: Boolean? = null,
    shape: Shape? = null,
    indication: Boolean = true,
    sound: UiSound? = UiSound.Click,
    interactionSource: MutableInteractionSource? = null,
    recipe: ControlIndication? = null,
    pointerIcon: PointerIcon? = PointerIcon.Hand,
    focusRing: Boolean = true,
): Modifier = this.kitControl(label = label, onClick = onClick, role = role.toKit(), enabled = enabled, selected = selected, checked = checked, shape = shape, indication = indication, sound = sound?.toKit(), interactionSource = interactionSource, recipe = recipe?.toKit(), pointerIcon = pointerIcon, focusRing = focusRing)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.HoverState. This will be removed in a later release.", ReplaceWith("HoverState", "org.polyfrost.design.ui.components.HoverState"))
@ExperimentalOneConfigUiApi
public class HoverState(
    public val interactionSource: MutableInteractionSource,
    public val hovered: Boolean,
) 

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberHoverState. This will be removed in a later release.", ReplaceWith("rememberHoverState()", "org.polyfrost.design.ui.components.rememberHoverState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberHoverState(): HoverState = kitRememberHoverState().toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.hiddenUntilHover. This will be removed in a later release.", ReplaceWith("this.hiddenUntilHover(visible = visible)", "org.polyfrost.design.ui.components.hiddenUntilHover"))
@ExperimentalOneConfigUiApi
public fun Modifier.hiddenUntilHover(
    visible: Boolean,
): Modifier = this.kitHiddenUntilHover(visible = visible)
