@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.RangeSlider as KitRangeSlider

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RangeSlider. This will be removed in a later release.", ReplaceWith("RangeSlider(start = start, end = end, onValueChange = onValueChange, modifier = modifier, range = range, step = step, enabled = enabled, label = label, valueText = valueText, interactionSource = interactionSource, onValueChangeFinished = onValueChangeFinished, size = size, keyStep = keyStep, contentDescription = contentDescription, valueDescription = valueDescription, trackColor = trackColor, sound = sound)", "org.polyfrost.design.ui.components.RangeSlider"))
@ExperimentalOneConfigUiApi
@Composable
public fun RangeSlider(
    start: Float,
    end: Float,
    onValueChange: (start: Float, end: Float) -> Unit,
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
    trackColor: Color = Color.Unspecified,
    sound: UiSound? = UiSound.SliderTick,
) {
    KitRangeSlider(start = start, end = end, onValueChange = onValueChange, modifier = modifier, range = range, step = step, enabled = enabled, label = label, valueText = valueText, interactionSource = interactionSource, onValueChangeFinished = onValueChangeFinished, size = size.toKit(), keyStep = keyStep, contentDescription = contentDescription, valueDescription = valueDescription, trackColor = trackColor, sound = sound?.toKit())
}
