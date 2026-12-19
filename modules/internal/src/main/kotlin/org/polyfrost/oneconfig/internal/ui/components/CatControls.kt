@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.SliderDefaults
import org.polyfrost.design.ui.components.SwitchDefaults
import org.polyfrost.design.ui.components.UiSound
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.internal.themes.UITheme
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.internal.ui.themes.CatExpression
import org.polyfrost.oneconfig.internal.ui.themes.CatHeadLayers
import org.polyfrost.oneconfig.internal.ui.themes.CatTheme
import org.polyfrost.oneconfig.internal.ui.themes.drawCatHead
import org.polyfrost.oneconfig.internal.ui.themes.pixelUnit
import org.polyfrost.oneconfig.internal.ui.themes.rememberCatArt
import org.polyfrost.design.ui.components.RangeSlider as KitRangeSlider
import org.polyfrost.design.ui.components.Slider as KitSlider
import org.polyfrost.design.ui.components.Switch as KitSwitch

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    label: String? = null,
    trackColor: Color = Color.Unspecified,
    stateLabel: Boolean = true,
    mixed: Boolean = false,
) {
    if (!CatTheme.enabled) {
        KitSwitch(checked, onCheckedChange, modifier, enabled, interactionSource, label, trackColor, stateLabel, mixed)
        return
    }
    val theme = LocalTheme.current
    val polyTheme = PolyTheme.current
    val target = if (mixed) 0.5f else if (checked) 1f else 0f
    val thumbProgress by animateFloatAsState(target, Motion.spec(spring()), label = "catSwitchThumb")
    val offHead = lerp(if (trackColor.isSpecified) trackColor else polyTheme.controlTrackColor, theme.textColor, 0.28f)
    val onHead = theme.controlThumbColor
    val headColor by Motion.animateColorAsState(if (checked || mixed) onHead else offHead, label = "catSwitchHead")
    val headAlpha = if (enabled) 1f else polyTheme.disabledAlpha
    val expression = when {
        mixed -> CatExpression.Default
        checked -> CatExpression.Happy
        else -> CatExpression.Sleepy
    }
    val transparentThumb = rememberTransparentThumbTheme(theme)
    val art = rememberCatArt(*CatHeadLayers)
    Box(modifier) {
        CompositionLocalProvider(LocalTheme provides transparentThumb) {
            KitSwitch(checked, onCheckedChange, Modifier, enabled, interactionSource, label, trackColor, stateLabel, mixed)
        }
        Canvas(Modifier.matchParentSize()) {
            val trackW = SwitchDefaults.trackWidth.toPx()
            val sideCenter = if (art.pixel) (SwitchDefaults.trackHeight.toPx() - 13f * pixelUnit()) / 2f + 7.5f * pixelUnit() else 11.8.dp.toPx()
            val travel = (trackW - sideCenter * 2f).coerceAtLeast(0f)
            val cx = size.width - trackW + sideCenter + travel * thumbProgress
            val cy = size.height / 2f - if (art.pixel) 0f else 0.35.dp.toPx()
            val feature = catFeatureColor(headColor)
            val border = if (headColor.luminance() > 0.7f) Color.Black.copy(alpha = 0.14f) else theme.borderColor
            drawCatHead(
                art = art,
                center = Offset(cx, cy),
                headSize = 18.dp.toPx(),
                headColor = headColor,
                featureColor = feature,
                expression = expression,
                innerEarAlpha = if (checked || mixed) 0.85f else 0.42f,
                borderColor = border,
                alpha = headAlpha,
            )
        }
    }
}

@Composable
fun Slider(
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
    if (!CatTheme.enabled) {
        KitSlider(
            value, onValueChange, modifier, range, step, enabled, label, valueText,
            interactionSource, onValueChangeFinished, size, keyStep, contentDescription,
            valueDescription, muted, trackColor, sound, fillColor,
        )
        return
    }
    val theme = LocalTheme.current
    val polyTheme = PolyTheme.current
    val span = range.endInclusive - range.start
    val targetFraction = if (span > 0f) ((value - range.start) / span).coerceIn(0f, 1f) else 0f
    val fraction by animateFloatAsState(targetFraction, Motion.spec(spring()), label = "catSliderThumb")
    val mutedAlpha by animateFloatAsState(
        if (muted) SliderDefaults.MUTED_THUMB_ALPHA else 1f,
        Motion.tweenSpec(Motion.standard),
        label = "catSliderMuted",
    )
    val thumbSize = SliderDefaults.thumbSize(size)
    val headColor = polyTheme.controlThumbColor
    val alpha = (if (enabled) 1f else polyTheme.disabledAlpha) * mutedAlpha

    val transparentThumb = rememberTransparentThumbTheme(theme)
    val art = rememberCatArt(*CatHeadLayers)
    Box(modifier) {
        CompositionLocalProvider(LocalTheme provides transparentThumb) {
            KitSlider(
                value, onValueChange, Modifier.fillMaxWidth(), range, step, enabled, label, valueText,
                interactionSource, onValueChangeFinished, size, keyStep, contentDescription,
                valueDescription, muted, trackColor, sound, fillColor,
            )
        }
        Canvas(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(thumbSize)) {
            val thumbPx = thumbSize.toPx()
            val usable = (this.size.width - thumbPx).coerceAtLeast(0f)
            val cx = thumbPx / 2f + usable * fraction
            val cy = this.size.height / 2f - 0.35.dp.toPx()
            drawCatHead(
                art = art,
                center = Offset(cx, cy),
                headSize = thumbPx + 2.dp.toPx(),
                headColor = headColor,
                featureColor = catFeatureColor(headColor),
                expression = CatExpression.Default,
                innerEarAlpha = 0.85f,
                borderColor = if (headColor.luminance() > 0.7f) Color.Black.copy(alpha = 0.14f) else theme.borderColor,
                alpha = alpha,
            )
        }
    }
}

@Composable
fun RangeSlider(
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
    if (!CatTheme.enabled) {
        KitRangeSlider(
            start, end, onValueChange, modifier, range, step, enabled, label, valueText,
            interactionSource, onValueChangeFinished, size, keyStep, contentDescription,
            valueDescription, trackColor, sound,
        )
        return
    }
    val theme = LocalTheme.current
    val polyTheme = PolyTheme.current
    val span = range.endInclusive - range.start
    val low = minOf(start, end)
    val high = maxOf(start, end)
    val startFraction by animateFloatAsState(if (span > 0f) ((low - range.start) / span).coerceIn(0f, 1f) else 0f, Motion.spec(spring()), label = "catRangeStart")
    val endFraction by animateFloatAsState(if (span > 0f) ((high - range.start) / span).coerceIn(0f, 1f) else 0f, Motion.spec(spring()), label = "catRangeEnd")
    val thumbSize = SliderDefaults.thumbSize(size)
    val headColor = polyTheme.controlThumbColor
    val alpha = if (enabled) 1f else polyTheme.disabledAlpha
    val borderColor = if (headColor.luminance() > 0.7f) Color.Black.copy(alpha = 0.14f) else theme.borderColor

    val transparentThumb = rememberTransparentThumbTheme(theme)
    val art = rememberCatArt(*CatHeadLayers)
    Box(modifier) {
        CompositionLocalProvider(LocalTheme provides transparentThumb) {
            KitRangeSlider(
                start, end, onValueChange, Modifier.fillMaxWidth(), range, step, enabled, label, valueText,
                interactionSource, onValueChangeFinished, size, keyStep, contentDescription,
                valueDescription, trackColor, sound,
            )
        }
        Canvas(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(thumbSize)) {
            val thumbPx = thumbSize.toPx()
            val usable = (this.size.width - thumbPx).coerceAtLeast(0f)
            val cy = this.size.height / 2f - 0.35.dp.toPx()
            val feature = catFeatureColor(headColor)
            val headSize = thumbPx + 2.dp.toPx()
            drawCatHead(art, Offset(thumbPx / 2f + usable * startFraction, cy), headSize, headColor, feature, CatExpression.Default, borderColor = borderColor, alpha = alpha)
            drawCatHead(art, Offset(thumbPx / 2f + usable * endFraction, cy), headSize, headColor, feature, CatExpression.Default, borderColor = borderColor, alpha = alpha)
        }
    }
}

@Composable
private fun rememberTransparentThumbTheme(theme: UITheme): UITheme =
    remember(theme) {
        PolyTheme.custom(theme, "cat-thumb-clear", theme.name) {
            controlThumbColor = Color.Transparent
        } as UITheme
    }

private fun catFeatureColor(headColor: Color): Color =
    if (headColor.luminance() > 0.45f) Color(0xFF1B2234) else Color(0xFFF7F9FF)
