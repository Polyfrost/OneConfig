package org.polyfrost.oneconfig.internal.ui.components.settings

import androidx.compose.foundation.ContextMenuState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.LocalTextContextMenu
import androidx.compose.foundation.text.TextContextMenu
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.modifier.filterTextContextMenuComponents
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
    var revealed by remember(data.prop) { mutableStateOf(false) }
    val hidden = secure && !revealed

    DisableCutCopy(hidden) {
        TextField(
            text,
            { text = it; if (regex == null || it.isEmpty() || regex.matches(it)) data.strProp.set(it) },
            Modifier.width(LocalOptionWidth.current).heightIn(min = if (data.multiline) 96.dp else OptionControlHeight),
            placeholder = data.placeholder,
            enabled = enabled,
            invalid = !valid,
            singleLine = !data.multiline,
            leadingIcon = "text-input",
            masked = hidden,
            visualTransformation = if (hidden) SecureTransformation(data.secureMask, data.secureShowLast, data.secureShowChars) else VisualTransformation.None,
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
}

@Suppress("DEPRECATION")
internal data class SecureTransformation(val mask: Char, val showLast: Int, val showChars: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val codePoints = raw.codePoints().toArray()
        val shown = showChars.codePoints().toArray()
        val shownFrom = codePoints.size - showLast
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
                masked.append(mask)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DisableCutCopy(disabled: Boolean, content: @Composable () -> Unit) {
    val isDisabled = rememberUpdatedState(disabled)
    val menu = LocalTextContextMenu.current
    val guardedMenu = remember(menu) {
        object : TextContextMenu {
            @Composable
            override fun Area(textManager: TextContextMenu.TextManager, state: ContextMenuState, content: @Composable () -> Unit) {
                val guarded = remember(textManager) {
                    object : TextContextMenu.TextManager by textManager {
                        override val cut: TextContextMenu.Action? get() = textManager.cut?.disabledIf(isDisabled.value)
                        override val copy: TextContextMenu.Action? get() = textManager.copy?.disabledIf(isDisabled.value)
                    }
                }
                menu.Area(guarded, state, content)
            }
        }
    }
    CompositionLocalProvider(LocalTextContextMenu provides guardedMenu) {
        Box(
            Modifier
                .onPreviewKeyEvent { isDisabled.value && it.isCopyOrCut() }
                .filterTextContextMenuComponents { !isDisabled.value || (it.key != TextContextMenuKeys.CopyKey && it.key != TextContextMenuKeys.CutKey) },
            propagateMinConstraints = true,
        ) { content() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun TextContextMenu.Action.disabledIf(disabled: Boolean) = if (disabled) TextContextMenu.Action(false, execute) else this

private fun KeyEvent.isCopyOrCut(): Boolean {
    if (isShiftPressed || isAltPressed) return false
    return when (key) {
        Key.C, Key.X, Key.Insert, Key.NumPadInsert -> isCtrlPressed != isMetaPressed
        Key.Copy, Key.Cut -> !isCtrlPressed && !isMetaPressed
        else -> false
    }
}
