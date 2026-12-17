@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.TextFieldValue
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.SearchField as KitSearchField

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SearchField. This will be removed in a later release.", ReplaceWith("SearchField(query = query, onQueryChange = onQueryChange, modifier = modifier, placeholder = placeholder, onSubmit = onSubmit, clearable = clearable, size = size, enabled = enabled, focusRequester = focusRequester, interactionSource = interactionSource, onDismiss = onDismiss, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)", "org.polyfrost.design.ui.components.SearchField"))
@ExperimentalOneConfigUiApi
@Composable
public fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    onSubmit: (() -> Unit)? = null,
    clearable: Boolean = true,
    size: ControlSize = ControlSize.Large,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    interactionSource: MutableInteractionSource? = null,
    onDismiss: (() -> Unit)? = null,
    hidePlaceholderWhenFocused: Boolean = false,
) {
    KitSearchField(query = query, onQueryChange = onQueryChange, modifier = modifier, placeholder = placeholder, onSubmit = onSubmit, clearable = clearable, size = size.toKit(), enabled = enabled, focusRequester = focusRequester, interactionSource = interactionSource, onDismiss = onDismiss, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SearchField. This will be removed in a later release.", ReplaceWith("SearchField(value = value, onValueChange = onValueChange, modifier = modifier, placeholder = placeholder, onSubmit = onSubmit, clearable = clearable, size = size, enabled = enabled, focusRequester = focusRequester, interactionSource = interactionSource, onDismiss = onDismiss, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)", "org.polyfrost.design.ui.components.SearchField"))
@ExperimentalOneConfigUiApi
@Composable
public fun SearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    onSubmit: (() -> Unit)? = null,
    clearable: Boolean = true,
    size: ControlSize = ControlSize.Large,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    interactionSource: MutableInteractionSource? = null,
    onDismiss: (() -> Unit)? = null,
    hidePlaceholderWhenFocused: Boolean = false,
) {
    KitSearchField(value = value, onValueChange = onValueChange, modifier = modifier, placeholder = placeholder, onSubmit = onSubmit, clearable = clearable, size = size.toKit(), enabled = enabled, focusRequester = focusRequester, interactionSource = interactionSource, onDismiss = onDismiss, hidePlaceholderWhenFocused = hidePlaceholderWhenFocused)
}
