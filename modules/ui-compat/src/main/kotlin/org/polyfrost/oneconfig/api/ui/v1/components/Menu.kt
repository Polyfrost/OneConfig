@file:JvmMultifileClass
@file:JvmName("MenuKt")
@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalVersionOverloading::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.MenuDefaults as KitMenuDefaults
import org.polyfrost.design.ui.components.MenuItem as KitMenuItem
import org.polyfrost.design.ui.components.MenuList as KitMenuList
import org.polyfrost.design.ui.components.MenuSurface as KitMenuSurface
import org.polyfrost.design.ui.components.ProvideMenuSurface as KitProvideMenuSurface

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MenuItemSize. This will be removed in a later release.", ReplaceWith("MenuItemSize", "org.polyfrost.design.ui.components.MenuItemSize"))
@ExperimentalOneConfigUiApi
public enum class MenuItemSize {
    Compact,
    Regular;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MenuDefaults. This will be removed in a later release.", ReplaceWith("MenuDefaults", "org.polyfrost.design.ui.components.MenuDefaults"))
@ExperimentalOneConfigUiApi
public object MenuDefaults {
    public val size: MenuItemSize
        get() = KitMenuDefaults.size.toOld()

    public val minWidth: Dp
        get() = KitMenuDefaults.minWidth

    public val maxWidth: Dp
        get() = KitMenuDefaults.maxWidth

    public val contentPadding: Dp
        get() = KitMenuDefaults.contentPadding

    public val itemSpacing: Dp
        get() = KitMenuDefaults.itemSpacing

    public val tooltipMaxWidth: Dp
        get() = KitMenuDefaults.tooltipMaxWidth

    public val submenuGap: Dp
        get() = KitMenuDefaults.submenuGap

    public val anchorGap: Dp
        get() = KitMenuDefaults.anchorGap

    public const val HOVER_ALPHA: Float = 0.10f

    public const val SUBMENU_DELAY_MILLIS: Long = 200L

    public const val TYPE_AHEAD_RESET_MILLIS: Long = 700L

    public val shape: Shape
        @Composable get() = KitMenuDefaults.shape

    public val itemShape: Shape
        @Composable get() = KitMenuDefaults.itemShape

    @Composable
    public fun contentColor(
        style: ControlStyle,
    ): Color = KitMenuDefaults.contentColor(style = style.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MenuItem. This will be removed in a later release.", ReplaceWith("MenuItem(label = label, onClick = onClick, modifier = modifier, icon = icon, painter = painter, detail = detail, style = style, size = size, enabled = enabled, selected = selected, checked = checked, shortcutHint = shortcutHint, badge = badge, tooltip = tooltip, danger = danger, leading = leading, trailing = trailing, interactionSource = interactionSource, sound = sound, dangerColor = dangerColor)", "org.polyfrost.design.ui.components.MenuItem"))
@ExperimentalOneConfigUiApi
@Composable
public fun MenuItem(
    label: String,
    onClick: () -> Unit,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    @IntroducedAt("1.8.0") icon: String? = null,
    @IntroducedAt("1.8.0") painter: Painter? = null,
    @IntroducedAt("1.8.0") detail: String? = null,
    @IntroducedAt("1.8.0") style: ControlStyle = ControlStyle.Ghost,
    @IntroducedAt("1.8.0") size: MenuItemSize = MenuDefaults.size,
    @IntroducedAt("1.8.0") enabled: Boolean = true,
    @IntroducedAt("1.8.0") selected: Boolean = false,
    @IntroducedAt("1.8.0") checked: Boolean? = null,
    @IntroducedAt("1.8.0") shortcutHint: String? = null,
    @IntroducedAt("1.8.0") badge: String? = null,
    @IntroducedAt("1.8.0") tooltip: String? = null,
    @IntroducedAt("1.8.0") danger: Boolean = false,
    @IntroducedAt("1.8.0") leading: (@Composable () -> Unit)? = null,
    @IntroducedAt("1.8.0") trailing: (@Composable () -> Unit)? = null,
    @IntroducedAt("1.8.0") interactionSource: MutableInteractionSource? = null,
    @IntroducedAt("1.8.0") sound: UiSound? = LocalMenuSound.current,
    @IntroducedAt("1.8.0") dangerColor: Color = Color.Unspecified,
) {
    KitMenuItem(label = label, onClick = onClick, modifier = modifier, icon = icon, painter = painter, detail = detail, style = style.toKit(), size = size.toKit(), enabled = enabled, selected = selected, checked = checked, shortcutHint = shortcutHint, badge = badge, tooltip = tooltip, danger = danger, leading = leading, trailing = trailing, interactionSource = interactionSource, sound = sound?.toKit(), dangerColor = dangerColor)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun MenuItem(label: String, icon: String?, onClick: () -> Unit) {
    MenuItem(label, onClick, Modifier, icon = icon)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun MenuItem(
    label: String,
    icon: String?,
    detail: String?,
    size: MenuItemSize,
    danger: Boolean,
    selected: Boolean,
    enabled: Boolean,
    tooltip: String?,
    modifier: Modifier,
    leading: (@Composable () -> Unit)?,
    onClick: () -> Unit,
) {
    MenuItem(
        label = label,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        detail = detail,
        size = size,
        enabled = enabled,
        selected = selected,
        tooltip = tooltip,
        danger = danger,
        leading = leading,
    )
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MenuSurface. This will be removed in a later release.", ReplaceWith("MenuSurface(modifier = modifier, maxHeight = maxHeight, surface = surface, tabNavigation = tabNavigation, content = content)", "org.polyfrost.design.ui.components.MenuSurface"))
@ExperimentalOneConfigUiApi
@Composable
public fun MenuSurface(
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified,
    surface: (@Composable (Modifier) -> Modifier)? = null,
    tabNavigation: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitMenuSurface(modifier = modifier, maxHeight = maxHeight, surface = surface, tabNavigation = tabNavigation, content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun MenuSurface(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    MenuSurface(modifier, Dp.Unspecified, null, false, content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ProvideMenuSurface. This will be removed in a later release.", ReplaceWith("ProvideMenuSurface(surface = surface, content = content)", "org.polyfrost.design.ui.components.ProvideMenuSurface"))
@ExperimentalOneConfigUiApi
@Composable
public fun ProvideMenuSurface(
    surface: @Composable (Modifier) -> Modifier,
    content: @Composable () -> Unit,
) {
    KitProvideMenuSurface(surface = surface, content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun MenuList(items: List<MenuAction>, size: MenuItemSize, onPicked: () -> Unit) {
    MenuList(items, onPicked, Modifier, size)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MenuList. This will be removed in a later release.", ReplaceWith("MenuList(entries = entries, onSelect = onSelect, modifier = modifier, size = size, surface = surface, tabNavigation = tabNavigation)", "org.polyfrost.design.ui.components.MenuList"))
@ExperimentalOneConfigUiApi
@Composable
public fun MenuList(
    entries: List<MenuEntry>,
    onSelect: () -> Unit,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    @IntroducedAt("1.8.0") size: MenuItemSize = MenuItemSize.Compact,
    @IntroducedAt("1.8.0") surface: (@Composable (Modifier) -> Modifier)? = null,
    @IntroducedAt("1.8.0") tabNavigation: Boolean = false,
) {
    KitMenuList(entries = entries.map { it.toKit() }, onSelect = onSelect, modifier = modifier, size = size.toKit(), surface = surface, tabNavigation = tabNavigation)
}

internal val LocalMenuSound = staticCompositionLocalOf<UiSound?> { UiSound.Click }
