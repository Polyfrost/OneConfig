@file:OptIn(ExperimentalVersionOverloading::class)

package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import org.apache.logging.log4j.LogManager
import org.polyfrost.design.ui.internal.components.LegacyText
import org.polyfrost.design.ui.internal.components.StyledText
import org.polyfrost.design.ui.internal.components.componentText
import org.polyfrost.design.ui.internal.components.legacyText
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.api.TextComponent
import java.util.concurrent.ConcurrentHashMap

fun Any.asRenderText(): String {
    val comp: Any = Platform.compatibility().wrapPlatformComponent(this)

    return when (comp) {
        is String -> comp
        is Component -> Platform.compatibility().resolveComponent(comp)
        is ComponentLike -> comp.asComponent().asRenderText()
        else -> comp.toString()
    }
}

fun Any.isEmptyText() = this.asRenderText().isEmpty()

private val LOGGER = LogManager.getLogger("OneConfig/Text-Renderer")

private val warnedTextTypes = ConcurrentHashMap.newKeySet<Class<*>>()

@Composable
// keeps the parameter order callers already use
@Suppress("ComposableParamOrder")
fun Text(
    text: Any,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color,
    lineHeight: TextUnit? = null,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val height = lineHeight ?: style.lineHeight.takeUnless { it.isUnspecified }
    val weight = style.fontWeight ?: FontWeight.Normal
    val family = style.fontFamily
    if (family == null || family === LocalTheme.current.typography.family) {
        Text(text, modifier, color, style.fontSize, height, BaselineShift.None, weight, textAlign, maxLines, overflow, null)
        return
    }
    val familyStyle = TextStyle(
        fontSize = style.fontSize,
        fontWeight = weight,
        fontFamily = family,
        lineHeight = height ?: TextStyle.Default.lineHeight,
        baselineShift = BaselineShift.None,
    )
    FamilyText(text, familyStyle, color, textAlign, maxLines, overflow, modifier = modifier)
}

@Composable
private fun FamilyText(
    text: Any,
    style: TextStyle,
    color: Color,
    textAlign: TextAlign,
    maxLines: Int,
    overflow: TextOverflow,
    modifier: Modifier = Modifier,
) {
    when (val comp: Any = Platform.compatibility().wrapPlatformComponent(text)) {
        is Component -> StyledText(componentText(comp), modifier, color, style, maxLines, overflow, true, textAlign, null, null)
        is ComponentLike -> StyledText(componentText(comp.asComponent()), modifier, color, style, maxLines, overflow, true, textAlign, null, null)
        is String -> StyledText(legacyText(comp), modifier, color, style, maxLines, overflow, true, textAlign, null, null)
        is Iterable<*> -> {
            Column(modifier) {
                comp.forEach { FamilyText(it ?: return@forEach, style, color, textAlign, maxLines, overflow) }
            }
        }

        else -> {
            if (warnedTextTypes.add(comp.javaClass)) LOGGER.warn("Unsupported text type {}; drawing its toString() instead", comp.javaClass.name)
            FamilyText(comp.toString(), style, color, textAlign, maxLines, overflow, modifier = modifier)
        }
    }
}

@Composable
// keeps the parameter order callers already use
@Suppress("ComposableParamOrder")
fun Text(
    text: Any,
    modifier: Modifier = Modifier,
    color: Color,
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit? = null,
    shift: BaselineShift = BaselineShift.None,
    fontWeight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    @IntroducedAt("1.6.0") colorProducer: ColorProducer? = null,
) {
    when (val comp: Any = Platform.compatibility().wrapPlatformComponent(text)) {
        is Component -> TextComponent(comp, modifier, color, fontSize, lineHeight, shift, fontWeight, textAlign, maxLines, overflow, colorProducer)
        is ComponentLike -> TextComponent(comp.asComponent(), modifier, color, fontSize, lineHeight, shift, fontWeight, textAlign, maxLines, overflow, colorProducer)
        is String -> LegacyText(comp, modifier, color, fontSize, lineHeight, shift, fontWeight, textAlign, maxLines, overflow, colorProducer)
        is Iterable<*> -> {
            Column(modifier) {
                comp.forEach { Text(it ?: return@forEach, Modifier, color, fontSize, lineHeight, shift, fontWeight, textAlign, maxLines, overflow, colorProducer) }
            }
        }

        else -> {
            if (warnedTextTypes.add(comp.javaClass)) LOGGER.warn("Unsupported text type {}; drawing its toString() instead", comp.javaClass.name)
            Text(comp.toString(), modifier, color, fontSize, lineHeight, shift, fontWeight, textAlign, maxLines, overflow, colorProducer)
        }
    }


}
