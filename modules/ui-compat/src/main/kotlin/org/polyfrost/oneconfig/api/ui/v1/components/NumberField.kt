@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.NumberField as KitNumberField

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.NumberField. This will be removed in a later release.", ReplaceWith("NumberField(value = value, onValueChange = onValueChange, modifier = modifier, range = range, step = step, decimals = decimals, roundToDecimals = roundToDecimals, unit = unit, format = format, enabled = enabled, size = size, label = label, interactionSource = interactionSource, invalid = invalid, leading = leading, scrub = scrub, width = width, stepRange = stepRange, onScrubStart = onScrubStart, onEditEnd = onEditEnd, fractionDigits = fractionDigits, liveValue = liveValue, commitOnType = commitOnType, fontSize = fontSize)", "org.polyfrost.design.ui.components.NumberField"))
@ExperimentalOneConfigUiApi
@Composable
public fun NumberField(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float>? = null,
    step: Float = 1f,
    decimals: Int = 0,
    roundToDecimals: Boolean = true,
    unit: String? = null,
    format: ((Float) -> String)? = null,
    enabled: Boolean = true,
    size: ControlSize = ControlSize.Regular,
    label: String? = null,
    interactionSource: MutableInteractionSource? = null,
    invalid: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    scrub: Boolean = false,
    width: Dp = NUMBER_FIELD_WIDTH,
    stepRange: ClosedFloatingPointRange<Float>? = null,
    onScrubStart: (() -> Unit)? = null,
    onEditEnd: (() -> Unit)? = null,
    fractionDigits: Int? = null,
    liveValue: (() -> Float)? = null,
    commitOnType: Boolean = true,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    KitNumberField(value = value, onValueChange = onValueChange, modifier = modifier, range = range, step = step, decimals = decimals, roundToDecimals = roundToDecimals, unit = unit, format = format, enabled = enabled, size = size.toKit(), label = label, interactionSource = interactionSource, invalid = invalid, leading = leading, scrub = scrub, width = width, stepRange = stepRange, onScrubStart = onScrubStart, onEditEnd = onEditEnd, fractionDigits = fractionDigits, liveValue = liveValue, commitOnType = commitOnType, fontSize = fontSize)
}

private val NUMBER_FIELD_WIDTH = 87.dp
