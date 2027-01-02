@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.FieldLabel as KitFieldLabel
import org.polyfrost.design.ui.components.LabeledField as KitLabeledField
import org.polyfrost.design.ui.components.TextField as KitTextField
import org.polyfrost.design.ui.components.TextFieldDefaults as KitTextFieldDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextFieldDefaults. This will be removed in a later release.", ReplaceWith("TextFieldDefaults", "org.polyfrost.design.ui.components.TextFieldDefaults"))
@ExperimentalOneConfigUiApi
public object TextFieldDefaults {
    public val size: ControlSize
        get() = KitTextFieldDefaults.size.toOld()

    public val horizontalPadding: Dp
        get() = KitTextFieldDefaults.horizontalPadding

    public val contentSpacing: Dp
        get() = KitTextFieldDefaults.contentSpacing

    public val fill: Color
        @Composable get() = KitTextFieldDefaults.fill

    public val border: Color
        @Composable get() = KitTextFieldDefaults.border

    public val hoverBorder: Color
        @Composable get() = KitTextFieldDefaults.hoverBorder

    public val focusBorder: Color
        @Composable get() = KitTextFieldDefaults.focusBorder

    public val errorBorder: Color
        @Composable get() = KitTextFieldDefaults.errorBorder

    public val shape: Shape
        @Composable get() = KitTextFieldDefaults.shape

    public fun fontSize(
        size: ControlSize,
    ): TextUnit = KitTextFieldDefaults.fontSize(size = size.toKit())

    public fun iconSize(
        size: ControlSize,
    ): Dp = KitTextFieldDefaults.iconSize(size = size.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextField. This will be removed in a later release.", ReplaceWith("TextField(value = value, onValueChange = onValueChange, modifier = modifier, placeholder = placeholder, enabled = enabled, invalid = invalid, singleLine = singleLine, size = size, label = label, leadingIcon = leadingIcon, leading = leading, trailing = trailing, masked = masked, maxLength = maxLength, framed = framed, fontSize = fontSize, focusRequester = focusRequester, onSubmit = onSubmit, interactionSource = interactionSource, visualTransformation = visualTransformation, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)", "org.polyfrost.design.ui.components.TextField"))
// keeps the deprecated UI kit working on top of design-ui
@Suppress("DEPRECATION")
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    invalid: Boolean = false,
    singleLine: Boolean = true,
    size: ControlSize = TextFieldDefaults.size,
    label: String? = null,
    leadingIcon: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    masked: Boolean = false,
    maxLength: Int = Int.MAX_VALUE,
    framed: Boolean = true,
    fontSize: TextUnit = TextUnit.Unspecified,
    focusRequester: FocusRequester? = null,
    onSubmit: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    visualTransformation: VisualTransformation? = null,
    hidePlaceholderWhenFocused: Boolean = false,
) {
    KitTextField(value = value, onValueChange = onValueChange, modifier = modifier, placeholder = placeholder, enabled = enabled, invalid = invalid, singleLine = singleLine, size = size.toKit(), label = label, leadingIcon = leadingIcon, leading = leading, trailing = trailing, masked = masked, maxLength = maxLength, framed = framed, fontSize = fontSize, focusRequester = focusRequester, onSubmit = onSubmit, interactionSource = interactionSource, visualTransformation = visualTransformation, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextField. This will be removed in a later release.", ReplaceWith("TextField(value = value, onValueChange = onValueChange, modifier = modifier, placeholder = placeholder, enabled = enabled, invalid = invalid, singleLine = singleLine, size = size, label = label, leadingIcon = leadingIcon, leading = leading, trailing = trailing, masked = masked, maxLength = maxLength, framed = framed, fontSize = fontSize, focusRequester = focusRequester, onSubmit = onSubmit, interactionSource = interactionSource, visualTransformation = visualTransformation, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)", "org.polyfrost.design.ui.components.TextField"))
// keeps the deprecated UI kit working on top of design-ui
@Suppress("DEPRECATION")
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    invalid: Boolean = false,
    singleLine: Boolean = true,
    size: ControlSize = TextFieldDefaults.size,
    label: String? = null,
    leadingIcon: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    masked: Boolean = false,
    maxLength: Int = Int.MAX_VALUE,
    framed: Boolean = true,
    fontSize: TextUnit = TextUnit.Unspecified,
    focusRequester: FocusRequester? = null,
    onSubmit: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    visualTransformation: VisualTransformation? = null,
    hidePlaceholderWhenFocused: Boolean = false,
) {
    KitTextField(value = value, onValueChange = onValueChange, modifier = modifier, placeholder = placeholder, enabled = enabled, invalid = invalid, singleLine = singleLine, size = size.toKit(), label = label, leadingIcon = leadingIcon, leading = leading, trailing = trailing, masked = masked, maxLength = maxLength, framed = framed, fontSize = fontSize, focusRequester = focusRequester, onSubmit = onSubmit, interactionSource = interactionSource, visualTransformation = visualTransformation, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.FieldLabel. This will be removed in a later release.", ReplaceWith("FieldLabel(text = text, modifier = modifier)", "org.polyfrost.design.ui.components.FieldLabel"))
@ExperimentalOneConfigUiApi
@Composable
public fun FieldLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    KitFieldLabel(text = text, modifier = modifier)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.LabeledField. This will be removed in a later release.", ReplaceWith("LabeledField(label = label, modifier = modifier, content = content)", "org.polyfrost.design.ui.components.LabeledField"))
@ExperimentalOneConfigUiApi
@Composable
public fun LabeledField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitLabeledField(label = label, modifier = modifier, content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(value: String, onValueChange: (String) -> Unit, modifier: Modifier) {
    TextField(value, onValueChange, modifier, placeholder = null)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(value: String, onValueChange: (String) -> Unit, modifier: Modifier, placeholder: String?) {
    TextField(value, onValueChange, modifier, placeholder, enabled = true)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: String?,
    leadingIcon: String?,
    maxLength: Int,
    invalid: Boolean,
) {
    TextField(value, onValueChange, modifier, placeholder, invalid = invalid, leadingIcon = leadingIcon, maxLength = maxLength)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: String?,
    leadingIcon: String?,
    maxLength: Int,
    invalid: Boolean,
    enabled: Boolean,
    singleLine: Boolean,
    framed: Boolean,
    fontSize: TextUnit,
    label: String?,
    masked: Boolean,
    focusRequester: FocusRequester?,
    interactionSource: MutableInteractionSource?,
    trailing: (@Composable () -> Unit)?,
    onSubmit: (() -> Unit)?,
) {
    TextField(
        value, onValueChange, modifier, placeholder, enabled, invalid, singleLine, TextFieldDefaults.size, label, leadingIcon, null, trailing,
        masked, maxLength, framed, fontSize, focusRequester, onSubmit, interactionSource,
    )
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier,
    placeholder: String?,
) {
    TextField(value, onValueChange, modifier, placeholder, enabled = true)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun TextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier,
    placeholder: String?,
    leadingIcon: String?,
    maxLength: Int,
    invalid: Boolean,
    enabled: Boolean,
    singleLine: Boolean,
    framed: Boolean,
    fontSize: TextUnit,
    label: String?,
    masked: Boolean,
    focusRequester: FocusRequester?,
    interactionSource: MutableInteractionSource?,
    trailing: (@Composable () -> Unit)?,
    onSubmit: (() -> Unit)?,
) {
    TextField(
        value, onValueChange, modifier, placeholder, enabled, invalid, singleLine, TextFieldDefaults.size, label, leadingIcon, null, trailing,
        masked, maxLength, framed, fontSize, focusRequester, onSubmit, interactionSource,
    )
}
