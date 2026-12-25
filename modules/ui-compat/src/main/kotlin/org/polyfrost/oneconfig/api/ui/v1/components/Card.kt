@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.a11y.A11yRole
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.Card as KitCard

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Card. This will be removed in a later release.", ReplaceWith("Card(modifier = modifier, onClick = onClick, label = label, selected = selected, enabled = enabled, shape = shape, hoverGlow = hoverGlow, border = border, borderColor = borderColor, role = role, sound = sound, recipe = recipe, selectionStyle = selectionStyle, interactionSource = interactionSource, contentPadding = contentPadding, content = content)", "org.polyfrost.design.ui.components.Card"))
@ExperimentalOneConfigUiApi
@Composable
public fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    label: String? = null,
    selected: Boolean? = null,
    enabled: Boolean = true,
    shape: Shape? = null,
    hoverGlow: Boolean = true,
    border: CardBorder = CardBorder.Gradient,
    borderColor: Color? = null,
    role: A11yRole = if (selected != null) A11yRole.Option else A11yRole.Button,
    sound: UiSound? = UiSound.Click,
    recipe: ControlIndication? = null,
    selectionStyle: CardSelectionStyle = SelectionDefaults.Card,
    interactionSource: MutableInteractionSource? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    KitCard(modifier = modifier, onClick = onClick, label = label, selected = selected, enabled = enabled, shape = shape, hoverGlow = hoverGlow, border = border.toKit(), borderColor = borderColor, role = role.toKit(), sound = sound?.toKit(), recipe = recipe?.toKit(), selectionStyle = selectionStyle.toKit(), interactionSource = interactionSource, contentPadding = contentPadding, content = content)
}
