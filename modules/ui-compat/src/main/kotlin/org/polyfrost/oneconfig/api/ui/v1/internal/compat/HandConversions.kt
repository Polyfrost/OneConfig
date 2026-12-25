@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.internal.compat

import org.polyfrost.design.ui.theme.PolyThemeData
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.ColorPickerModel
import org.polyfrost.oneconfig.api.ui.v1.components.MenuAction
import org.polyfrost.oneconfig.api.ui.v1.components.TabItem
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.api.ui.v1.page.toPageText
import org.polyfrost.oneconfig.api.ui.v1.page.toUiText
import org.polyfrost.oneconfig.api.ui.v1.theme.KitThemeAdapter
import org.polyfrost.oneconfig.api.ui.v1.theme.OldThemeAdapter
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigUITheme
import org.polyfrost.design.ui.components.ColorPickerModel as KitColorPickerModel
import org.polyfrost.design.ui.components.MenuAction as KitMenuAction
import org.polyfrost.design.ui.components.StatusTone as KitStatusTone
import org.polyfrost.design.ui.components.TabItem as KitTabItem
import org.polyfrost.design.ui.components.UiText as KitUiText

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun NotificationType.toKit(): KitStatusTone = when (this) {
    NotificationType.INFO -> KitStatusTone.Info
    NotificationType.SUCCESS -> KitStatusTone.Success
    NotificationType.ERROR -> KitStatusTone.Danger
    NotificationType.WARNING -> KitStatusTone.Warning
    NotificationType.PROGRESS -> KitStatusTone.Neutral
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitStatusTone.toOld(): NotificationType = when (this) {
    KitStatusTone.Info -> NotificationType.INFO
    KitStatusTone.Success -> NotificationType.SUCCESS
    KitStatusTone.Danger -> NotificationType.ERROR
    KitStatusTone.Warning -> NotificationType.WARNING
    KitStatusTone.Neutral -> NotificationType.PROGRESS
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun PageText.toKit(): KitUiText = KitCompat.kit(this) { toUiText() }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitUiText.toOld(): PageText = KitCompat.old(this) { toPageText() }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun OneConfigUITheme.toKit(): PolyThemeData = if (this is KitThemeAdapter) kit else KitCompat.kit(this) { OldThemeAdapter(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun PolyThemeData.toOld(): OneConfigUITheme = if (this is OldThemeAdapter) old else KitCompat.old(this) { KitThemeAdapter(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun ColorPickerModel.toKit(): KitColorPickerModel = kitModel()

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitColorPickerModel.toOld(): ColorPickerModel = KitCompat.old(this) { ColorPickerModel(this) }

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun MenuAction.toKit(): KitMenuAction = KitCompat.kit(this) {
    KitMenuAction(
        label = labelText.toUiText(),
        onClick = onClick,
        icon = icon,
        painter = painter,
        detail = detail,
        style = style.toKit(),
        enabled = enabled,
        disabledReason = disabledReason,
        checked = checked,
        shortcutHint = shortcutHint,
        badge = badge,
        size = size.toKit(),
        leading = leading,
        children = MappedList(children) { it.toKit() },
        dismissOnClick = dismissOnClick,
        dangerColor = dangerColor,
    )
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun KitMenuAction.toOld(): MenuAction = KitCompat.old(this) {
    MenuAction(
        label = labelUiText.toPageText(),
        onClick = onClick,
        icon = icon,
        painter = painter,
        detail = detail,
        style = style.toOld(),
        enabled = enabled,
        disabledReason = disabledReason,
        checked = checked,
        shortcutHint = shortcutHint,
        badge = badge,
        size = size.toOld(),
        leading = leading,
        children = MappedList(children) { it.toOld() },
        dismissOnClick = dismissOnClick,
        dangerColor = dangerColor,
    )
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun <T> TabItem<T>.toKit(): KitTabItem<T> = KitCompat.kit(this) {
    KitTabItem(
        value = value,
        label = labelText.toUiText(),
        icon = icon,
        enabled = enabled,
        badge = badge,
        iconPainter = iconPainter,
        size = size?.toKit(),
        interactionSource = interactionSource,
        tooltip = tooltip,
        modifier = modifier,
        badgeDescription = badgeDescription,
    )
}

@Deprecated("Part of the old OneConfig UI kit. This will be removed in a later release.")
public fun <T> KitTabItem<T>.toOld(): TabItem<T> = KitCompat.old(this) {
    TabItem(
        value = value,
        label = labelUiText.toPageText(),
        icon = icon,
        enabled = enabled,
        badge = badge,
        iconPainter = iconPainter,
        size = size?.toOld(),
        interactionSource = interactionSource,
        tooltip = tooltip,
        modifier = modifier,
        badgeDescription = badgeDescription,
    )
}

internal class MappedList<S, T>(private val source: List<S>, private val map: (S) -> T) : AbstractList<T>() {
    override val size: Int get() = source.size

    override fun get(index: Int): T = map(source[index])
}
