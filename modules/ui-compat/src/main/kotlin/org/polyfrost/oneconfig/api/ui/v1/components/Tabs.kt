@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.api.ui.v1.page.translate
import org.polyfrost.design.ui.components.SegmentedChips as KitSegmentedChips
import org.polyfrost.design.ui.components.TabRow as KitTabRow

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TabStyle. This will be removed in a later release.", ReplaceWith("TabStyle", "org.polyfrost.design.ui.components.TabStyle"))
@ExperimentalOneConfigUiApi
public enum class TabStyle {
    Pill,
    Underline,
    Segmented,
    Chips;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TabBadgePlacement. This will be removed in a later release.", ReplaceWith("TabBadgePlacement", "org.polyfrost.design.ui.components.TabBadgePlacement"))
@ExperimentalOneConfigUiApi
public enum class TabBadgePlacement {
    Inline,
    Corner,
    Count;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TabActivation. This will be removed in a later release.", ReplaceWith("TabActivation", "org.polyfrost.design.ui.components.TabActivation"))
@ExperimentalOneConfigUiApi
public enum class TabActivation {
    Automatic,
    Manual;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TabItem. This will be removed in a later release.", ReplaceWith("TabItem", "org.polyfrost.design.ui.components.TabItem"))
@ExperimentalOneConfigUiApi
public class TabItem<T>(
    public val value: T,
    label: PageText,
    public val icon: String? = null,
    public val enabled: Boolean = true,
    public val badge: String? = null,
    public val iconPainter: Painter? = null,
    public val size: ControlSize? = null,
    public val interactionSource: MutableInteractionSource? = null,
    public val tooltip: String? = null,
    public val modifier: Modifier = Modifier,
    public val badgeDescription: String? = null,
) {
    @JvmOverloads
    public constructor(
        value: T,
        label: String,
        icon: String? = null,
        enabled: Boolean = true,
        badge: String? = null,
        iconPainter: Painter? = null,
        size: ControlSize? = null,
        interactionSource: MutableInteractionSource? = null,
        tooltip: String? = null,
        modifier: Modifier = Modifier,
        badgeDescription: String? = null,
    ) : this(value, PageText.literal(label), icon, enabled, badge, iconPainter, size, interactionSource, tooltip, modifier, badgeDescription)

    public val labelText: PageText = label

    public val label: String get() = labelText.translate()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.TabRow. This will be removed in a later release.", ReplaceWith("TabRow(tabs = tabs, selected = selected, onSelect = onSelect, modifier = modifier, style = style, size = size, fill = fill, enabled = enabled, interactionSource = interactionSource, tooltipPlacement = tooltipPlacement, sound = sound, onDeselect = onDeselect, track = track, underlineWidth = underlineWidth, badgePlacement = badgePlacement, activation = activation, underlineThickness = underlineThickness, slide = slide)", "org.polyfrost.design.ui.components.TabRow"))
@ExperimentalOneConfigUiApi
@Composable
public fun <T> TabRow(
    tabs: List<TabItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    style: TabStyle = TabStyle.Pill,
    size: ControlSize = ControlSize.Regular,
    fill: Boolean = true,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    tooltipPlacement: TooltipPlacement = TooltipDefaults.placement,
    sound: UiSound? = UiSound.Click,
    onDeselect: ((T) -> Unit)? = null,
    track: Boolean = true,
    underlineWidth: Dp? = null,
    badgePlacement: TabBadgePlacement = TabBadgePlacement.Inline,
    activation: TabActivation = TabActivation.Automatic,
    underlineThickness: Dp? = null,
    slide: Boolean = false,
) {
    KitTabRow(tabs = tabs.map { it.toKit() }, selected = selected, onSelect = onSelect, modifier = modifier, style = style.toKit(), size = size.toKit(), fill = fill, enabled = enabled, interactionSource = interactionSource, tooltipPlacement = tooltipPlacement.toKit(), sound = sound?.toKit(), onDeselect = onDeselect, track = track, underlineWidth = underlineWidth, badgePlacement = badgePlacement.toKit(), activation = activation.toKit(), underlineThickness = underlineThickness, slide = slide)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SegmentedChips. This will be removed in a later release.", ReplaceWith("SegmentedChips(options = options, selected = selected, onSelect = onSelect, modifier = modifier, label = label, enabled = enabled, size = size)", "org.polyfrost.design.ui.components.SegmentedChips"))
@ExperimentalOneConfigUiApi
@Composable
public fun <T> SegmentedChips(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    enabled: Boolean = true,
    size: ControlSize = ChipDefaults.size,
) {
    KitSegmentedChips(options = options, selected = selected, onSelect = onSelect, modifier = modifier, label = label, enabled = enabled, size = size.toKit())
}
