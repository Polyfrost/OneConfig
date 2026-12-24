package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.NumberField
import org.polyfrost.design.ui.components.Slider
import org.polyfrost.oneconfig.internal.ui.api.settings.NumberListOptionData

@Composable
fun NumberListOption(data: NumberListOptionData) {
    val elementType = remember(data.prop) { data.elementType }
    val state = rememberListEntries(data.prop, { data.floats() }) { values ->
        data.setElements(values.map { it.toNumberType(elementType) })
    }

    val integral = isIntegralType(elementType)
    val spinnerStep = remember(data.step, data.min, data.max, integral) { spinnerStep(data.step, data.min, data.max, integral) }

    ListOptionContainer(
        state = state,
        reorderable = data.reorderable,
        maxEntries = data.maxEntries,
        addText = data.addText,
        onAdd = { state.add(data.min.coerceIn(data.min, data.max)) },
    ) { entry, _ ->
        NumberEntry(
            data = data,
            value = entry.value,
            step = spinnerStep,
            integral = integral,
            onValueChange = { state.update(entry.id, it.coerceIn(data.min, data.max)) },
        )
    }
}

@Composable
private fun RowScope.NumberEntry(
    data: NumberListOptionData,
    value: Float,
    step: Float,
    integral: Boolean,
    onValueChange: (Float) -> Unit,
) {
    if (data.style == NumberListOptionData.Style.Slider) {
        Box(modifier = Modifier.weight(1f)) {
            Slider(
                value = value,
                onValueChange = onValueChange,
                range = data.min..data.max,
                step = integralStep(data.step, integral, data.min, data.max),
                size = ControlSize.Compact,
            )
        }
        NumberField(
            value = value,
            onValueChange = onValueChange,
            range = data.min..data.max,
            step = step,
            roundToDecimals = integral, fractionDigits = 2,
            format = data.format,
            width = 66.dp,
            fontSize = 13.sp,
        )
    } else {
        Box(modifier = Modifier.weight(1f)) {
            NumberField(
                value = value,
                onValueChange = onValueChange,
                range = data.min..data.max,
                step = step,
                roundToDecimals = integral, fractionDigits = 2,
                format = data.format,
                fontSize = 13.sp,
            )
        }
    }
}
