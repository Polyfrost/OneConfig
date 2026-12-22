@file:OptIn(ExperimentalOneConfigUiApi::class, InternalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.polyfrost.compose.host.controller.Controllers
import org.polyfrost.compose.host.controller.isFromController
import org.polyfrost.design.ui.a11y.A11yRole
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.ControlDefaults
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.EscapeCloses
import org.polyfrost.design.ui.components.FieldDefaults
import org.polyfrost.design.ui.components.Icon
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.SelectDefaults
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.components.formControlString
import org.polyfrost.design.ui.components.formFrame
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.keybindRecordingBridge
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.api.ui.v1.keybind.TextInputFocus

private const val RECORDING_FILL_ALPHA = 0.2f
private const val HOVER_FILL_ALPHA = 0.8f
private const val HOVER_BORDER_ALPHA = 0.2f
private val UNBIND_BUTTON_SIZE = 22.dp

internal fun commitRecording(
    current: OneConfigKeybind?,
    keys: IntArray?,
    mouse: IntArray?,
    mods: Byte,
    onChange: (OneConfigKeybind?) -> Unit,
): Boolean {
    if (OneConfigKeybind.wouldLockMenus(current, keys, mouse, mods)) return false
    val result = if (keys == null && mouse == null) {
        current?.copyWith(null, null, KeyModifiers.NONE)
    } else {
        current?.copyWith(keys, mouse, mods) ?: OneConfigKeybind(keys, mouse, mods, 0L) { true }
    }
    onChange(result)
    return true
}

@ExperimentalOneConfigUiApi
@Composable
public fun KeybindField(
    keybind: OneConfigKeybind?,
    onChange: (OneConfigKeybind?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    conflict: Boolean? = null,
    singleKey: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    size: ControlSize = ControlSize.Regular,
) {
    val theme = PolyTheme.current
    val accent = PolyTheme.accent
    val latestKeybind by rememberUpdatedState(keybind)
    val latestOnChange by rememberUpdatedState(onChange)
    // onChange may edit the same instance in place, so every write has to count as a change
    var shownKeybind by remember(keybind) { mutableStateOf(keybind, neverEqualPolicy()) }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focusRequester = remember { FocusRequester() }
    var recording by remember { mutableStateOf(false) }
    val recordedKeys = remember { mutableStateListOf<Int>() }
    val recordedMouse = remember { mutableStateListOf<Int>() }
    val heldKeys = remember { HashSet<Int>() }
    val heldMouse = remember { HashSet<Int>() }
    val typingToken = remember { Any() }

    fun emit(keys: IntArray?, mouse: IntArray?, mods: Byte) {
        val current = latestKeybind
        recording = false
        if (commitRecording(current, keys, mouse, mods, latestOnChange)) shownKeybind = current
    }

    fun clear() = emit(null, null, KeyModifiers.NONE)

    fun commitIfReleased() {
        if (heldKeys.isNotEmpty() || heldMouse.isNotEmpty()) return
        if (recordedKeys.isEmpty() && recordedMouse.isEmpty()) return
        val mouse = recordedMouse.toIntArray().takeIf { it.isNotEmpty() }
        val (mods, keys) = splitModifiers(recordedKeys)
        if (keys.isEmpty() && mouse == null) emit(recordedKeys.toIntArray(), null, KeyModifiers.NONE)
        else emit(keys.takeIf { it.isNotEmpty() }, mouse, mods)
    }

    LaunchedEffect(enabled) { if (!enabled) recording = false }

    LaunchedEffect(recording) {
        if (recording) {
            recordedKeys.clear()
            recordedMouse.clear()
            heldKeys.clear()
            heldMouse.clear()
            runCatching { focusRequester.requestFocus() }
        }
    }

    fun cancel() {
        recording = false
    }

    if (recording) EscapeCloses { if (Controllers.isDispatching) cancel() else clear() }

    DisposableEffect(recording) {
        if (!recording) return@DisposableEffect onDispose { }
        val onEscape: () -> Unit = { if (Controllers.isDispatching) cancel() else clear() }
        val onMouse: (Int, Boolean) -> Unit = { button, pressed ->
            if (pressed && singleKey) {
                emit(null, intArrayOf(button), KeyModifiers.NONE)
            } else if (pressed) {
                if (button !in recordedMouse) recordedMouse.add(button)
                heldMouse.add(button)
            } else {
                heldMouse.remove(button)
                commitIfReleased()
            }
        }
        val bridge = runCatching { keybindRecordingBridge() }.getOrNull()
        TextInputFocus.acquire(typingToken)
        bridge?.startRecording(onEscape, onMouse)
        onDispose {
            bridge?.stopRecording(onEscape, onMouse)
            TextInputFocus.release(typingToken)
        }
    }

    val showConflict = !recording && (conflict ?: (keybind != null && KeybindManager.findConflicts(keybind).any { it.action !== keybind.action }))
    val fill by Motion.animateColorAsState(
        when {
            recording -> accent.copy(alpha = RECORDING_FILL_ALPHA)
            hovered && enabled -> theme.componentBackground.copy(alpha = theme.componentBackground.alpha * HOVER_FILL_ALPHA)
            else -> theme.componentBackground
        },
        Motion.colorSpec(),
        label = "keybindFill",
    )
    val border by Motion.animateColorAsState(
        when {
            recording -> accent
            showConflict -> theme.error
            hovered && enabled -> theme.textColor.copy(alpha = HOVER_BORDER_ALPHA)
            else -> theme.borderColor
        },
        Motion.colorSpec(),
        label = "keybindBorder",
    )
    val content by Motion.animateColorAsState(
        when {
            recording -> accent
            showConflict -> theme.error
            else -> theme.textColor
        },
        Motion.colorSpec(),
        label = "keybindText",
    )
    val metrics = ControlDefaults.metrics(size)

    val boundKeybind = shownKeybind?.takeIf { it.isBound }
    val shown = when {
        recording && recordedKeys.isEmpty() && recordedMouse.isEmpty() -> formControlString("oneconfig.keybind.recording", "Press keys...")
        recording -> (recordedKeys.map(OneConfigKeybind::keyName) + recordedMouse.map(::mouseButtonName)).joinToString(" + ")
        boundKeybind != null -> boundKeybind.displayName()
        else -> formControlString("oneconfig.keybind.none", "None")
    }
    val shape = FieldDefaults.shape
    val typography = theme.typography
    val unbindable = !recording && boundKeybind != null
    var unbindFocused by remember { mutableStateOf(false) }
    val unbindAlpha by Motion.animateFloatAsState(if (hovered && enabled || unbindFocused) 1f else 0f, label = "keybindUnbind")

    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else theme.disabledAlpha }
            .defaultMinSize(minWidth = SelectDefaults.minWidth)
            .heightIn(min = size.height)
            .onPreviewKeyEvent { event ->
                if (recording && event.isFromController) {
                    if (event.type == KeyEventType.KeyUp) cancel()
                    return@onPreviewKeyEvent true
                }
                recording && handleRecordingKey(event, recordedKeys, heldKeys, singleKey, ::clear, ::commitIfReleased) { code -> emit(intArrayOf(code), null, KeyModifiers.NONE) } }
            .focusRequester(focusRequester)
            .onFocusChanged { if (!it.hasFocus && recording && Controllers.isActive) cancel() }
            .formFrame(shape, theme.accentBrush, fill = { fill }, border = { border })
            .control(
                shown,
                { if (!recording) recording = true },
                role = A11yRole.Button,
                enabled = enabled,
                shape = shape,
                interactionSource = source,
                indication = false,
            )
            .padding(vertical = theme.spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.padding(horizontal = theme.spacing.xs + UNBIND_BUTTON_SIZE + theme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.m),
        ) {
            Icon("keyboard", null, Modifier.size(metrics.iconSize), tint = content)
            Text(
                shown,
                Modifier,
                content,
                PolyTheme.typography.body.copy(fontSize = typography.label.fontSize, fontWeight = typography.label.fontWeight ?: FontWeight.Normal),
                Int.MAX_VALUE,
                TextOverflow.Clip,
                textAlign = TextAlign.Start,
            )
        }
        if (unbindable) {
            IconButton(
                "close",
                formControlString("oneconfig.menu.option.unbind", "Unbind"),
                {
                    // the button goes away once unbound, which would leave the keyboard with nothing focused
                    focusRequester.requestFocus()
                    clear()
                },
                Modifier.align(Alignment.CenterEnd).padding(end = theme.spacing.xs).size(UNBIND_BUTTON_SIZE).graphicsLayer { alpha = unbindAlpha }.onFocusChanged { unbindFocused = it.hasFocus },
                enabled = enabled,
                size = ControlSize.Compact,
                restTint = theme.textColorSecondary,
            )
        }
    }
}

private fun handleRecordingKey(
    event: KeyEvent,
    recordedKeys: MutableList<Int>,
    heldKeys: MutableSet<Int>,
    singleKey: Boolean,
    clear: () -> Unit,
    commitIfReleased: () -> Unit,
    commitSingle: (Int) -> Unit,
): Boolean {
    if (event.awtKeyEventId() == java.awt.event.KeyEvent.KEY_TYPED) return true
    return when (event.type) {
        KeyEventType.KeyDown -> {
            if (event.key == Key.Escape || ((event.key == Key.Backspace || event.key == Key.Delete) && recordedKeys.isEmpty())) {
                clear()
                return true
            }
            val keyCode = event.utf16CodePoint
            if (keyCode <= 0) return true
            if (singleKey) {
                commitSingle(keyCode)
                return true
            }
            if (keyCode !in recordedKeys) recordedKeys.add(keyCode)
            heldKeys.add(keyCode)
            true
        }
        KeyEventType.KeyUp -> {
            heldKeys.remove(event.utf16CodePoint)
            commitIfReleased()
            true
        }
        else -> false
    }
}

private fun splitModifiers(codes: List<Int>): Pair<Byte, IntArray> {
    var mods = KeyModifiers.NONE
    val keys = ArrayList<Int>(codes.size)
    for (code in codes) {
        val bit = KeyModifiers.of(code)
        if (bit != KeyModifiers.NONE) mods = (mods.toInt() or bit.toInt()).toByte() else keys += code
    }
    return mods to keys.toIntArray()
}

private fun mouseButtonName(button: Int): String =
    runCatching { Platform.compatibility().keys().mouseName(button) }.getOrNull() ?: button.toString()

private fun KeyEvent.awtKeyEventId(): Int? = runCatching {
    val internal = nativeKeyEvent
    val field = internal.javaClass.getDeclaredField("nativeEvent").apply { isAccessible = true }
    (field.get(internal) as? java.awt.event.KeyEvent)?.id
}.getOrNull()
