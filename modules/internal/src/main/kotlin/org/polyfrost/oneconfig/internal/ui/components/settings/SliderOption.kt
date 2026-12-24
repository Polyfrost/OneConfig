package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.components.NumberField
import org.polyfrost.design.ui.components.Slider
import org.polyfrost.oneconfig.internal.ui.api.settings.SliderOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown

@Composable
fun SliderOption(data: SliderOptionData) {
    SliderOption(data, true)
}

@Composable
fun SliderOption(data: SliderOptionData, enabled: Boolean) {
    var value by remember(data.prop) { mutableStateOf(data.numProp.shown()?.toFloat() ?: data.min) }

    val integral = isIntegralType(data.prop.type)
    val step = integralStep(data.step, integral, data.min, data.max)

    fun update(newValue: Float) {
        value = newValue
        data.numProp.set(newValue.toNumberType(data.prop.type))
    }

    val shown = value.coerceAtLeast(data.min).coerceAtMost(data.max)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Slider(
            value = shown,
            onValueChange = ::update,
            modifier = Modifier
                // the number field beside the track outgrows narrow columns like the HUD editor's
                .weight(1f, fill = false)
                .width(LocalOptionWidth.current),
            range = data.min..data.max,
            step = step,
            enabled = enabled,
        )
        NumberField(
            value = shown,
            onValueChange = ::update,
            range = data.min..data.max,
            step = if (integral) spinnerStep(data.step, data.min, data.max, true) else if (step > 0f) step else 1f,
            roundToDecimals = integral, fractionDigits = 2,
            format = data.format,
            enabled = enabled,
            fontSize = 13.sp,
        )
    }
}
