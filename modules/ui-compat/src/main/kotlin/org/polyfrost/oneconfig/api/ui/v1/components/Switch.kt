@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.Switch as KitSwitch
import org.polyfrost.design.ui.components.SwitchDefaults as KitSwitchDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SwitchDefaults. This will be removed in a later release.", ReplaceWith("SwitchDefaults", "org.polyfrost.design.ui.components.SwitchDefaults"))
@ExperimentalOneConfigUiApi
public object SwitchDefaults {
    public val trackWidth: Dp
        get() = KitSwitchDefaults.trackWidth

    public val trackHeight: Dp
        get() = KitSwitchDefaults.trackHeight

    public val thumbInset: Dp
        get() = KitSwitchDefaults.thumbInset

    public val trackColor: Color
        @Composable get() = KitSwitchDefaults.trackColor
}

@ExperimentalOneConfigUiApi
@Composable
@Deprecated("Kept for binary compatibility, use the overload with mixed", level = DeprecationLevel.HIDDEN)
public fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    label: String? = null,
    trackColor: Color = Color.Unspecified,
    stateLabel: Boolean = true,
) {
    Switch(checked, onCheckedChange, modifier, enabled, interactionSource, label, trackColor, stateLabel, mixed = false)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Switch. This will be removed in a later release.", ReplaceWith("Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled, interactionSource = interactionSource, label = label, trackColor = trackColor, stateLabel = stateLabel, mixed = mixed)", "org.polyfrost.design.ui.components.Switch"))
@ExperimentalOneConfigUiApi
@Composable
public fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    label: String? = null,
    trackColor: Color = Color.Unspecified,
    stateLabel: Boolean = true,
    mixed: Boolean = false,
) {
    KitSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled, interactionSource = interactionSource, label = label, trackColor = trackColor, stateLabel = stateLabel, mixed = mixed)
}
