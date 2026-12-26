@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.TextButton as KitTextButton

@Deprecated("Use ControlStyle. This will be removed in a later release.", ReplaceWith("ControlStyle", "org.polyfrost.design.ui.components.ControlStyle"))
@ExperimentalOneConfigUiApi
public enum class ButtonStyle {
    Primary,
    Secondary,
    Danger,
    DangerFilled,
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextButton. This will be removed in a later release.", ReplaceWith("TextButton(text = text, onClick = onClick, modifier = modifier, style = style, size = size, enabled = enabled, fillWidth = fillWidth, leading = leading, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound, active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)", "org.polyfrost.design.ui.components.TextButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ControlStyle = ControlStyle.Secondary,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    contentDescription: String? = null,
    labelStyle: TextStyle? = null,
    glass: Boolean = true,
    sound: UiSound? = UiSound.Click,
    active: Boolean = false,
    shape: Shape? = null,
    contentSpacing: Dp? = null,
    pinSlots: Boolean = false,
    dangerColor: Color = Color.Unspecified,
) {
    KitTextButton(text = text, onClick = onClick, modifier = modifier, style = style.toKit(), size = size.toKit(), enabled = enabled, fillWidth = fillWidth, leading = leading, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound?.toKit(), active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextButton. This will be removed in a later release.", ReplaceWith("TextButton(text = text, onClick = onClick, modifier = modifier, style = style, size = size, enabled = enabled, fillWidth = fillWidth, leading = leading, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound, active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)", "org.polyfrost.design.ui.components.TextButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun TextButton(
    text: AnnotatedString,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ControlStyle = ControlStyle.Secondary,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    contentDescription: String? = null,
    labelStyle: TextStyle? = null,
    glass: Boolean = true,
    sound: UiSound? = UiSound.Click,
    active: Boolean = false,
    shape: Shape? = null,
    contentSpacing: Dp? = null,
    pinSlots: Boolean = false,
    dangerColor: Color = Color.Unspecified,
) {
    KitTextButton(text = text, onClick = onClick, modifier = modifier, style = style.toKit(), size = size.toKit(), enabled = enabled, fillWidth = fillWidth, leading = leading, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound?.toKit(), active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextButton. This will be removed in a later release.", ReplaceWith("TextButton(text = text, icon = icon, onClick = onClick, modifier = modifier, style = style, size = size, enabled = enabled, fillWidth = fillWidth, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound, active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)", "org.polyfrost.design.ui.components.TextButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun TextButton(
    text: String,
    icon: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ControlStyle = ControlStyle.Secondary,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    contentDescription: String? = null,
    labelStyle: TextStyle? = null,
    glass: Boolean = true,
    sound: UiSound? = UiSound.Click,
    active: Boolean = false,
    shape: Shape? = null,
    contentSpacing: Dp? = null,
    pinSlots: Boolean = false,
    dangerColor: Color = Color.Unspecified,
) {
    KitTextButton(text = text, icon = icon, onClick = onClick, modifier = modifier, style = style.toKit(), size = size.toKit(), enabled = enabled, fillWidth = fillWidth, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound?.toKit(), active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextButton. This will be removed in a later release.", ReplaceWith("TextButton(text = text, icon = icon, onClick = onClick, modifier = modifier, style = style, size = size, enabled = enabled, fillWidth = fillWidth, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound, active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)", "org.polyfrost.design.ui.components.TextButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun TextButton(
    text: AnnotatedString,
    icon: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ControlStyle = ControlStyle.Secondary,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    contentDescription: String? = null,
    labelStyle: TextStyle? = null,
    glass: Boolean = true,
    sound: UiSound? = UiSound.Click,
    active: Boolean = false,
    shape: Shape? = null,
    contentSpacing: Dp? = null,
    pinSlots: Boolean = false,
    dangerColor: Color = Color.Unspecified,
) {
    KitTextButton(text = text, icon = icon, onClick = onClick, modifier = modifier, style = style.toKit(), size = size.toKit(), enabled = enabled, fillWidth = fillWidth, trailing = trailing, interactionSource = interactionSource, contentDescription = contentDescription, labelStyle = labelStyle, glass = glass, sound = sound?.toKit(), active = active, shape = shape, contentSpacing = contentSpacing, pinSlots = pinSlots, dangerColor = dangerColor)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    TextButton(label, onClick, modifier)
}

// keeps the deprecated UI kit working on top of design-ui
@Suppress("DEPRECATION")
@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextButton(label: String, modifier: Modifier, style: ButtonStyle, onClick: () -> Unit) {
    TextButton(label, onClick, modifier, style.toControlStyle())
}

// keeps the deprecated UI kit working on top of design-ui
@Suppress("DEPRECATION")
@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextButton(label: String, icon: String?, modifier: Modifier, style: ButtonStyle, enabled: Boolean, onClick: () -> Unit) {
    if (icon != null) TextButton(label, icon, onClick, modifier, style.toControlStyle(), enabled = enabled)
    else TextButton(label, onClick, modifier, style.toControlStyle(), enabled = enabled)
}

// keeps the deprecated UI kit working on top of design-ui
@Suppress("DEPRECATION")
internal fun ButtonStyle.toControlStyle(): ControlStyle = when (this) {
    ButtonStyle.Primary -> ControlStyle.Primary
    ButtonStyle.Secondary -> ControlStyle.Secondary
    ButtonStyle.Danger -> ControlStyle.Danger
    ButtonStyle.DangerFilled -> ControlStyle.DangerFilled
}
