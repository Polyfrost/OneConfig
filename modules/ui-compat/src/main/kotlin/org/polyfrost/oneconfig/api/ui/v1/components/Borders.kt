// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.fadingEdges as kitFadingEdges

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.fadingEdges. This will be removed in a later release.", ReplaceWith("this.fadingEdges(scrollState = scrollState, color = color)", "org.polyfrost.design.ui.components.fadingEdges"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.fadingEdges(
    scrollState: ScrollState,
    color: Color,
): Modifier = this.kitFadingEdges(scrollState = scrollState, color = color)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.fadingEdges. This will be removed in a later release.", ReplaceWith("this.fadingEdges(scrollState = scrollState, color = color, length = length)", "org.polyfrost.design.ui.components.fadingEdges"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.fadingEdges(
    scrollState: ScrollState,
    color: Color,
    length: Dp,
): Modifier = this.kitFadingEdges(scrollState = scrollState, color = color, length = length)
