@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.A11yRole
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.design.ui.components.NavItem as KitNavItem
import org.polyfrost.design.ui.components.NavItemDefaults as KitNavItemDefaults
import org.polyfrost.design.ui.components.NavItemState as KitNavItemState

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.NavItemState. This will be removed in a later release.", ReplaceWith("NavItemState", "org.polyfrost.design.ui.components.NavItemState"))
@ExperimentalOneConfigUiApi
@Immutable
public class NavItemState private constructor(
    internal val kit: KitNavItemState,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitNavItemState) : this(kit, Unit)

    public val selected: Boolean
        get() = kit.selected

    public val hovered: Boolean
        get() = kit.hovered

    public val onAccent: Boolean
        get() = kit.onAccent

    public val content: () -> Color
        get() = kit.content

    public val secondary: () -> Color
        get() = kit.secondary
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.NavItemDefaults. This will be removed in a later release.", ReplaceWith("NavItemDefaults", "org.polyfrost.design.ui.components.NavItemDefaults"))
@ExperimentalOneConfigUiApi
public object NavItemDefaults {
    public val height: Dp
        get() = KitNavItemDefaults.height

    public val horizontalPadding: Dp
        get() = KitNavItemDefaults.horizontalPadding

    public val iconGap: Dp
        get() = KitNavItemDefaults.iconGap

    public val trailingGap: Dp
        get() = KitNavItemDefaults.trailingGap

    public val hoverPull: Dp
        get() = KitNavItemDefaults.hoverPull

    public val shape: Shape
        @Composable get() = KitNavItemDefaults.shape

    public val style: ItemSelectionStyle
        @Composable get() = KitNavItemDefaults.style.toOld()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.NavItem. This will be removed in a later release.", ReplaceWith("NavItem(selected = selected, label = label, onClick = onClick, modifier = modifier, icon = icon, trailing = trailing, enabled = enabled, style = style, height = height, shape = shape, labelStyle = labelStyle, role = role, sound = sound, recipe = recipe, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.NavItem"))
@ExperimentalOneConfigUiApi
@Composable
public fun NavItem(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    trailing: (@Composable RowScope.(NavItemState) -> Unit)? = null,
    enabled: Boolean = true,
    style: ItemSelectionStyle? = null,
    height: Dp = NavItemDefaults.height,
    shape: Shape? = null,
    labelStyle: TextStyle = OneConfigTheme.typography.body,
    role: A11yRole = A11yRole.Button,
    sound: UiSound? = UiSound.Click,
    recipe: ControlIndication? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    KitNavItem(selected = selected, label = label, onClick = onClick, modifier = modifier, icon = icon, trailing = if (trailing == null) null else trailing.let { f -> { a0 -> f(this, a0.toOld()) } }, enabled = enabled, style = style?.toKit(), height = height, shape = shape, labelStyle = labelStyle, role = role.toKit(), sound = sound?.toKit(), recipe = recipe?.toKit(), interactionSource = interactionSource)
}
