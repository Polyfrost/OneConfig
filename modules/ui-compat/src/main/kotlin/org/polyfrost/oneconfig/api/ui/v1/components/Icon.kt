@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.contentDescription
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.Icon as KitIcon

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Icon. This will be removed in a later release.", ReplaceWith("Icon(name = name, contentDescription = contentDescription, modifier = modifier, tint = tint, tintProducer = tintProducer, fitAspectRatio = fitAspectRatio)", "org.polyfrost.design.ui.components.Icon"))
@ExperimentalOneConfigUiApi
@Composable
public fun Icon(
    name: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    tintProducer: (() -> Color)? = null,
    fitAspectRatio: Boolean = false,
) {
    KitIcon(name = name, contentDescription = contentDescription, modifier = modifier, tint = tint, tintProducer = tintProducer, fitAspectRatio = fitAspectRatio)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Icon. This will be removed in a later release.", ReplaceWith("Icon(painter = painter, contentDescription = contentDescription, modifier = modifier, tint = tint)", "org.polyfrost.design.ui.components.Icon"))
@ExperimentalOneConfigUiApi
@Composable
public fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    KitIcon(painter = painter, contentDescription = contentDescription, modifier = modifier, tint = tint)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Icon(iconName: String, color: Color, modifier: Modifier) {
    Icon(iconName, null, modifier, color)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Icon(iconName: String, color: Color, modifier: Modifier, fitAspectRatio: Boolean) {
    Icon(iconName, null, modifier, color, fitAspectRatio = fitAspectRatio)
}
