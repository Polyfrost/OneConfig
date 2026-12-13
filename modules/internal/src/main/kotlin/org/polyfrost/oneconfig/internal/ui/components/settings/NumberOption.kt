package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.NumberField
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.api.settings.NumberOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

fun Float.toNumberType(type: Class<*>): Number = when (type) {
    Int::class.java, Int::class.javaObjectType -> roundToInt()
    Long::class.java, Long::class.javaObjectType -> roundToLong()
    Double::class.java, Double::class.javaObjectType -> toDouble()
    Short::class.java, Short::class.javaObjectType -> roundToInt().toShort()
    Byte::class.java, Byte::class.javaObjectType -> roundToInt().toByte()
    else -> this
}

fun isIntegralType(type: Class<*>): Boolean = when (type) {
    Int::class.java, Int::class.javaObjectType, Long::class.java, Long::class.javaObjectType,
    Short::class.java, Short::class.javaObjectType, Byte::class.java, Byte::class.javaObjectType -> true
    else -> false
}

/** How far a spinner's arrows move when the option has no step of its own, whole bounds step by 1 and others by 0.1 */
fun spinnerStep(step: Float, min: Float, max: Float, integral: Boolean = false): Float = when {
    integral -> wholeStep(step)
    step > 0f -> step
    min == min.roundToInt().toFloat() && max == max.roundToInt().toFloat() -> 1f
    else -> 0.1f
}

private const val MAX_WHOLE_STEP_BOUND = 1_000_000f

private fun wholeStep(step: Float): Float = maxOf(1f, step.coerceAtMost(MAX_WHOLE_STEP_BOUND).roundToInt().toFloat())

fun integralStep(step: Float, integral: Boolean, min: Float, max: Float): Float =
    if (integral && maxOf(abs(min), abs(max)) <= MAX_WHOLE_STEP_BOUND) wholeStep(step) else step

fun formatSpinnerValue(v: Float, step: Float = 0f): String {
    if (v == v.toLong().toFloat()) return v.toLong().toString()
    val stepDecimals = if (step > 0f) BigDecimal(step.toString()).stripTrailingZeros().scale() else 0
    return String.format(Locale.ROOT, "%.${maxOf(2, stepDecimals)}f", v)
}

@Composable
fun NumberOption(data: NumberOptionData) {
    NumberOption(data, true)
}

@Composable
fun NumberOption(data: NumberOptionData, enabled: Boolean) {
    val integral = isIntegralType(data.prop.type)
    val step = remember(data.step, data.min, data.max) {
        spinnerStep(data.step, data.min, data.max, integral)
    }
    var value by remember(data.prop) {
        mutableStateOf(data.numProp.shown()?.toFloat()?.coerceIn(data.min, data.max) ?: data.min)
    }

    NumberField(
        value = value,
        onValueChange = { value = it; data.numProp.set(it.toNumberType(data.prop.type)) },
        modifier = Modifier.height(OptionControlHeight),
        range = data.min..data.max,
        step = step,
        roundToDecimals = integral,
        unit = data.unit,
        format = data.format,
        enabled = enabled,
        size = ControlSize.Compact,
    )
}

@Suppress("DEPRECATION")
@Composable
internal fun rememberUnitSuffix(unit: String?): VisualTransformation {
    val color = LocalTheme.current.textColorSecondary
    return remember(unit, color) {
        if (unit == null) {
            VisualTransformation.None
        } else {
            VisualTransformation { typed ->
                val shown = AnnotatedString.Builder(typed).apply {
                    pushStyle(SpanStyle(color = color))
                    append(unit)
                    pop()
                }.toAnnotatedString()
                TransformedText(
                    shown,
                    object : OffsetMapping {
                        override fun originalToTransformed(offset: Int): Int = offset
                        override fun transformedToOriginal(offset: Int): Int = offset.coerceAtMost(typed.length)
                    },
                )
            }
        }
    }
}
