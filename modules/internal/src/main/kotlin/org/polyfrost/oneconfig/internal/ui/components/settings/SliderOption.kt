package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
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
    val field = remember(data.prop) { FieldValue(data.numProp.shown()?.toFloat() ?: data.min) }
    val watch = rememberPropertyWatch(data.numProp) { field.changedElsewhere(it?.toFloat() ?: data.min) }

    fun update(newValue: Float) {
        field.edit(newValue)
        watch.set(newValue.toNumberType(data.prop.type))
    }

    val shown = field.value.coerceAtLeast(data.min).coerceAtMost(data.max)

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
            step = data.step,
            enabled = enabled,
        )
        NumberField(
            value = shown,
            onValueChange = ::update,
            modifier = Modifier.onFocusChanged { field.focus(it.hasFocus) },
            range = data.min..data.max,
            step = if (data.step > 0f) data.step else 1f,
            roundToDecimals = false, fractionDigits = 2,
            format = data.format,
            enabled = enabled,
            fontSize = 13.sp,
        )
    }
}
