@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.api

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.Style
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.internal.components.parseLegacyFormatting
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.theme.fontSized
import org.polyfrost.oneconfig.api.platform.v1.Platform
import net.kyori.adventure.text.format.TextDecoration as KyoriDecoration

@Composable
// named and ordered like the Text composable it wraps
@Suppress("FunctionName", "ComposableParamOrder")
fun TextComponent(
    component: Component,
    modifier: Modifier = Modifier,
    color: Color,
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit? = null,
    shift: BaselineShift = BaselineShift.None,
    fontWeight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    colorProducer: ColorProducer? = null,
) {
    BasicText(
        buildAnnotatedString { appendComponent(component, Style.empty()) },
        modifier,
        TextStyle(
            fontSize = fontSize, fontWeight = fontWeight,
            fontFamily = LocalTheme.current.typography.family,
            color = color,
            lineHeight = lineHeight ?: TextStyle.Default.lineHeight,
            baselineShift = shift,
            textAlign = textAlign,
        ).fontSized(LocalDensity.current),
        maxLines = maxLines,
        overflow = overflow,
        color = colorProducer,
    )
}

// children inherit the style they don't set from their parent
private fun AnnotatedString.Builder.appendComponent(component: Component, inherited: Style) {
    val style = component.style().merge(inherited, Style.Merge.Strategy.IF_ABSENT_ON_TARGET)
    withStyle(spanStyle(style)) {
        append(parseLegacyFormatting(Platform.compatibility().resolveComponent(component.children(emptyList())), Color.Unspecified))
    }
    component.children().forEach { appendComponent(it, style) }
}

private fun spanStyle(style: Style) = SpanStyle(
    color = style.color()?.let { Color(it.value()).copy(alpha = 1f) } ?: Color.Unspecified,
    fontStyle = if (style.hasDecoration(KyoriDecoration.ITALIC)) FontStyle.Italic else null,
    textDecoration = if (style.hasDecoration(KyoriDecoration.STRIKETHROUGH) || style.hasDecoration(KyoriDecoration.UNDERLINED)) {
        TextDecoration.combine(
            buildList {
                if (style.hasDecoration(KyoriDecoration.STRIKETHROUGH)) add(TextDecoration.LineThrough)
                if (style.hasDecoration(KyoriDecoration.UNDERLINED)) add(TextDecoration.Underline)
            })
    } else null,
    fontWeight = if (style.hasDecoration(KyoriDecoration.BOLD)) FontWeight.Bold else null,
)
