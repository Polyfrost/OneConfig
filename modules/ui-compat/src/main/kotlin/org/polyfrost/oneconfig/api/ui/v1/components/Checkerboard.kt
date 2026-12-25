@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.transparencyCheckerboard as kitTransparencyCheckerboard

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.transparencyCheckerboard. This will be removed in a later release.", ReplaceWith("this.transparencyCheckerboard(cell = cell)", "org.polyfrost.design.ui.components.transparencyCheckerboard"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.transparencyCheckerboard(
    cell: Dp = 6.dp,
): Modifier = this.kitTransparencyCheckerboard(cell = cell)
