package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.internal.components.iconButtonLabel
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.internal.ui.api.settings.TextOptionData
import org.polyfrost.oneconfig.internal.ui.api.shown

@Composable
fun TextOption(data: TextOptionData) {
    TextOption(data, true)
}

@Suppress("DEPRECATION")
@Composable
fun TextOption(data: TextOptionData, enabled: Boolean) {
    var text by remember(data.prop) { mutableStateOf(data.strProp.shown() ?: "") }
    val regex = remember(data.regex) { data.regex?.takeIf { it.isNotBlank() }?.let { runCatching { Regex(it) }.getOrNull() } }
    val valid = regex == null || text.isEmpty() || regex.matches(text)

    val secure = data.secure
    val multiline = data.multiline && !secure
    var revealed by remember(data.prop) { mutableStateOf(false) }
    val hidden = secure && !revealed
    val masked = remember(data.prop) { VisualTransformation { TransformedText(AnnotatedString(data.mask(it.text)), OffsetMapping.Identity) } }

    TextField(
        text,
        { text = it; if (regex == null || it.isEmpty() || regex.matches(it)) data.strProp.set(it) },
        Modifier.width(LocalOptionWidth.current).heightIn(min = if (multiline) 96.dp else OptionControlHeight),
        placeholder = data.placeholder,
        enabled = enabled,
        invalid = !valid,
        singleLine = !multiline,
        leadingIcon = "text-input",
        masked = hidden,
        visualTransformation = if (hidden) masked else VisualTransformation.None,
        fontSize = LocalTheme.current.typography.body.fontSize,
        trailing = if (secure) {
            {
                val icon = if (revealed) "eye" else "eye-off"
                IconButton(
                    icon,
                    iconButtonLabel(icon),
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
