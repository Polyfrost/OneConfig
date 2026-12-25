@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.captureKeybinds as kitCaptureKeybinds
import org.polyfrost.design.ui.components.focusRegion as kitFocusRegion
import org.polyfrost.design.ui.components.focusRoot as kitFocusRoot

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.focusRegion. This will be removed in a later release.", ReplaceWith("this.focusRegion(order = order)", "org.polyfrost.design.ui.components.focusRegion"))
@ExperimentalOneConfigUiApi
public fun Modifier.focusRegion(
    order: Int,
): Modifier = this.kitFocusRegion(order = order)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.focusRegion. This will be removed in a later release.", ReplaceWith("this.focusRegion(order = order, spatialExit = spatialExit)", "org.polyfrost.design.ui.components.focusRegion"))
@ExperimentalOneConfigUiApi
public fun Modifier.focusRegion(
    order: Int,
    spatialExit: Boolean,
): Modifier = this.kitFocusRegion(order = order, spatialExit = spatialExit)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.focusRoot. This will be removed in a later release.", ReplaceWith("this.focusRoot()", "org.polyfrost.design.ui.components.focusRoot"))
@ExperimentalOneConfigUiApi
public fun Modifier.focusRoot(): Modifier = this.kitFocusRoot()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.captureKeybinds. This will be removed in a later release.", ReplaceWith("this.captureKeybinds(enabled = enabled)", "org.polyfrost.design.ui.components.captureKeybinds"))
@ExperimentalOneConfigUiApi
public fun Modifier.captureKeybinds(
    enabled: Boolean = true,
): Modifier = this.kitCaptureKeybinds(enabled = enabled)
