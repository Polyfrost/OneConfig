package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import net.kyori.adventure.text.Component
import org.apache.logging.log4j.LogManager
import org.polyfrost.design.ui.host.DesignUi
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import java.util.concurrent.ConcurrentHashMap
import dev.deftu.textile.Text as TextileText
import org.polyfrost.design.ui.components.Text as KitText

@Deprecated("Use org.polyfrost.design.ui.components.Text with a Textile Text. This will be removed in a later release.")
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
    val converted = remember(text) { Platform.compatibility().fromAdventure(text) }
    KitText(text = converted, modifier = modifier, color = color, style = style, maxLines = maxLines, overflow = overflow, softWrap = softWrap, textAlign = textAlign, colorProducer = colorProducer, onTextLayout = onTextLayout)
}

private val LOGGER = LogManager.getLogger("OneConfig/UI")

private val warnedTextTypes = ConcurrentHashMap.newKeySet<Class<*>>()

@Composable
private fun AnyText(
    text: Any,
    modifier: Modifier,
    color: Color,
    style: TextStyle,
    textAlign: TextAlign,
    maxLines: Int,
    overflow: TextOverflow,
) {
    when (val value = runCatching { DesignUi.host.wrapPlatformText(text) }.getOrNull() ?: text) {
        is String -> Text(value, modifier, color, style, maxLines, overflow, textAlign = textAlign, legacyFormatting = true)
        is AnnotatedString -> Text(value, modifier, color, style, maxLines, overflow, textAlign = textAlign)
        is TextileText -> KitText(value, modifier, color, style, maxLines, overflow, textAlign = textAlign)
        is Iterable<*> -> Column(modifier) {
            for (line in value) if (line != null) AnyText(line, Modifier, color, style, textAlign, maxLines, overflow)
        }
        else -> {
            if (warnedTextTypes.add(value.javaClass)) LOGGER.warn("Text does not support {}; drawing its toString() instead", value.javaClass.name)
            Text(value.toString(), modifier, color, style, maxLines, overflow, textAlign = textAlign, legacyFormatting = true)
        }
    }
}
