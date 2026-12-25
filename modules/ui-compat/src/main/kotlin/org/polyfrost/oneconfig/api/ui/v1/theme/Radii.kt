// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.theme.concentric as kitConcentric

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.concentric. This will be removed in a later release.", ReplaceWith("this.concentric(inset = inset)", "org.polyfrost.design.ui.theme.concentric"))
@ExperimentalOneConfigUiApi
@Composable
public fun Shape.concentric(
    inset: Dp,
): Shape = this.kitConcentric(inset = inset)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.concentric. This will be removed in a later release.", ReplaceWith("this.concentric(inset = inset, minRadius = minRadius)", "org.polyfrost.design.ui.theme.concentric"))
@ExperimentalOneConfigUiApi
@Composable
public fun Shape.concentric(
    inset: Dp,
    minRadius: Dp,
): Shape = this.kitConcentric(inset = inset, minRadius = minRadius)
