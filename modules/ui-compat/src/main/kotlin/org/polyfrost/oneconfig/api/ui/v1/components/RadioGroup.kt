@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.AnnotatedString
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.design.ui.components.RadioGroup as KitRadioGroup

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RadioGroup. This will be removed in a later release.", ReplaceWith("RadioGroup(selected = selected, options = options, onSelect = onSelect, modifier = modifier, label = label, orientation = orientation, enabled = enabled, interactionSource = interactionSource, styledLabel = styledLabel, fillWidth = fillWidth, shape = shape, icon = icon, activation = activation)", "org.polyfrost.design.ui.components.RadioGroup"))
@ExperimentalOneConfigUiApi
@Composable
public fun <T> RadioGroup(
    selected: T,
    options: List<T>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    orientation: Orientation = Orientation.Vertical,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    styledLabel: ((T) -> AnnotatedString)? = null,
    fillWidth: Boolean = false,
    shape: Shape = OneConfigTheme.current.shapes.field,
    icon: ((T) -> String?)? = null,
    activation: TabActivation = TabActivation.Automatic,
) {
    KitRadioGroup(selected = selected, options = options, onSelect = onSelect, modifier = modifier, label = label, orientation = orientation, enabled = enabled, interactionSource = interactionSource, styledLabel = styledLabel, fillWidth = fillWidth, shape = shape, icon = icon, activation = activation.toKit())
}
