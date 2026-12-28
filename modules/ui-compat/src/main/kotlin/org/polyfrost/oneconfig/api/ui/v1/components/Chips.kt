@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalVersionOverloading::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.A11yRole
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.Chip as KitChip
import org.polyfrost.design.ui.components.ChipDefaults as KitChipDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ChipDefaults. This will be removed in a later release.", ReplaceWith("ChipDefaults", "org.polyfrost.design.ui.components.ChipDefaults"))
@ExperimentalOneConfigUiApi
public object ChipDefaults {
    public val size: ControlSize
        get() = KitChipDefaults.size.toOld()

    public const val HOVER_ACCENT_ALPHA: Float = 0.5f

    public val shape: Shape
        @Composable get() = KitChipDefaults.shape

    public val indication: ControlIndication
        get() = KitChipDefaults.indication.toOld()

    public fun contentSpacing(
        size: ControlSize,
    ): Dp = KitChipDefaults.contentSpacing(size = size.toKit())

    public fun horizontalPadding(
        size: ControlSize,
    ): Dp = KitChipDefaults.horizontalPadding(size = size.toKit())

    public fun fontSize(
        size: ControlSize,
    ): TextUnit = KitChipDefaults.fontSize(size = size.toKit())

    public fun iconSize(
        size: ControlSize,
    ): Dp = KitChipDefaults.iconSize(size = size.toKit())

    public val fill: Color
        @Composable get() = KitChipDefaults.fill

    @Composable
    public fun contentColor(
        selected: Boolean,
    ): Color = KitChipDefaults.contentColor(selected = selected)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Chip. This will be removed in a later release.", ReplaceWith("Chip(label = label, selected = selected, onClick = onClick, modifier = modifier, icon = icon, enabled = enabled, size = size, role = role, contentDescription = contentDescription, leading = leading, trailing = trailing, interactionSource = interactionSource, sound = sound)", "org.polyfrost.design.ui.components.Chip"))
@ExperimentalOneConfigUiApi
@Composable
public fun Chip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    @IntroducedAt("1.8.0") icon: String? = null,
    @IntroducedAt("1.8.0") enabled: Boolean = true,
    @IntroducedAt("1.8.0") size: ControlSize = ChipDefaults.size,
    @IntroducedAt("1.8.0") role: A11yRole = A11yRole.Button,
    @IntroducedAt("1.8.0") contentDescription: String? = null,
    @IntroducedAt("1.8.0") leading: (@Composable () -> Unit)? = null,
    @IntroducedAt("1.8.0") trailing: (@Composable () -> Unit)? = null,
    @IntroducedAt("1.8.0") interactionSource: MutableInteractionSource? = null,
    @IntroducedAt("1.8.0") sound: UiSound? = UiSound.Click,
) {
    KitChip(label = label, selected = selected, onClick = onClick, modifier = modifier, icon = icon, enabled = enabled, size = size.toKit(), role = role.toKit(), contentDescription = contentDescription, leading = leading, trailing = trailing, interactionSource = interactionSource, sound = sound?.toKit())
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Chip(label: String, selected: Boolean, icon: String?, onClick: () -> Unit) {
    Chip(label, selected, onClick, Modifier, icon = icon)
}
