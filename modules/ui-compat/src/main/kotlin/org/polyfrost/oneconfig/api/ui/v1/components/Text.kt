@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import org.apache.logging.log4j.LogManager
import org.polyfrost.design.ui.host.DesignUi
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import java.util.concurrent.ConcurrentHashMap
import org.polyfrost.design.ui.components.Text as KitText

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Text. This will be removed in a later release.", ReplaceWith("Text(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, onTextLayout = onTextLayout, legacyFormatting = legacyFormatting)", "org.polyfrost.design.ui.components.Text"))
@ExperimentalOneConfigUiApi
@Composable
public fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = OneConfigTheme.typography.body,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    textAlign: TextAlign? = null,
    colorProducer: ColorProducer? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    legacyFormatting: Boolean = true,
) {
    KitText(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, onTextLayout = onTextLayout, legacyFormatting = legacyFormatting)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Text. This will be removed in a later release.", ReplaceWith("Text(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, onTextLayout = onTextLayout)", "org.polyfrost.design.ui.components.Text"))
@ExperimentalOneConfigUiApi
@Composable
public fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = OneConfigTheme.typography.body,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    textAlign: TextAlign? = null,
    colorProducer: ColorProducer? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    KitText(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, onTextLayout = onTextLayout)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Text. This will be removed in a later release.", ReplaceWith("Text(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, onTextLayout = onTextLayout)", "org.polyfrost.design.ui.components.Text"))
@ExperimentalOneConfigUiApi
@Composable
public fun Text(
    text: Component,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = OneConfigTheme.typography.body,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    textAlign: TextAlign? = null,
    colorProducer: ColorProducer? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    KitText(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, onTextLayout = onTextLayout)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Text. This will be removed in a later release.", ReplaceWith("Text(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, legacyFormatting = legacyFormatting)", "org.polyfrost.design.ui.components.Text"))
@ExperimentalOneConfigUiApi
@Composable
public fun Text(
    text: List<String>,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = OneConfigTheme.typography.body,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    textAlign: TextAlign? = null,
    colorProducer: ColorProducer? = null,
    legacyFormatting: Boolean = true,
) {
    KitText(text = text, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, legacyFormatting = legacyFormatting)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Text(
    text: Any,
    modifier: Modifier,
    color: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit?,
    shift: BaselineShift,
    fontWeight: FontWeight,
    textAlign: TextAlign,
    maxLines: Int,
    overflow: TextOverflow,
) {
    val style = OneConfigTheme.typography.body.copy(
        fontSize = fontSize,
        fontWeight = fontWeight,
        lineHeight = lineHeight ?: TextUnit.Unspecified,
        baselineShift = shift,
    )
    AnyText(text, color, style, textAlign, maxLines, overflow, modifier = modifier)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Text(text: Any, modifier: Modifier, color: Color) {
    AnyText(text, color, OneConfigTheme.typography.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal), TextAlign.Start, Int.MAX_VALUE, TextOverflow.Clip, modifier = modifier)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Text(text: Any, modifier: Modifier, color: Color, fontSize: TextUnit) {
    AnyText(text, color, OneConfigTheme.typography.body.copy(fontSize = fontSize, fontWeight = FontWeight.Normal), TextAlign.Start, Int.MAX_VALUE, TextOverflow.Clip, modifier = modifier)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Text(text: Any, modifier: Modifier, color: Color, fontSize: TextUnit, fontWeight: FontWeight) {
    AnyText(text, color, OneConfigTheme.typography.body.copy(fontSize = fontSize, fontWeight = fontWeight), TextAlign.Start, Int.MAX_VALUE, TextOverflow.Clip, modifier = modifier)
}

private val LOGGER = LogManager.getLogger("OneConfig/UI")

private val warnedTextTypes = ConcurrentHashMap.newKeySet<Class<*>>()

@Composable
private fun AnyText(
    text: Any,
    color: Color,
    style: TextStyle,
    textAlign: TextAlign,
    maxLines: Int,
    overflow: TextOverflow,
    modifier: Modifier = Modifier,
) {
    when (val value = runCatching { DesignUi.host.wrapPlatformText(text) }.getOrNull() ?: text) {
        is String -> Text(value, modifier, color, style, maxLines, overflow, textAlign = textAlign, legacyFormatting = true)
        is AnnotatedString -> Text(value, modifier, color, style, maxLines, overflow, textAlign = textAlign)
        is Component -> Text(value, modifier, color, style, maxLines, overflow, textAlign = textAlign)
        is ComponentLike -> Text(value.asComponent(), modifier, color, style, maxLines, overflow, textAlign = textAlign)
        is Iterable<*> -> Column(modifier) {
            for (line in value) if (line != null) AnyText(line, color, style, textAlign, maxLines, overflow)
        }
        else -> {
            if (warnedTextTypes.add(value.javaClass)) LOGGER.warn("Text does not support {}; drawing its toString() instead", value.javaClass.name)
            Text(value.toString(), modifier, color, style, maxLines, overflow, textAlign = textAlign, legacyFormatting = true)
        }
    }
}
