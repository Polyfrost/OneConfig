@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@Composable
public fun KeybindField(
    keybind: OneConfigKeybind?,
    onChange: (OneConfigKeybind?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    conflict: Boolean? = null,
    singleKey: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    size: ControlSize = ControlSize.Regular,
) {
    KeybindField(keybind, onChange, modifier, enabled, conflict, singleKey, interactionSource, size.toKit())
}
