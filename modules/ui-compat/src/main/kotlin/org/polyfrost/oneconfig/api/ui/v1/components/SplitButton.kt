@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.SplitButton as KitSplitButton
import org.polyfrost.design.ui.components.SplitButtonDefaults as KitSplitButtonDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SplitButtonDefaults. This will be removed in a later release.", ReplaceWith("SplitButtonDefaults", "org.polyfrost.design.ui.components.SplitButtonDefaults"))
@ExperimentalOneConfigUiApi
public object SplitButtonDefaults {
    public val chevronPadding: Dp
        get() = KitSplitButtonDefaults.chevronPadding

    public val divider: Dp
        get() = KitSplitButtonDefaults.divider
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SplitButton. This will be removed in a later release.", ReplaceWith("SplitButton(text = text, onClick = onClick, menu = menu, modifier = modifier, style = style, size = size, enabled = enabled, fillWidth = fillWidth, icon = icon)", "org.polyfrost.design.ui.components.SplitButton"))
@ExperimentalOneConfigUiApi
@Composable
public fun SplitButton(
    text: String,
    onClick: () -> Unit,
    menu: List<MenuEntry>,
    modifier: Modifier = Modifier,
    style: ControlStyle = ControlStyle.Primary,
    size: ControlSize = ControlSize.Regular,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    icon: String? = null,
) {
    KitSplitButton(text = text, onClick = onClick, menu = menu.map { it.toKit() }, modifier = modifier, style = style.toKit(), size = size.toKit(), enabled = enabled, fillWidth = fillWidth, icon = icon)
}
