@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import org.polyfrost.compose.host.controller.ControllerButton
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.controllerAdjust as kitControllerAdjust
import org.polyfrost.design.ui.components.controllerShortcut as kitControllerShortcut
import org.polyfrost.design.ui.components.isControllerMode as kitIsControllerMode
import org.polyfrost.design.ui.components.keyNavigable as kitKeyNavigable
import org.polyfrost.design.ui.components.onArrowKeys as kitOnArrowKeys

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.isControllerMode. This will be removed in a later release.", ReplaceWith("isControllerMode()", "org.polyfrost.design.ui.components.isControllerMode"))
@ExperimentalOneConfigUiApi
@Composable
public fun isControllerMode(): Boolean = kitIsControllerMode()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.keyNavigable. This will be removed in a later release.", ReplaceWith("this.keyNavigable()", "org.polyfrost.design.ui.components.keyNavigable"))
@ExperimentalOneConfigUiApi
public fun Modifier.keyNavigable(): Modifier = this.kitKeyNavigable()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.onArrowKeys. This will be removed in a later release.", ReplaceWith("this.onArrowKeys(enabled = enabled, onArrow = onArrow)", "org.polyfrost.design.ui.components.onArrowKeys"))
@ExperimentalOneConfigUiApi
public fun Modifier.onArrowKeys(
    enabled: Boolean = true,
    onArrow: (dx: Int, dy: Int) -> Boolean,
): Modifier = this.kitOnArrowKeys(enabled = enabled, onArrow = onArrow)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.controllerShortcut. This will be removed in a later release.", ReplaceWith("this.controllerShortcut(button = button, labelKey = labelKey, fallback = fallback, enabled = enabled, requireFocus = requireFocus, onPress = onPress)", "org.polyfrost.design.ui.components.controllerShortcut"))
@ExperimentalOneConfigUiApi
public fun Modifier.controllerShortcut(
    button: ControllerButton,
    labelKey: String,
    fallback: String,
    enabled: Boolean = true,
    requireFocus: Boolean = true,
    onPress: () -> Unit,
): Modifier = this.kitControllerShortcut(button = button, labelKey = labelKey, fallback = fallback, enabled = enabled, requireFocus = requireFocus, onPress = onPress)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.controllerAdjust. This will be removed in a later release.", ReplaceWith("this.controllerAdjust(enabled = enabled, step = step, shape = shape, onAdjust = onAdjust)", "org.polyfrost.design.ui.components.controllerAdjust"))
@ExperimentalOneConfigUiApi
public fun Modifier.controllerAdjust(
    enabled: Boolean = true,
    step: Float = ADJUST_STEP,
    shape: Shape? = null,
    onAdjust: (Offset) -> Unit,
): Modifier = this.kitControllerAdjust(enabled = enabled, step = step, shape = shape, onAdjust = onAdjust)

private const val ADJUST_STEP = 0.02f
