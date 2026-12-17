@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.design.ui.components.MasterDetailDefaults as KitMasterDetailDefaults
import org.polyfrost.design.ui.components.MasterDetailLayout as KitMasterDetailLayout
import org.polyfrost.design.ui.components.PanelHeader as KitPanelHeader
import org.polyfrost.design.ui.components.PanelHeaderDefaults as KitPanelHeaderDefaults
import org.polyfrost.design.ui.components.PanelSection as KitPanelSection

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.PanelHeaderDefaults. This will be removed in a later release.", ReplaceWith("PanelHeaderDefaults", "org.polyfrost.design.ui.components.PanelHeaderDefaults"))
@ExperimentalOneConfigUiApi
public object PanelHeaderDefaults {
    public val iconSize: Dp
        get() = KitPanelHeaderDefaults.iconSize
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.PanelHeader. This will be removed in a later release.", ReplaceWith("PanelHeader(title = title, modifier = modifier, icon = icon, subtitle = subtitle, onClose = onClose, closeLabel = closeLabel, onBack = onBack, backLabel = backLabel, iconTint = iconTint, titleStyle = titleStyle, actions = actions, primaryAction = primaryAction, leading = leading, spacing = spacing, titleWeight = titleWeight)", "org.polyfrost.design.ui.components.PanelHeader"))
@ExperimentalOneConfigUiApi
@Composable
public fun PanelHeader(
    title: String? = null,
    modifier: Modifier = Modifier,
    icon: String? = null,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    closeLabel: String = layoutString("oneconfig.ui.panel.close", "Close"),
    onBack: (() -> Unit)? = null,
    backLabel: String? = null,
    iconTint: Color = OneConfigTheme.accent,
    titleStyle: TextStyle = OneConfigTheme.typography.titleMedium,
    actions: (@Composable RowScope.() -> Unit)? = null,
    primaryAction: (@Composable RowScope.() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    spacing: Dp? = null,
    titleWeight: Boolean = true,
) {
    KitPanelHeader(title = title, modifier = modifier, icon = icon, subtitle = subtitle, onClose = onClose, closeLabel = closeLabel, onBack = onBack, backLabel = backLabel, iconTint = iconTint, titleStyle = titleStyle, actions = actions, primaryAction = primaryAction, leading = leading, spacing = spacing, titleWeight = titleWeight)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.PanelHeader. This will be removed in a later release.", ReplaceWith("PanelHeader(title = title, modifier = modifier, icon = icon, subtitle = subtitle, onClose = onClose, closeLabel = closeLabel, onBack = onBack, backLabel = backLabel, iconTint = iconTint, titleStyle = titleStyle, actions = actions, primaryAction = primaryAction, leading = leading, spacing = spacing, titleWeight = titleWeight)", "org.polyfrost.design.ui.components.PanelHeader"))
@ExperimentalOneConfigUiApi
@Composable
public fun PanelHeader(
    title: AnnotatedString?,
    modifier: Modifier = Modifier,
    icon: String? = null,
    subtitle: AnnotatedString? = null,
    onClose: (() -> Unit)? = null,
    closeLabel: String = layoutString("oneconfig.ui.panel.close", "Close"),
    onBack: (() -> Unit)? = null,
    backLabel: String? = null,
    iconTint: Color = OneConfigTheme.accent,
    titleStyle: TextStyle = OneConfigTheme.typography.titleMedium,
    actions: (@Composable RowScope.() -> Unit)? = null,
    primaryAction: (@Composable RowScope.() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    spacing: Dp? = null,
    titleWeight: Boolean = true,
) {
    KitPanelHeader(title = title, modifier = modifier, icon = icon, subtitle = subtitle, onClose = onClose, closeLabel = closeLabel, onBack = onBack, backLabel = backLabel, iconTint = iconTint, titleStyle = titleStyle, actions = actions, primaryAction = primaryAction, leading = leading, spacing = spacing, titleWeight = titleWeight)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.PanelSection. This will be removed in a later release.", ReplaceWith("PanelSection(title = title, modifier = modifier, icon = icon, trailing = trailing, content = content)", "org.polyfrost.design.ui.components.PanelSection"))
@ExperimentalOneConfigUiApi
@Composable
public fun PanelSection(
    title: String,
    modifier: Modifier = Modifier,
    icon: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitPanelSection(title = title, modifier = modifier, icon = icon, trailing = trailing, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.PaneSide. This will be removed in a later release.", ReplaceWith("PaneSide", "org.polyfrost.design.ui.components.PaneSide"))
@ExperimentalOneConfigUiApi
public enum class PaneSide {
    Start,
    End;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MasterDetailDefaults. This will be removed in a later release.", ReplaceWith("MasterDetailDefaults", "org.polyfrost.design.ui.components.MasterDetailDefaults"))
@ExperimentalOneConfigUiApi
public object MasterDetailDefaults {
    public val listWidth: Dp
        get() = KitMasterDetailDefaults.listWidth

    public val stackedListHeight: Dp
        get() = KitMasterDetailDefaults.stackedListHeight
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MasterDetailLayout. This will be removed in a later release.", ReplaceWith("MasterDetailLayout(list = list, detail = detail, modifier = modifier, listWidth = listWidth, listSide = listSide, detailWidth = detailWidth, gap = gap, divider = divider, stackBelow = stackBelow, stackedListHeight = stackedListHeight)", "org.polyfrost.design.ui.components.MasterDetailLayout"))
@ExperimentalOneConfigUiApi
@Composable
public fun MasterDetailLayout(
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    listWidth: Dp = MasterDetailDefaults.listWidth,
    listSide: PaneSide = PaneSide.Start,
    detailWidth: Dp = Dp.Unspecified,
    gap: Dp = OneConfigTheme.current.spacing.xl,
    divider: Boolean = false,
    stackBelow: Dp = Dp.Unspecified,
    stackedListHeight: Dp = MasterDetailDefaults.stackedListHeight,
) {
    KitMasterDetailLayout(list = list, detail = detail, modifier = modifier, listWidth = listWidth, listSide = listSide.toKit(), detailWidth = detailWidth, gap = gap, divider = divider, stackBelow = stackBelow, stackedListHeight = stackedListHeight)
}
