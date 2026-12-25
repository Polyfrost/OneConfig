@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.Slider as KitSlider
import org.polyfrost.design.ui.components.SliderDefaults as KitSliderDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SliderDefaults. This will be removed in a later release.", ReplaceWith("SliderDefaults", "org.polyfrost.design.ui.components.SliderDefaults"))
@ExperimentalOneConfigUiApi
public object SliderDefaults {
    public val size: ControlSize
        get() = KitSliderDefaults.size.toOld()

    public const val MUTED_THUMB_ALPHA: Float = 0.5f

    public fun thumbSize(
        size: ControlSize,
    ): Dp = KitSliderDefaults.thumbSize(size = size.toKit())

    public fun trackHeight(
        size: ControlSize,
    ): Dp = KitSliderDefaults.trackHeight(size = size.toKit())

    public val trackColor: Color
        @Composable get() = KitSliderDefaults.trackColor

    public val mutedFillColor: Color
        @Composable get() = KitSliderDefaults.mutedFillColor
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Slider. This will be removed in a later release.", ReplaceWith("Slider(value = value, onValueChange = onValueChange, modifier = modifier, range = range, step = step, enabled = enabled, label = label, valueText = valueText, interactionSource = interactionSource, onValueChangeFinished = onValueChangeFinished, size = size, keyStep = keyStep, contentDescription = contentDescription, valueDescription = valueDescription, muted = muted, trackColor = trackColor, sound = sound, fillColor = fillColor)", "org.polyfrost.design.ui.components.Slider"))
@ExperimentalOneConfigUiApi
@Composable
public fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    step: Float = 0f,
    enabled: Boolean = true,
    label: String? = null,
    valueText: ((Float) -> String)? = null,
    interactionSource: MutableInteractionSource? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    size: ControlSize = SliderDefaults.size,
    keyStep: Float = 0f,
    contentDescription: String? = null,
    valueDescription: ((Float) -> String)? = null,
    muted: Boolean = false,
    trackColor: Color = Color.Unspecified,
    sound: UiSound? = UiSound.SliderTick,
    fillColor: Color = Color.Unspecified,
) {
    KitSlider(value = value, onValueChange = onValueChange, modifier = modifier, range = range, step = step, enabled = enabled, label = label, valueText = valueText, interactionSource = interactionSource, onValueChangeFinished = onValueChangeFinished, size = size.toKit(), keyStep = keyStep, contentDescription = contentDescription, valueDescription = valueDescription, muted = muted, trackColor = trackColor, sound = sound?.toKit(), fillColor = fillColor)
}
