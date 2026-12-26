@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.Checkbox as KitCheckbox

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Checkbox. This will be removed in a later release.", ReplaceWith("Checkbox(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled, interactionSource = interactionSource, label = label, stateLabel = stateLabel)", "org.polyfrost.design.ui.components.Checkbox"))
@ExperimentalOneConfigUiApi
@Composable
public fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    label: String? = null,
    stateLabel: Boolean = false,
) {
    KitCheckbox(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled, interactionSource = interactionSource, label = label, stateLabel = stateLabel)
}
