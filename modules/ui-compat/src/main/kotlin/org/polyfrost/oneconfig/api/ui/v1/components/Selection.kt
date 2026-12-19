@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.A11yRole
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.design.ui.components.SelectionBar as KitSelectionBar
import org.polyfrost.design.ui.components.SelectionDefaults as KitSelectionDefaults
import org.polyfrost.design.ui.components.cardSelection as kitCardSelection
import org.polyfrost.design.ui.components.itemSelection as kitItemSelection
import org.polyfrost.design.ui.components.selectableCard as kitSelectableCard
import org.polyfrost.design.ui.components.selectableRow as kitSelectableRow
import org.polyfrost.design.ui.components.selectableSwatch as kitSelectableSwatch

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ItemSelectionStyle. This will be removed in a later release.", ReplaceWith("ItemSelectionStyle", "org.polyfrost.design.ui.components.ItemSelectionStyle"))
@ExperimentalOneConfigUiApi
public enum class ItemSelectionStyle {
    Accent,
    Tint,
    Translucent;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SelectionRingTone. This will be removed in a later release.", ReplaceWith("SelectionRingTone", "org.polyfrost.design.ui.components.SelectionRingTone"))
@ExperimentalOneConfigUiApi
public enum class SelectionRingTone {
    Accent,
    Text;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.CardSelectionStyle. This will be removed in a later release.", ReplaceWith("CardSelectionStyle", "org.polyfrost.design.ui.components.CardSelectionStyle"))
@ExperimentalOneConfigUiApi
@Immutable
public class CardSelectionStyle(
    public val ringWidth: Dp = 2.dp,
    public val fillAlpha: Float = 0.08f,
    public val gap: Dp = 0.dp,
    public val ringTone: SelectionRingTone = SelectionRingTone.Accent,
) {
    public fun copy(
        ringWidth: Dp = this.ringWidth,
        fillAlpha: Float = this.fillAlpha,
        gap: Dp = this.gap,
        ringTone: SelectionRingTone = this.ringTone,
    ): CardSelectionStyle = toKit().copy(ringWidth = ringWidth, fillAlpha = fillAlpha, gap = gap, ringTone = ringTone.toKit()).toOld()
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SelectionDefaults. This will be removed in a later release.", ReplaceWith("SelectionDefaults", "org.polyfrost.design.ui.components.SelectionDefaults"))
@ExperimentalOneConfigUiApi
public object SelectionDefaults {
    public val Card: CardSelectionStyle
        get() = KitSelectionDefaults.Card.toOld()

    public val Swatch: CardSelectionStyle
        get() = KitSelectionDefaults.Swatch.toOld()

    public val itemStyle: ItemSelectionStyle
        @Composable get() = KitSelectionDefaults.itemStyle.toOld()

    @Composable
    public fun itemContentColor(
        selected: Boolean,
        style: ItemSelectionStyle = itemStyle,
        rest: Color = OneConfigTheme.current.textColor,
    ): Color = KitSelectionDefaults.itemContentColor(selected = selected, style = style.toKit(), rest = rest)

    @Composable
    public fun itemSecondaryColor(
        selected: Boolean,
        style: ItemSelectionStyle = itemStyle,
        rest: Color = OneConfigTheme.current.textColorSecondary,
    ): Color = KitSelectionDefaults.itemSecondaryColor(selected = selected, style = style.toKit(), rest = rest)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.selectableRow. This will be removed in a later release.", ReplaceWith("this.selectableRow(selected = selected, onClick = onClick, label = label, shape = shape, enabled = enabled, style = style, role = role, sound = sound, recipe = recipe, hoverBorder = hoverBorder, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.selectableRow"))
@ExperimentalOneConfigUiApi
public fun Modifier.selectableRow(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    shape: Shape? = null,
    enabled: Boolean = true,
    style: ItemSelectionStyle? = null,
    role: A11yRole = A11yRole.Option,
    sound: UiSound? = UiSound.Click,
    recipe: ControlIndication = if (style == null) ControlDefaults.Underlay else ControlDefaults.PressOnly,
    hoverBorder: Boolean = style != null,
    interactionSource: MutableInteractionSource? = null,
): Modifier = this.kitSelectableRow(selected = selected, onClick = onClick, label = label, shape = shape, enabled = enabled, style = style?.toKit(), role = role.toKit(), sound = sound?.toKit(), recipe = recipe.toKit(), hoverBorder = hoverBorder, interactionSource = interactionSource)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.selectableCard. This will be removed in a later release.", ReplaceWith("this.selectableCard(selected = selected, onClick = onClick, label = label, shape = shape, enabled = enabled, style = style, role = role, sound = sound, recipe = recipe, interactionSource = interactionSource)", "org.polyfrost.design.ui.components.selectableCard"))
@ExperimentalOneConfigUiApi
public fun Modifier.selectableCard(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    shape: Shape? = null,
    enabled: Boolean = true,
    style: CardSelectionStyle = SelectionDefaults.Card,
    role: A11yRole = A11yRole.Option,
    sound: UiSound? = UiSound.Click,
    recipe: ControlIndication? = ControlDefaults.Underlay,
    interactionSource: MutableInteractionSource? = null,
): Modifier = this.kitSelectableCard(selected = selected, onClick = onClick, label = label, shape = shape, enabled = enabled, style = style.toKit(), role = role.toKit(), sound = sound?.toKit(), recipe = recipe?.toKit(), interactionSource = interactionSource)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.selectableSwatch. This will be removed in a later release.", ReplaceWith("this.selectableSwatch(selected = selected, onClick = onClick, label = label, circle = circle, enabled = enabled, style = style, role = role, sound = sound)", "org.polyfrost.design.ui.components.selectableSwatch"))
@ExperimentalOneConfigUiApi
public fun Modifier.selectableSwatch(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    circle: Boolean = true,
    enabled: Boolean = true,
    style: CardSelectionStyle = SelectionDefaults.Swatch,
    role: A11yRole = A11yRole.RadioButton,
    sound: UiSound? = UiSound.Click,
): Modifier = this.kitSelectableSwatch(selected = selected, onClick = onClick, label = label, circle = circle, enabled = enabled, style = style.toKit(), role = role.toKit(), sound = sound?.toKit())

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.cardSelection. This will be removed in a later release.", ReplaceWith("this.cardSelection(selected = selected, shape = shape, style = style)", "org.polyfrost.design.ui.components.cardSelection"))
@ExperimentalOneConfigUiApi
public fun Modifier.cardSelection(
    selected: Boolean,
    shape: Shape? = null,
    style: CardSelectionStyle = SelectionDefaults.Card,
): Modifier = this.kitCardSelection(selected = selected, shape = shape, style = style.toKit())

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.itemSelection. This will be removed in a later release.", ReplaceWith("this.itemSelection(selected = selected, style = style, shape = shape, hovered = hovered)", "org.polyfrost.design.ui.components.itemSelection"))
@ExperimentalOneConfigUiApi
public fun Modifier.itemSelection(
    selected: Boolean,
    style: ItemSelectionStyle,
    shape: Shape? = null,
    hovered: Boolean = false,
): Modifier = this.kitItemSelection(selected = selected, style = style.toKit(), shape = shape, hovered = hovered)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SelectionBar. This will be removed in a later release.", ReplaceWith("SelectionBar(count = count, onClear = onClear, modifier = modifier, actions = actions)", "org.polyfrost.design.ui.components.SelectionBar"))
@ExperimentalOneConfigUiApi
@Composable
public fun SelectionBar(
    count: Int,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    KitSelectionBar(count = count, onClear = onClear, modifier = modifier, actions = actions)
}
