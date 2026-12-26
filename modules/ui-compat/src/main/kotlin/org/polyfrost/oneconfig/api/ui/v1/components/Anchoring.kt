@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.design.ui.components.popupMaxHeight as kitPopupMaxHeight
import org.polyfrost.design.ui.components.rememberAnchoredPosition as kitRememberAnchoredPosition

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Placement. This will be removed in a later release.", ReplaceWith("Placement", "org.polyfrost.design.ui.components.Placement"))
@ExperimentalOneConfigUiApi
public enum class Placement {
    BelowStart,
    BelowCenter,
    BelowEnd,
    AboveStart,
    AboveCenter,
    AboveEnd,
    Start,
    End;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberAnchoredPosition. This will be removed in a later release.", ReplaceWith("rememberAnchoredPosition(placement = placement, gap = gap, flip = flip)", "org.polyfrost.design.ui.components.rememberAnchoredPosition"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberAnchoredPosition(
    placement: Placement = Placement.BelowStart,
    gap: Dp = 6.dp,
    flip: Boolean = true,
): PopupPositionProvider = kitRememberAnchoredPosition(placement = placement.toKit(), gap = gap, flip = flip)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.popupMaxHeight. This will be removed in a later release.", ReplaceWith("popupMaxHeight(margin = margin)", "org.polyfrost.design.ui.components.popupMaxHeight"))
@ExperimentalOneConfigUiApi
@Composable
public fun popupMaxHeight(
    margin: Dp = 16.dp,
): Dp = kitPopupMaxHeight(margin = margin)
