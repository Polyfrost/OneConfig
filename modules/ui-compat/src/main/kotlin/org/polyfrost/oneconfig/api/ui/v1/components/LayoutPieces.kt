@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.design.ui.components.Badge as KitBadge
import org.polyfrost.design.ui.components.BadgeDefaults as KitBadgeDefaults
import org.polyfrost.design.ui.components.CenteredPanel as KitCenteredPanel
import org.polyfrost.design.ui.components.Divider as KitDivider
import org.polyfrost.design.ui.components.KeyValueRow as KitKeyValueRow
import org.polyfrost.design.ui.components.PageScaffold as KitPageScaffold
import org.polyfrost.design.ui.components.SectionChevron as KitSectionChevron
import org.polyfrost.design.ui.components.SectionHeader as KitSectionHeader
import org.polyfrost.design.ui.components.SectionHeaderDefaults as KitSectionHeaderDefaults
import org.polyfrost.design.ui.components.StatusDot as KitStatusDot
import org.polyfrost.design.ui.components.StatusDotDefaults as KitStatusDotDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.BadgeTone. This will be removed in a later release.", ReplaceWith("BadgeTone", "org.polyfrost.design.ui.components.BadgeTone"))
@ExperimentalOneConfigUiApi
public enum class BadgeTone {
    Neutral,
    Accent,
    Success,
    Warning,
    Danger;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.BadgeStyle. This will be removed in a later release.", ReplaceWith("BadgeStyle", "org.polyfrost.design.ui.components.BadgeStyle"))
@ExperimentalOneConfigUiApi
public enum class BadgeStyle {
    Tint,
    Solid,
    Hairline,
    Tab;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.BadgeDefaults. This will be removed in a later release.", ReplaceWith("BadgeDefaults", "org.polyfrost.design.ui.components.BadgeDefaults"))
@ExperimentalOneConfigUiApi
public object BadgeDefaults {
    public val tabHeight: Dp
        get() = KitBadgeDefaults.tabHeight

    public val iconSize: Dp
        get() = KitBadgeDefaults.iconSize

    public val hairlineWidth: Dp
        get() = KitBadgeDefaults.hairlineWidth
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.BadgeColors. This will be removed in a later release.", ReplaceWith("BadgeColors", "org.polyfrost.design.ui.components.BadgeColors"))
@ExperimentalOneConfigUiApi
public class BadgeColors(
    public val container: Color = Color.Unspecified,
    public val content: Color = Color.Unspecified,
    public val border: Color = Color.Unspecified,
) {
    override fun equals(other: Any?): Boolean =
        other is BadgeColors && other.container == container && other.content == content && other.border == border

    override fun hashCode(): Int = (container.hashCode() * 31 + content.hashCode()) * 31 + border.hashCode()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.StatusDotDefaults. This will be removed in a later release.", ReplaceWith("StatusDotDefaults", "org.polyfrost.design.ui.components.StatusDotDefaults"))
@ExperimentalOneConfigUiApi
public object StatusDotDefaults {
    public val size: Dp
        get() = KitStatusDotDefaults.size
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SectionHeaderDefaults. This will be removed in a later release.", ReplaceWith("SectionHeaderDefaults", "org.polyfrost.design.ui.components.SectionHeaderDefaults"))
@ExperimentalOneConfigUiApi
public object SectionHeaderDefaults {
    public val iconSize: Dp
        get() = KitSectionHeaderDefaults.iconSize

    public val chevronSize: Dp
        get() = KitSectionHeaderDefaults.chevronSize

    public val labelStyle: TextStyle
        @Composable get() = KitSectionHeaderDefaults.labelStyle
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.StatusDot. This will be removed in a later release.", ReplaceWith("StatusDot(tone = tone, modifier = modifier, size = size, glow = glow, onAccent = onAccent, contentDescription = contentDescription)", "org.polyfrost.design.ui.components.StatusDot"))
@ExperimentalOneConfigUiApi
@Composable
public fun StatusDot(
    tone: BadgeTone = BadgeTone.Accent,
    modifier: Modifier = Modifier,
    size: Dp = StatusDotDefaults.size,
    glow: Boolean = false,
    onAccent: Boolean = false,
    contentDescription: String? = null,
) {
    KitStatusDot(tone = tone.toKit(), modifier = modifier, size = size, glow = glow, onAccent = onAccent, contentDescription = contentDescription)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Badge. This will be removed in a later release.", ReplaceWith("Badge(text = text, modifier = modifier, tone = tone, overImage = overImage, style = style, icon = icon, dot = dot, contentDescription = contentDescription, colors = colors, shape = shape, labelStyle = labelStyle, contentPadding = contentPadding)", "org.polyfrost.design.ui.components.Badge"))
@ExperimentalOneConfigUiApi
@Composable
public fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.Neutral,
    overImage: Boolean = false,
    style: BadgeStyle = BadgeStyle.Tint,
    icon: String? = null,
    dot: Boolean = overImage && tone != BadgeTone.Neutral && style == BadgeStyle.Tint,
    contentDescription: String? = null,
    colors: BadgeColors? = null,
    shape: Shape? = null,
    labelStyle: TextStyle? = null,
    contentPadding: PaddingValues? = null,
) {
    KitBadge(text = text, modifier = modifier, tone = tone.toKit(), overImage = overImage, style = style.toKit(), icon = icon, dot = dot, contentDescription = contentDescription, colors = colors?.toKit(), shape = shape, labelStyle = labelStyle, contentPadding = contentPadding)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SectionHeader. This will be removed in a later release.", ReplaceWith("SectionHeader(text = text, modifier = modifier, eyebrow = eyebrow, icon = icon, count = count, expanded = expanded, onToggle = onToggle, rule = rule, contentPadding = contentPadding, interactionSource = interactionSource, textStyle = textStyle, color = color, hoverColor = hoverColor, uppercase = uppercase, iconSize = iconSize, title = title, trailing = trailing)", "org.polyfrost.design.ui.components.SectionHeader"))
@ExperimentalOneConfigUiApi
@Composable
public fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    eyebrow: Boolean = true,
    icon: String? = null,
    count: Int? = null,
    expanded: Boolean? = null,
    onToggle: (() -> Unit)? = null,
    rule: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(vertical = OneConfigTheme.current.spacing.xs),
    interactionSource: MutableInteractionSource? = null,
    textStyle: TextStyle? = null,
    color: Color = Color.Unspecified,
    hoverColor: Color = Color.Unspecified,
    uppercase: Boolean = eyebrow,
    iconSize: Dp = SectionHeaderDefaults.iconSize,
    title: (@Composable RowScope.(style: TextStyle, color: Color) -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    KitSectionHeader(text = text, modifier = modifier, eyebrow = eyebrow, icon = icon, count = count, expanded = expanded, onToggle = onToggle, rule = rule, contentPadding = contentPadding, interactionSource = interactionSource, textStyle = textStyle, color = color, hoverColor = hoverColor, uppercase = uppercase, iconSize = iconSize, title = title, trailing = trailing)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SectionChevron. This will be removed in a later release.", ReplaceWith("SectionChevron(expanded = expanded, modifier = modifier)", "org.polyfrost.design.ui.components.SectionChevron"))
@ExperimentalOneConfigUiApi
@Composable
public fun SectionChevron(
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    KitSectionChevron(expanded = expanded, modifier = modifier)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Divider. This will be removed in a later release.", ReplaceWith("Divider(modifier = modifier, vertical = vertical)", "org.polyfrost.design.ui.components.Divider"))
@ExperimentalOneConfigUiApi
@Composable
public fun Divider(
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
) {
    KitDivider(modifier = modifier, vertical = vertical)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.KeyValueRow. This will be removed in a later release.", ReplaceWith("KeyValueRow(label = label, value = value, modifier = modifier, maxValueLines = maxValueLines, stacked = stacked)", "org.polyfrost.design.ui.components.KeyValueRow"))
@ExperimentalOneConfigUiApi
@Composable
public fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    maxValueLines: Int = Int.MAX_VALUE,
    stacked: Boolean = false,
) {
    KitKeyValueRow(label = label, value = value, modifier = modifier, maxValueLines = maxValueLines, stacked = stacked)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.PageScaffold. This will be removed in a later release.", ReplaceWith("PageScaffold(modifier = modifier, toolbar = toolbar, sidePanel = sidePanel, sidePanelWidth = sidePanelWidth, content = content)", "org.polyfrost.design.ui.components.PageScaffold"))
@ExperimentalOneConfigUiApi
@Composable
public fun PageScaffold(
    modifier: Modifier = Modifier,
    toolbar: (@Composable RowScope.() -> Unit)? = null,
    sidePanel: (@Composable () -> Unit)? = null,
    sidePanelWidth: Dp = 320.dp,
    content: @Composable () -> Unit,
) {
    KitPageScaffold(modifier = modifier, toolbar = toolbar, sidePanel = sidePanel, sidePanelWidth = sidePanelWidth, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.CenteredPanelSurface. This will be removed in a later release.", ReplaceWith("CenteredPanelSurface", "org.polyfrost.design.ui.components.CenteredPanelSurface"))
@ExperimentalOneConfigUiApi
public enum class CenteredPanelSurface {
    Popup,
    Card,
    Sidebar;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.CenteredPanel. This will be removed in a later release.", ReplaceWith("CenteredPanel(modifier = modifier, width = width, scrollable = scrollable, maxHeight = maxHeight, surface = surface, contentPadding = contentPadding, content = content)", "org.polyfrost.design.ui.components.CenteredPanel"))
@ExperimentalOneConfigUiApi
@Composable
public fun CenteredPanel(
    modifier: Modifier = Modifier,
    width: Dp = 650.dp,
    scrollable: Boolean = true,
    maxHeight: Dp = Dp.Unspecified,
    surface: CenteredPanelSurface = CenteredPanelSurface.Popup,
    contentPadding: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitCenteredPanel(modifier = modifier, width = width, scrollable = scrollable, maxHeight = maxHeight, surface = surface.toKit(), contentPadding = contentPadding, content = content)
}
