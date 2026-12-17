@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.TextPromptDialog as KitTextPromptDialog

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TextPromptDialog. This will be removed in a later release.", ReplaceWith("TextPromptDialog(title = title, initial = initial, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, confirmLabel = confirmLabel, validate = validate, subtitle = subtitle, placeholder = placeholder, maxLength = maxLength, width = width, dismissLabel = dismissLabel, buttonLayout = buttonLayout, confirmIcon = confirmIcon, dismissIcon = dismissIcon)", "org.polyfrost.design.ui.components.TextPromptDialog"))
@ExperimentalOneConfigUiApi
@Composable
public fun TextPromptDialog(
    title: String,
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = DialogDefaults.saveLabel,
    validate: (String) -> String? = { null },
    subtitle: String? = null,
    placeholder: String? = null,
    maxLength: Int = Int.MAX_VALUE,
    width: Dp = DialogDefaults.width,
    dismissLabel: String = DialogDefaults.cancelLabel,
    buttonLayout: DialogButtonLayout = DialogButtonLayout.End,
    confirmIcon: String? = null,
    dismissIcon: String? = null,
) {
    KitTextPromptDialog(title = title, initial = initial, onConfirm = onConfirm, onDismiss = onDismiss, modifier = modifier, confirmLabel = confirmLabel, validate = validate, subtitle = subtitle, placeholder = placeholder, maxLength = maxLength, width = width, dismissLabel = dismissLabel, buttonLayout = buttonLayout.toKit(), confirmIcon = confirmIcon, dismissIcon = dismissIcon)
}
