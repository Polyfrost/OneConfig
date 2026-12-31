@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalDesignUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.internal.compat

import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.A11yRole
import org.polyfrost.oneconfig.api.ui.v1.components.ArrowDirection
import org.polyfrost.oneconfig.api.ui.v1.components.BadgeColors
import org.polyfrost.oneconfig.api.ui.v1.components.BadgeStyle
import org.polyfrost.oneconfig.api.ui.v1.components.BadgeTone
import org.polyfrost.oneconfig.api.ui.v1.components.CardBorder
import org.polyfrost.oneconfig.api.ui.v1.components.CardSelectionStyle
import org.polyfrost.oneconfig.api.ui.v1.components.CenteredPanelSurface
import org.polyfrost.oneconfig.api.ui.v1.components.ConfirmRequest
import org.polyfrost.oneconfig.api.ui.v1.components.ContextMenuState
import org.polyfrost.oneconfig.api.ui.v1.components.ControlIndication
import org.polyfrost.oneconfig.api.ui.v1.components.ControlMetrics
import org.polyfrost.oneconfig.api.ui.v1.components.ControlSize
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle
import org.polyfrost.oneconfig.api.ui.v1.components.DialogButtonLayout
import org.polyfrost.oneconfig.api.ui.v1.components.FieldState
import org.polyfrost.oneconfig.api.ui.v1.components.GridReorderState
import org.polyfrost.oneconfig.api.ui.v1.components.HoverState
import org.polyfrost.oneconfig.api.ui.v1.components.IconButtonStyle
import org.polyfrost.oneconfig.api.ui.v1.components.ItemSelectionStyle
import org.polyfrost.oneconfig.api.ui.v1.components.LoadState
import org.polyfrost.oneconfig.api.ui.v1.components.MenuAction
import org.polyfrost.oneconfig.api.ui.v1.components.MenuCustomItem
import org.polyfrost.oneconfig.api.ui.v1.components.MenuEntry
import org.polyfrost.oneconfig.api.ui.v1.components.MenuHeading
import org.polyfrost.oneconfig.api.ui.v1.components.MenuIconRow
import org.polyfrost.oneconfig.api.ui.v1.components.MenuItemSize
import org.polyfrost.oneconfig.api.ui.v1.components.MenuRadioGroup
import org.polyfrost.oneconfig.api.ui.v1.components.MenuSeparator
import org.polyfrost.oneconfig.api.ui.v1.components.MouseGesture
import org.polyfrost.oneconfig.api.ui.v1.components.NavItemState
import org.polyfrost.oneconfig.api.ui.v1.components.OverlayLayer
import org.polyfrost.oneconfig.api.ui.v1.components.OverlayTone
import org.polyfrost.oneconfig.api.ui.v1.components.PaneSide
import org.polyfrost.oneconfig.api.ui.v1.components.Placement
import org.polyfrost.oneconfig.api.ui.v1.components.RadialMenuInput
import org.polyfrost.oneconfig.api.ui.v1.components.RadialMenuItem
import org.polyfrost.oneconfig.api.ui.v1.components.RadialMenuSounds
import org.polyfrost.oneconfig.api.ui.v1.components.RadialMenuState
import org.polyfrost.oneconfig.api.ui.v1.components.ReorderState
import org.polyfrost.oneconfig.api.ui.v1.components.SelectOpenStyle
import org.polyfrost.oneconfig.api.ui.v1.components.SelectValueAlignment
import org.polyfrost.oneconfig.api.ui.v1.components.SelectionRingTone
import org.polyfrost.oneconfig.api.ui.v1.components.ShapeToken
import org.polyfrost.oneconfig.api.ui.v1.components.Shortcut
import org.polyfrost.oneconfig.api.ui.v1.components.ShortcutGroup
import org.polyfrost.oneconfig.api.ui.v1.components.ShortcutInput
import org.polyfrost.oneconfig.api.ui.v1.components.ShortcutSheetDensity
import org.polyfrost.oneconfig.api.ui.v1.components.StatusMessage
import org.polyfrost.oneconfig.api.ui.v1.components.SurfaceKind
import org.polyfrost.oneconfig.api.ui.v1.components.TabActivation
import org.polyfrost.oneconfig.api.ui.v1.components.TabBadgePlacement
import org.polyfrost.oneconfig.api.ui.v1.components.TabStyle
import org.polyfrost.oneconfig.api.ui.v1.components.ToastHandle
import org.polyfrost.oneconfig.api.ui.v1.components.ToastStyle
import org.polyfrost.oneconfig.api.ui.v1.components.ToggleControl
import org.polyfrost.oneconfig.api.ui.v1.components.TooltipPlacement
import org.polyfrost.oneconfig.api.ui.v1.components.UiSound
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigShapes
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigSpacing
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTypography
import org.polyfrost.oneconfig.api.ui.v1.theme.ThemeBuilder
import org.polyfrost.oneconfig.api.ui.v1.theme.ThemeStyle
import org.polyfrost.design.ui.a11y.A11yRole as KitA11yRole
import org.polyfrost.design.ui.components.ArrowDirection as KitArrowDirection
import org.polyfrost.design.ui.components.BadgeColors as KitBadgeColors
import org.polyfrost.design.ui.components.BadgeStyle as KitBadgeStyle
import org.polyfrost.design.ui.components.BadgeTone as KitBadgeTone
import org.polyfrost.design.ui.components.CardBorder as KitCardBorder
import org.polyfrost.design.ui.components.CardSelectionStyle as KitCardSelectionStyle
import org.polyfrost.design.ui.components.CenteredPanelSurface as KitCenteredPanelSurface
import org.polyfrost.design.ui.components.ConfirmRequest as KitConfirmRequest
import org.polyfrost.design.ui.components.ContextMenuState as KitContextMenuState
import org.polyfrost.design.ui.components.ControlIndication as KitControlIndication
import org.polyfrost.design.ui.components.ControlMetrics as KitControlMetrics
import org.polyfrost.design.ui.components.ControlSize as KitControlSize
import org.polyfrost.design.ui.components.ControlStyle as KitControlStyle
import org.polyfrost.design.ui.components.DialogButtonLayout as KitDialogButtonLayout
import org.polyfrost.design.ui.components.FieldState as KitFieldState
import org.polyfrost.design.ui.components.GridReorderState as KitGridReorderState
import org.polyfrost.design.ui.components.HoverState as KitHoverState
import org.polyfrost.design.ui.components.IconButtonStyle as KitIconButtonStyle
import org.polyfrost.design.ui.components.ItemSelectionStyle as KitItemSelectionStyle
import org.polyfrost.design.ui.components.LoadState as KitLoadState
import org.polyfrost.design.ui.components.MenuAction as KitMenuAction
import org.polyfrost.design.ui.components.MenuCustomItem as KitMenuCustomItem
import org.polyfrost.design.ui.components.MenuEntry as KitMenuEntry
import org.polyfrost.design.ui.components.MenuHeading as KitMenuHeading
import org.polyfrost.design.ui.components.MenuIconRow as KitMenuIconRow
import org.polyfrost.design.ui.components.MenuItemSize as KitMenuItemSize
import org.polyfrost.design.ui.components.MenuRadioGroup as KitMenuRadioGroup
import org.polyfrost.design.ui.components.MenuSeparator as KitMenuSeparator
import org.polyfrost.design.ui.components.MouseGesture as KitMouseGesture
import org.polyfrost.design.ui.components.NavItemState as KitNavItemState
import org.polyfrost.design.ui.components.OverlayLayer as KitOverlayLayer
import org.polyfrost.design.ui.components.OverlayTone as KitOverlayTone
import org.polyfrost.design.ui.components.PaneSide as KitPaneSide
import org.polyfrost.design.ui.components.Placement as KitPlacement
import org.polyfrost.design.ui.components.RadialMenuInput as KitRadialMenuInput
import org.polyfrost.design.ui.components.RadialMenuItem as KitRadialMenuItem
import org.polyfrost.design.ui.components.RadialMenuSounds as KitRadialMenuSounds
import org.polyfrost.design.ui.components.RadialMenuState as KitRadialMenuState
import org.polyfrost.design.ui.components.ReorderState as KitReorderState
import org.polyfrost.design.ui.components.SelectOpenStyle as KitSelectOpenStyle
import org.polyfrost.design.ui.components.SelectValueAlignment as KitSelectValueAlignment
import org.polyfrost.design.ui.components.SelectionRingTone as KitSelectionRingTone
import org.polyfrost.design.ui.components.ShapeToken as KitShapeToken
import org.polyfrost.design.ui.components.Shortcut as KitShortcut
import org.polyfrost.design.ui.components.ShortcutGroup as KitShortcutGroup
import org.polyfrost.design.ui.components.ShortcutInput as KitShortcutInput
import org.polyfrost.design.ui.components.ShortcutSheetDensity as KitShortcutSheetDensity
import org.polyfrost.design.ui.components.StatusMessage as KitStatusMessage
import org.polyfrost.design.ui.components.SurfaceKind as KitSurfaceKind
import org.polyfrost.design.ui.components.TabActivation as KitTabActivation
import org.polyfrost.design.ui.components.TabBadgePlacement as KitTabBadgePlacement
import org.polyfrost.design.ui.components.TabStyle as KitTabStyle
import org.polyfrost.design.ui.components.ToastHandle as KitToastHandle
import org.polyfrost.design.ui.components.ToastStyle as KitToastStyle
import org.polyfrost.design.ui.components.ToggleControl as KitToggleControl
import org.polyfrost.design.ui.components.TooltipPlacement as KitTooltipPlacement
import org.polyfrost.design.ui.components.UiSound as KitUiSound
import org.polyfrost.design.ui.theme.PolyShapes as KitPolyShapes
import org.polyfrost.design.ui.theme.PolySpacing as KitPolySpacing
import org.polyfrost.design.ui.theme.PolyTypography as KitPolyTypography
import org.polyfrost.design.ui.theme.ThemeBuilder as KitThemeBuilder
import org.polyfrost.design.ui.theme.ThemeStyle as KitThemeStyle

private val a11yRoleToKit by lazy { A11yRole.entries.map { KitA11yRole.valueOf(it.name) } }

private val a11yRoleToOld by lazy { KitA11yRole.entries.map { A11yRole.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun A11yRole.toKit(): KitA11yRole = a11yRoleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitA11yRole.toOld(): A11yRole = a11yRoleToOld[ordinal]

private val arrowDirectionToKit by lazy { ArrowDirection.entries.map { KitArrowDirection.valueOf(it.name) } }

private val arrowDirectionToOld by lazy { KitArrowDirection.entries.map { ArrowDirection.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ArrowDirection.toKit(): KitArrowDirection = arrowDirectionToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitArrowDirection.toOld(): ArrowDirection = arrowDirectionToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun BadgeColors.toKit(): KitBadgeColors = KitCompat.kit(this) { KitBadgeColors(container = container, content = content, border = border) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitBadgeColors.toOld(): BadgeColors = KitCompat.old(this) { BadgeColors(container = container, content = content, border = border) }

private val badgeStyleToKit by lazy { BadgeStyle.entries.map { KitBadgeStyle.valueOf(it.name) } }

private val badgeStyleToOld by lazy { KitBadgeStyle.entries.map { BadgeStyle.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun BadgeStyle.toKit(): KitBadgeStyle = badgeStyleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitBadgeStyle.toOld(): BadgeStyle = badgeStyleToOld[ordinal]

private val badgeToneToKit by lazy { BadgeTone.entries.map { KitBadgeTone.valueOf(it.name) } }

private val badgeToneToOld by lazy { KitBadgeTone.entries.map { BadgeTone.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun BadgeTone.toKit(): KitBadgeTone = badgeToneToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitBadgeTone.toOld(): BadgeTone = badgeToneToOld[ordinal]

private val cardBorderToKit by lazy { CardBorder.entries.map { KitCardBorder.valueOf(it.name) } }

private val cardBorderToOld by lazy { KitCardBorder.entries.map { CardBorder.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun CardBorder.toKit(): KitCardBorder = cardBorderToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitCardBorder.toOld(): CardBorder = cardBorderToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun CardSelectionStyle.toKit(): KitCardSelectionStyle = KitCompat.kit(this) { KitCardSelectionStyle(ringWidth = ringWidth, fillAlpha = fillAlpha, gap = gap, ringTone = ringTone.toKit()) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitCardSelectionStyle.toOld(): CardSelectionStyle = KitCompat.old(this) { CardSelectionStyle(ringWidth = ringWidth, fillAlpha = fillAlpha, gap = gap, ringTone = ringTone.toOld()) }

private val centeredPanelSurfaceToKit by lazy { CenteredPanelSurface.entries.map { KitCenteredPanelSurface.valueOf(it.name) } }

private val centeredPanelSurfaceToOld by lazy { KitCenteredPanelSurface.entries.map { CenteredPanelSurface.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun CenteredPanelSurface.toKit(): KitCenteredPanelSurface = centeredPanelSurfaceToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitCenteredPanelSurface.toOld(): CenteredPanelSurface = centeredPanelSurfaceToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ConfirmRequest.toKit(): KitConfirmRequest = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitConfirmRequest.toOld(): ConfirmRequest = KitCompat.old(this) { ConfirmRequest(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ContextMenuState.toKit(): KitContextMenuState = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitContextMenuState.toOld(): ContextMenuState = KitCompat.old(this) { ContextMenuState(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ControlIndication.toKit(): KitControlIndication = KitCompat.kit(this) { KitControlIndication(hoverAlpha = hoverAlpha, pressedAlpha = pressedAlpha, tone = tone.toKit(), layer = layer.toKit(), hoverBorder = hoverBorder, borderWidth = borderWidth) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitControlIndication.toOld(): ControlIndication = KitCompat.old(this) { ControlIndication(hoverAlpha = hoverAlpha, pressedAlpha = pressedAlpha, tone = tone.toOld(), layer = layer.toOld(), hoverBorder = hoverBorder, borderWidth = borderWidth) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ControlMetrics.toKit(): KitControlMetrics = KitCompat.kit(this) { KitControlMetrics(height = height, horizontalPadding = horizontalPadding, fontSize = fontSize, iconSize = iconSize, shape = shape.toKit()) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitControlMetrics.toOld(): ControlMetrics = KitCompat.old(this) { ControlMetrics(height = height, horizontalPadding = horizontalPadding, fontSize = fontSize, iconSize = iconSize, shape = shape.toOld()) }

private val controlSizeToKit by lazy { ControlSize.entries.map { KitControlSize.valueOf(it.name) } }

private val controlSizeToOld by lazy { KitControlSize.entries.map { ControlSize.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ControlSize.toKit(): KitControlSize = controlSizeToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitControlSize.toOld(): ControlSize = controlSizeToOld[ordinal]

private val controlStyleToKit by lazy { ControlStyle.entries.map { KitControlStyle.valueOf(it.name) } }

private val controlStyleToOld by lazy { KitControlStyle.entries.map { ControlStyle.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ControlStyle.toKit(): KitControlStyle = controlStyleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitControlStyle.toOld(): ControlStyle = controlStyleToOld[ordinal]

private val dialogButtonLayoutToKit by lazy { DialogButtonLayout.entries.map { KitDialogButtonLayout.valueOf(it.name) } }

private val dialogButtonLayoutToOld by lazy { KitDialogButtonLayout.entries.map { DialogButtonLayout.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun DialogButtonLayout.toKit(): KitDialogButtonLayout = dialogButtonLayoutToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitDialogButtonLayout.toOld(): DialogButtonLayout = dialogButtonLayoutToOld[ordinal]

private val fieldStateToKit by lazy { FieldState.entries.map { KitFieldState.valueOf(it.name) } }

private val fieldStateToOld by lazy { KitFieldState.entries.map { FieldState.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun FieldState.toKit(): KitFieldState = fieldStateToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitFieldState.toOld(): FieldState = fieldStateToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun GridReorderState.toKit(): KitGridReorderState = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitGridReorderState.toOld(): GridReorderState = KitCompat.old(this) { GridReorderState(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun HoverState.toKit(): KitHoverState = KitCompat.kit(this) { KitHoverState(interactionSource = interactionSource, hovered = hovered) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitHoverState.toOld(): HoverState = KitCompat.old(this) { HoverState(interactionSource = interactionSource, hovered = hovered) }

private val iconButtonStyleToKit by lazy { IconButtonStyle.entries.map { KitIconButtonStyle.valueOf(it.name) } }

private val iconButtonStyleToOld by lazy { KitIconButtonStyle.entries.map { IconButtonStyle.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun IconButtonStyle.toKit(): KitIconButtonStyle = iconButtonStyleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitIconButtonStyle.toOld(): IconButtonStyle = iconButtonStyleToOld[ordinal]

private val itemSelectionStyleToKit by lazy { ItemSelectionStyle.entries.map { KitItemSelectionStyle.valueOf(it.name) } }

private val itemSelectionStyleToOld by lazy { KitItemSelectionStyle.entries.map { ItemSelectionStyle.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ItemSelectionStyle.toKit(): KitItemSelectionStyle = itemSelectionStyleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitItemSelectionStyle.toOld(): ItemSelectionStyle = itemSelectionStyleToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun LoadState.toKit(): KitLoadState = when (this) {
        is LoadState.Idle -> KitLoadState.Idle
        is LoadState.Loading -> KitLoadState.Loading
        is LoadState.Error -> toKit()
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitLoadState.toOld(): LoadState = when (this) {
        is KitLoadState.Idle -> LoadState.Idle
        is KitLoadState.Loading -> LoadState.Loading
        is KitLoadState.Error -> toOld()
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun LoadState.Error.toKit(): KitLoadState.Error = KitCompat.kit(this) { KitLoadState.Error(message = message) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitLoadState.Error.toOld(): LoadState.Error = KitCompat.old(this) { LoadState.Error(message = message) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun MenuCustomItem.toKit(): KitMenuCustomItem = KitCompat.kit(this) { KitMenuCustomItem(content = content) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitMenuCustomItem.toOld(): MenuCustomItem = KitCompat.old(this) { MenuCustomItem(content = content) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun MenuEntry.toKit(): KitMenuEntry = when (this) {
        is MenuAction -> toKit()
        is MenuSeparator -> KitMenuSeparator
        is MenuHeading -> toKit()
        is MenuRadioGroup<*> -> toKit()
        is MenuIconRow -> toKit()
        is MenuCustomItem -> toKit()
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitMenuEntry.toOld(): MenuEntry = when (this) {
        is KitMenuAction -> toOld()
        is KitMenuSeparator -> MenuSeparator
        is KitMenuHeading -> toOld()
        is KitMenuRadioGroup<*> -> toOld()
        is KitMenuIconRow -> toOld()
        is KitMenuCustomItem -> toOld()
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun MenuHeading.toKit(): KitMenuHeading = KitCompat.kit(this) { KitMenuHeading(text = text) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitMenuHeading.toOld(): MenuHeading = KitCompat.old(this) { MenuHeading(text = text) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun MenuIconRow.toKit(): KitMenuIconRow = KitCompat.kit(this) { KitMenuIconRow(items = MappedList(items) { it.toKit() }) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitMenuIconRow.toOld(): MenuIconRow = KitCompat.old(this) { MenuIconRow(items = MappedList(items) { it.toOld() }) }

private val menuItemSizeToKit by lazy { MenuItemSize.entries.map { KitMenuItemSize.valueOf(it.name) } }

private val menuItemSizeToOld by lazy { KitMenuItemSize.entries.map { MenuItemSize.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun MenuItemSize.toKit(): KitMenuItemSize = menuItemSizeToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitMenuItemSize.toOld(): MenuItemSize = menuItemSizeToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun <T> MenuRadioGroup<T>.toKit(): KitMenuRadioGroup<T> = KitCompat.kit(this) { KitMenuRadioGroup(options = options, selected = selected, label = label, onSelect = onSelect, closeOnSelect = closeOnSelect) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun <T> KitMenuRadioGroup<T>.toOld(): MenuRadioGroup<T> = KitCompat.old(this) { MenuRadioGroup(options = options, selected = selected, label = label, onSelect = onSelect, closeOnSelect = closeOnSelect) }

private val mouseGestureToKit by lazy { MouseGesture.entries.map { KitMouseGesture.valueOf(it.name) } }

private val mouseGestureToOld by lazy { KitMouseGesture.entries.map { MouseGesture.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun MouseGesture.toKit(): KitMouseGesture = mouseGestureToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitMouseGesture.toOld(): MouseGesture = mouseGestureToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun NavItemState.toKit(): KitNavItemState = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitNavItemState.toOld(): NavItemState = KitCompat.old(this) { NavItemState(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun OneConfigShapes.toKit(): KitPolyShapes = KitCompat.kit(this) { KitPolyShapes(small = small, medium = medium, large = large, field = field, pill = pill, circle = circle) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitPolyShapes.toOld(): OneConfigShapes = KitCompat.old(this) { OneConfigShapes(small = small, medium = medium, large = large, field = field, pill = pill, circle = circle) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun OneConfigSpacing.toKit(): KitPolySpacing = KitCompat.kit(this) { KitPolySpacing(xxs = xxs, xs = xs, s = s, m = m, l = l, xl = xl, xxl = xxl, pageGutter = pageGutter) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitPolySpacing.toOld(): OneConfigSpacing = KitCompat.old(this) { OneConfigSpacing(xxs = xxs, xs = xs, s = s, m = m, l = l, xl = xl, xxl = xxl, pageGutter = pageGutter) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun OneConfigTypography.toKit(): KitPolyTypography = KitCompat.kit(this) { KitPolyTypography(title = title, heading = heading, body = body, label = label, small = small, caption = caption, eyebrow = eyebrow, mono = mono, titleSmall = titleSmall, titleLarge = titleLarge, display = display, bodyMedium = bodyMedium, smallMedium = smallMedium, headingMedium = headingMedium, captionMedium = captionMedium, titleMedium = titleMedium, labelRegular = labelRegular) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitPolyTypography.toOld(): OneConfigTypography = KitCompat.old(this) { OneConfigTypography(title = title, heading = heading, body = body, label = label, small = small, caption = caption, eyebrow = eyebrow, mono = mono, titleSmall = titleSmall, titleLarge = titleLarge, display = display, bodyMedium = bodyMedium, smallMedium = smallMedium, headingMedium = headingMedium, captionMedium = captionMedium, titleMedium = titleMedium, labelRegular = labelRegular) }

private val overlayLayerToKit by lazy { OverlayLayer.entries.map { KitOverlayLayer.valueOf(it.name) } }

private val overlayLayerToOld by lazy { KitOverlayLayer.entries.map { OverlayLayer.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun OverlayLayer.toKit(): KitOverlayLayer = overlayLayerToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitOverlayLayer.toOld(): OverlayLayer = overlayLayerToOld[ordinal]

private val overlayToneToKit by lazy { OverlayTone.entries.map { KitOverlayTone.valueOf(it.name) } }

private val overlayToneToOld by lazy { KitOverlayTone.entries.map { OverlayTone.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun OverlayTone.toKit(): KitOverlayTone = overlayToneToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitOverlayTone.toOld(): OverlayTone = overlayToneToOld[ordinal]

private val paneSideToKit by lazy { PaneSide.entries.map { KitPaneSide.valueOf(it.name) } }

private val paneSideToOld by lazy { KitPaneSide.entries.map { PaneSide.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun PaneSide.toKit(): KitPaneSide = paneSideToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitPaneSide.toOld(): PaneSide = paneSideToOld[ordinal]

private val placementToKit by lazy { Placement.entries.map { KitPlacement.valueOf(it.name) } }

private val placementToOld by lazy { KitPlacement.entries.map { Placement.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun Placement.toKit(): KitPlacement = placementToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitPlacement.toOld(): Placement = placementToOld[ordinal]

private val radialMenuInputToKit by lazy { RadialMenuInput.entries.map { KitRadialMenuInput.valueOf(it.name) } }

private val radialMenuInputToOld by lazy { KitRadialMenuInput.entries.map { RadialMenuInput.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun RadialMenuInput.toKit(): KitRadialMenuInput = radialMenuInputToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitRadialMenuInput.toOld(): RadialMenuInput = radialMenuInputToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun RadialMenuItem.toKit(): KitRadialMenuItem = KitCompat.kit(this) { KitRadialMenuItem(label = label, icon = icon, detail = detail, enabled = enabled, dot = dot, drawIcon = drawIcon) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitRadialMenuItem.toOld(): RadialMenuItem = KitCompat.old(this) { RadialMenuItem(label = label, icon = icon, detail = detail, enabled = enabled, dot = dot, drawIcon = drawIcon) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun RadialMenuSounds.toKit(): KitRadialMenuSounds = KitCompat.kit(this) { KitRadialMenuSounds(open = open?.toKit(), highlight = highlight?.toKit(), select = select?.toKit(), dismiss = dismiss?.toKit()) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitRadialMenuSounds.toOld(): RadialMenuSounds = KitCompat.old(this) { RadialMenuSounds(open = open?.toOld(), highlight = highlight?.toOld(), select = select?.toOld(), dismiss = dismiss?.toOld()) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun RadialMenuState.toKit(): KitRadialMenuState = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitRadialMenuState.toOld(): RadialMenuState = KitCompat.old(this) { RadialMenuState(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ReorderState.toKit(): KitReorderState = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitReorderState.toOld(): ReorderState = KitCompat.old(this) { ReorderState(this) }

private val selectOpenStyleToKit by lazy { SelectOpenStyle.entries.map { KitSelectOpenStyle.valueOf(it.name) } }

private val selectOpenStyleToOld by lazy { KitSelectOpenStyle.entries.map { SelectOpenStyle.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun SelectOpenStyle.toKit(): KitSelectOpenStyle = selectOpenStyleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitSelectOpenStyle.toOld(): SelectOpenStyle = selectOpenStyleToOld[ordinal]

private val selectValueAlignmentToKit by lazy { SelectValueAlignment.entries.map { KitSelectValueAlignment.valueOf(it.name) } }

private val selectValueAlignmentToOld by lazy { KitSelectValueAlignment.entries.map { SelectValueAlignment.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun SelectValueAlignment.toKit(): KitSelectValueAlignment = selectValueAlignmentToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitSelectValueAlignment.toOld(): SelectValueAlignment = selectValueAlignmentToOld[ordinal]

private val selectionRingToneToKit by lazy { SelectionRingTone.entries.map { KitSelectionRingTone.valueOf(it.name) } }

private val selectionRingToneToOld by lazy { KitSelectionRingTone.entries.map { SelectionRingTone.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun SelectionRingTone.toKit(): KitSelectionRingTone = selectionRingToneToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitSelectionRingTone.toOld(): SelectionRingTone = selectionRingToneToOld[ordinal]

private val shapeTokenToKit by lazy { ShapeToken.entries.map { KitShapeToken.valueOf(it.name) } }

private val shapeTokenToOld by lazy { KitShapeToken.entries.map { ShapeToken.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ShapeToken.toKit(): KitShapeToken = shapeTokenToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShapeToken.toOld(): ShapeToken = shapeTokenToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun Shortcut.toKit(): KitShortcut = KitCompat.kit(this) { KitShortcut(description = description, inputs = MappedList(inputs) { it.toKit() }) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShortcut.toOld(): Shortcut = KitCompat.old(this) { Shortcut(description = description, inputs = MappedList(inputs) { it.toOld() }) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ShortcutGroup.toKit(): KitShortcutGroup = KitCompat.kit(this) { KitShortcutGroup(title = title, shortcuts = MappedList(shortcuts) { it.toKit() }) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShortcutGroup.toOld(): ShortcutGroup = KitCompat.old(this) { ShortcutGroup(title = title, shortcuts = MappedList(shortcuts) { it.toOld() }) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ShortcutInput.toKit(): KitShortcutInput = when (this) {
        is ShortcutInput.Key -> toKit()
        is ShortcutInput.Arrows -> KitShortcutInput.Arrows
        is ShortcutInput.Mouse -> toKit()
        is ShortcutInput.Label -> toKit()
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShortcutInput.toOld(): ShortcutInput = when (this) {
        is KitShortcutInput.Key -> toOld()
        is KitShortcutInput.Arrows -> ShortcutInput.Arrows
        is KitShortcutInput.Mouse -> toOld()
        is KitShortcutInput.Label -> toOld()
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ShortcutInput.Key.toKit(): KitShortcutInput.Key = KitCompat.kit(this) { KitShortcutInput.Key(label = label) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShortcutInput.Key.toOld(): ShortcutInput.Key = KitCompat.old(this) { ShortcutInput.Key(label = label) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ShortcutInput.Label.toKit(): KitShortcutInput.Label = KitCompat.kit(this) { KitShortcutInput.Label(text = text) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShortcutInput.Label.toOld(): ShortcutInput.Label = KitCompat.old(this) { ShortcutInput.Label(text = text) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ShortcutInput.Mouse.toKit(): KitShortcutInput.Mouse = KitCompat.kit(this) { KitShortcutInput.Mouse(gesture = gesture.toKit(), label = label) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShortcutInput.Mouse.toOld(): ShortcutInput.Mouse = KitCompat.old(this) { ShortcutInput.Mouse(gesture = gesture.toOld(), label = label) }

private val shortcutSheetDensityToKit by lazy { ShortcutSheetDensity.entries.map { KitShortcutSheetDensity.valueOf(it.name) } }

private val shortcutSheetDensityToOld by lazy { KitShortcutSheetDensity.entries.map { ShortcutSheetDensity.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ShortcutSheetDensity.toKit(): KitShortcutSheetDensity = shortcutSheetDensityToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitShortcutSheetDensity.toOld(): ShortcutSheetDensity = shortcutSheetDensityToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun StatusMessage.toKit(): KitStatusMessage = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitStatusMessage.toOld(): StatusMessage = KitCompat.old(this) { StatusMessage(this) }

private val surfaceKindToKit by lazy { SurfaceKind.entries.map { KitSurfaceKind.valueOf(it.name) } }

private val surfaceKindToOld by lazy { KitSurfaceKind.entries.map { SurfaceKind.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun SurfaceKind.toKit(): KitSurfaceKind = surfaceKindToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitSurfaceKind.toOld(): SurfaceKind = surfaceKindToOld[ordinal]

private val tabActivationToKit by lazy { TabActivation.entries.map { KitTabActivation.valueOf(it.name) } }

private val tabActivationToOld by lazy { KitTabActivation.entries.map { TabActivation.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun TabActivation.toKit(): KitTabActivation = tabActivationToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitTabActivation.toOld(): TabActivation = tabActivationToOld[ordinal]

private val tabBadgePlacementToKit by lazy { TabBadgePlacement.entries.map { KitTabBadgePlacement.valueOf(it.name) } }

private val tabBadgePlacementToOld by lazy { KitTabBadgePlacement.entries.map { TabBadgePlacement.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun TabBadgePlacement.toKit(): KitTabBadgePlacement = tabBadgePlacementToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitTabBadgePlacement.toOld(): TabBadgePlacement = tabBadgePlacementToOld[ordinal]

private val tabStyleToKit by lazy { TabStyle.entries.map { KitTabStyle.valueOf(it.name) } }

private val tabStyleToOld by lazy { KitTabStyle.entries.map { TabStyle.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun TabStyle.toKit(): KitTabStyle = tabStyleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitTabStyle.toOld(): TabStyle = tabStyleToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ThemeBuilder.toKit(): KitThemeBuilder = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitThemeBuilder.toOld(): ThemeBuilder = KitCompat.old(this) { ThemeBuilder(this) }

private val themeStyleToKit by lazy { ThemeStyle.entries.map { KitThemeStyle.valueOf(it.name) } }

private val themeStyleToOld by lazy { KitThemeStyle.entries.map { ThemeStyle.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ThemeStyle.toKit(): KitThemeStyle = themeStyleToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitThemeStyle.toOld(): ThemeStyle = themeStyleToOld[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ToastHandle.toKit(): KitToastHandle = kit

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitToastHandle.toOld(): ToastHandle = KitCompat.old(this) { ToastHandle(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ToastStyle.toKit(): KitToastStyle = KitCompat.kit(this) { KitToastStyle(icon = icon, iconColor = iconColor, borderColor = borderColor) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitToastStyle.toOld(): ToastStyle = KitCompat.old(this) { ToastStyle(icon = icon, iconColor = iconColor, borderColor = borderColor) }

private val toggleControlToKit by lazy { ToggleControl.entries.map { KitToggleControl.valueOf(it.name) } }

private val toggleControlToOld by lazy { KitToggleControl.entries.map { ToggleControl.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ToggleControl.toKit(): KitToggleControl = toggleControlToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitToggleControl.toOld(): ToggleControl = toggleControlToOld[ordinal]

private val tooltipPlacementToKit by lazy { TooltipPlacement.entries.map { KitTooltipPlacement.valueOf(it.name) } }

private val tooltipPlacementToOld by lazy { KitTooltipPlacement.entries.map { TooltipPlacement.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun TooltipPlacement.toKit(): KitTooltipPlacement = tooltipPlacementToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitTooltipPlacement.toOld(): TooltipPlacement = tooltipPlacementToOld[ordinal]

private val uiSoundToKit by lazy { UiSound.entries.map { KitUiSound.valueOf(it.name) } }

private val uiSoundToOld by lazy { KitUiSound.entries.map { UiSound.valueOf(it.name) } }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun UiSound.toKit(): KitUiSound = uiSoundToKit[ordinal]

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitUiSound.toOld(): UiSound = uiSoundToOld[ordinal]
