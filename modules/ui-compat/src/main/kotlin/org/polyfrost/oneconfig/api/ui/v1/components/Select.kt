@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.MultiSelect as KitMultiSelect
import org.polyfrost.design.ui.components.Select as KitSelect
import org.polyfrost.design.ui.components.SelectDefaults as KitSelectDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SelectDefaults. This will be removed in a later release.", ReplaceWith("SelectDefaults", "org.polyfrost.design.ui.components.SelectDefaults"))
@ExperimentalOneConfigUiApi
public object SelectDefaults {
    public val minWidth: Dp
        get() = KitSelectDefaults.minWidth

    public val horizontalPadding: Dp
        get() = KitSelectDefaults.horizontalPadding

    public val leadingLabelSpacing: Dp
        get() = KitSelectDefaults.leadingLabelSpacing

    public const val MAX_NAMED: Int = 2
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SelectValueAlignment. This will be removed in a later release.", ReplaceWith("SelectValueAlignment", "org.polyfrost.design.ui.components.SelectValueAlignment"))
@ExperimentalOneConfigUiApi
public enum class SelectValueAlignment {
    Start,
    End;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SelectOpenStyle. This will be removed in a later release.", ReplaceWith("SelectOpenStyle", "org.polyfrost.design.ui.components.SelectOpenStyle"))
@ExperimentalOneConfigUiApi
public enum class SelectOpenStyle {
    Tint,
    Accent;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Select. This will be removed in a later release.", ReplaceWith("Select(selected = selected, options = options, onSelect = onSelect, modifier = modifier, label = label, enabled = enabled, placeholder = placeholder, size = size, interactionSource = interactionSource, styledLabel = styledLabel, contentDescription = contentDescription, placement = placement, leadingLabel = leadingLabel, valueAlignment = valueAlignment, openStyle = openStyle, popupSounds = popupSounds)", "org.polyfrost.design.ui.components.Select"))
@ExperimentalOneConfigUiApi
@Composable
public fun <T> Select(
    selected: T,
    options: List<T>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    enabled: Boolean = true,
    placeholder: String? = null,
    size: ControlSize = ControlSize.Regular,
    interactionSource: MutableInteractionSource? = null,
    styledLabel: ((T) -> AnnotatedString)? = null,
    contentDescription: String? = null,
    placement: Placement = Placement.BelowStart,
    leadingLabel: String? = null,
    valueAlignment: SelectValueAlignment = SelectValueAlignment.Start,
    openStyle: SelectOpenStyle = SelectOpenStyle.Tint,
    popupSounds: Boolean = LocalPopupSounds.current,
) {
    KitSelect(selected = selected, options = options, onSelect = onSelect, modifier = modifier, label = label, enabled = enabled, placeholder = placeholder, size = size.toKit(), interactionSource = interactionSource, styledLabel = styledLabel, contentDescription = contentDescription, placement = placement.toKit(), leadingLabel = leadingLabel, valueAlignment = valueAlignment.toKit(), openStyle = openStyle.toKit(), popupSounds = popupSounds)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MultiSelect. This will be removed in a later release.", ReplaceWith("MultiSelect(selected = selected, options = options, onChange = onChange, modifier = modifier, label = label, enabled = enabled, interactionSource = interactionSource, styledLabel = styledLabel, contentDescription = contentDescription, popupSounds = popupSounds)", "org.polyfrost.design.ui.components.MultiSelect"))
@ExperimentalOneConfigUiApi
@Composable
public fun <T> MultiSelect(
    selected: Set<T>,
    options: List<T>,
    onChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    styledLabel: ((T) -> AnnotatedString)? = null,
    contentDescription: String? = null,
    popupSounds: Boolean = LocalPopupSounds.current,
) {
    KitMultiSelect(selected = selected, options = options, onChange = onChange, modifier = modifier, label = label, enabled = enabled, interactionSource = interactionSource, styledLabel = styledLabel, contentDescription = contentDescription, popupSounds = popupSounds)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MultiSelect. This will be removed in a later release.", ReplaceWith("MultiSelect(selected = selected, options = options, onChange = onChange, modifier = modifier, label = label, enabled = enabled, interactionSource = interactionSource, styledLabel = styledLabel, selectAll = selectAll, contentDescription = contentDescription, popupSounds = popupSounds)", "org.polyfrost.design.ui.components.MultiSelect"))
@ExperimentalOneConfigUiApi
@Composable
public fun <T> MultiSelect(
    selected: Set<T>,
    options: List<T>,
    onChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    styledLabel: ((T) -> AnnotatedString)? = null,
    selectAll: Boolean,
    contentDescription: String? = null,
    popupSounds: Boolean = LocalPopupSounds.current,
) {
    KitMultiSelect(selected = selected, options = options, onChange = onChange, modifier = modifier, label = label, enabled = enabled, interactionSource = interactionSource, styledLabel = styledLabel, selectAll = selectAll, contentDescription = contentDescription, popupSounds = popupSounds)
}
