@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.CodeBlock as KitCodeBlock

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.CodeBlock. This will be removed in a later release.", ReplaceWith("CodeBlock(text = text, modifier = modifier, height = height, maxHeight = maxHeight, actions = actions, header = header, wrap = wrap)", "org.polyfrost.design.ui.components.CodeBlock"))
@ExperimentalOneConfigUiApi
@Composable
public fun CodeBlock(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 240.dp,
    maxHeight: Dp = Dp.Unspecified,
    actions: (@Composable RowScope.() -> Unit)? = null,
    header: (@Composable RowScope.() -> Unit)? = null,
    wrap: Boolean = false,
) {
    KitCodeBlock(text = text, modifier = modifier, height = height, maxHeight = maxHeight, actions = actions, header = header, wrap = wrap)
}
