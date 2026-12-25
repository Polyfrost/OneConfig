package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.api.settings.TextOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown

@Composable
fun TextOption(data: TextOptionData) {
    TextOption(data, true)
}

@Composable
fun TextOption(data: TextOptionData, enabled: Boolean) {
    val field = remember(data.prop) { FieldValue(data.strProp.shown() ?: "") }
    val watch = rememberPropertyWatch(data.strProp) { field.changedElsewhere(it ?: "") }
    val text = field.value
    val regex = remember(data.regex) { data.regex?.takeIf { it.isNotBlank() }?.let { runCatching { Regex(it) }.getOrNull() } }
    val valid = regex == null || text.isEmpty() || regex.matches(text)

    val secure = data.secure
    var revealed by remember(data.prop) { mutableStateOf(false) }
    LaunchedEffect(enabled) { if (!enabled) revealed = false }
    val visible = revealed && enabled
    val hidden = secure && !visible

    TextField(
        text,
        {
            val storable = regex == null || it.isEmpty() || regex.matches(it)
            field.edit(it, storable)
            if (storable) watch.set(it)
        },
        Modifier.width(LocalOptionWidth.current).heightIn(min = if (data.multiline) 96.dp else OptionControlHeight)
            .onFocusChanged { field.focus(it.hasFocus) },
        placeholder = data.placeholder,
        enabled = enabled,
        invalid = !valid,
        singleLine = !data.multiline,
        leadingIcon = "text-input",
        masked = hidden,
        visualTransformation = if (hidden && hasVisibleCharacters(text, data.secureShowLast, data.secureShowChars)) {
            SecureTransformation(data.secureShowLast, data.secureShowChars)
        } else null,
        fontSize = LocalTheme.current.typography.body.fontSize,
        trailing = if (secure) {
            {
                IconButton(
                    if (visible) "eye" else "eye-off",
                    if (visible) "Hide" else "Show",
                    { revealed = !revealed },
                    Modifier.size(18.dp),
                    enabled = enabled,
                    size = ControlSize.Compact,
                    tooltip = null,
                )
            }
        } else null,
    )
}

private fun visibleFrom(codePoints: IntArray, showLast: Int, shown: IntArray): Int =
    if (showLast > 0 && showLast < codePoints.size && (0 until codePoints.size - showLast).count { codePoints[it] !in shown } >= showLast) {
        codePoints.size - showLast
    } else {
        codePoints.size
    }

private fun hasVisibleCharacters(text: String, showLast: Int, showChars: String): Boolean {
    if (text.isEmpty() || (showLast <= 0 && showChars.isEmpty())) return false
    val codePoints = text.codePoints().toArray()
    val shown = showChars.codePoints().toArray()
    return visibleFrom(codePoints, showLast, shown) < codePoints.size || codePoints.any { it in shown }
}

// the text field in use still takes a VisualTransformation
@Suppress("DEPRECATION")
internal data class SecureTransformation(val showLast: Int, val showChars: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val codePoints = raw.codePoints().toArray()
        val shown = showChars.codePoints().toArray()
        val shownFrom = visibleFrom(codePoints, showLast, shown)
        val masked = StringBuilder(raw.length)
        val toMasked = IntArray(raw.length + 1)
        val toRaw = IntArray(raw.length + 1)
        var offset = 0
        codePoints.forEachIndexed { index, codePoint ->
            val size = Character.charCount(codePoint)
            if (index >= shownFrom || codePoint in shown) {
                repeat(size) {
                    toMasked[offset + it] = masked.length + it
                    toRaw[masked.length + it] = offset + it
                }
                masked.appendCodePoint(codePoint)
            } else {
                repeat(size) { toMasked[offset + it] = masked.length }
                toRaw[masked.length] = offset
                masked.append('\u2022')
            }
            offset += size
        }
        toMasked[raw.length] = masked.length
        toRaw[masked.length] = raw.length
        return TransformedText(AnnotatedString(masked.toString()), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = toMasked[offset]
            override fun transformedToOriginal(offset: Int) = toRaw[offset]
        })
    }
}
