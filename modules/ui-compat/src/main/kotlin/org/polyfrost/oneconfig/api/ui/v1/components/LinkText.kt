@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.LinkText as KitLinkText

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.LinkText. This will be removed in a later release.", ReplaceWith("LinkText(text = text, onClick = onClick, modifier = modifier, icon = icon, enabled = enabled, interactionSource = interactionSource, style = style)", "org.polyfrost.design.ui.components.LinkText"))
@ExperimentalOneConfigUiApi
@Composable
public fun LinkText(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    style: TextStyle? = null,
) {
    KitLinkText(text = text, onClick = onClick, modifier = modifier, icon = icon, enabled = enabled, interactionSource = interactionSource, style = style)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.LinkText. This will be removed in a later release.", ReplaceWith("LinkText(text = text, onClick = onClick, icon = icon, modifier = modifier, enabled = enabled, interactionSource = interactionSource, style = style)", "org.polyfrost.design.ui.components.LinkText"))
@ExperimentalOneConfigUiApi
@Composable
public fun LinkText(
    text: String,
    onClick: () -> Unit,
    icon: Painter,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    style: TextStyle? = null,
) {
    KitLinkText(text = text, onClick = onClick, icon = icon, modifier = modifier, enabled = enabled, interactionSource = interactionSource, style = style)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.LinkText. This will be removed in a later release.", ReplaceWith("LinkText(text = text, url = url, modifier = modifier, icon = icon, enabled = enabled, interactionSource = interactionSource, style = style)", "org.polyfrost.design.ui.components.LinkText"))
@ExperimentalOneConfigUiApi
@Composable
public fun LinkText(
    text: String,
    url: String,
    modifier: Modifier = Modifier,
    icon: String? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    style: TextStyle? = null,
) {
    KitLinkText(text = text, url = url, modifier = modifier, icon = icon, enabled = enabled, interactionSource = interactionSource, style = style)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.LinkText. This will be removed in a later release.", ReplaceWith("LinkText(text = text, url = url, icon = icon, modifier = modifier, enabled = enabled, interactionSource = interactionSource, style = style)", "org.polyfrost.design.ui.components.LinkText"))
@ExperimentalOneConfigUiApi
@Composable
public fun LinkText(
    text: String,
    url: String,
    icon: Painter,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    style: TextStyle? = null,
) {
    KitLinkText(text = text, url = url, icon = icon, modifier = modifier, enabled = enabled, interactionSource = interactionSource, style = style)
}
