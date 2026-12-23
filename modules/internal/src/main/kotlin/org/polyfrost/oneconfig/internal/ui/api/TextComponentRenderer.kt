@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.api

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.deftu.textile.Text
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.internal.components.componentText
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.theme.fontSized

@Composable
@Suppress("FunctionName")
fun TextComponent(
    text: Text,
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
        componentText(text),
        modifier,
        TextStyle(
            fontSize = fontSize, fontWeight = fontWeight,
            fontFamily = LocalTheme.current.typography.family,
            color = color,
            lineHeight = lineHeight ?: TextStyle.Default.lineHeight,
            textAlign = textAlign,
        ).fontSized(LocalDensity.current),
        maxLines = maxLines,
        overflow = overflow,
        color = colorProducer,
    )
}
