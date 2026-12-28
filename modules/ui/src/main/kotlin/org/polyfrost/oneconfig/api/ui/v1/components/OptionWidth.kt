package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.shellBridge

@Deprecated("Returns a placeholder width outside an option row. Use currentOptionWidthOrNull.", ReplaceWith("currentOptionWidthOrNull"))
@ExperimentalOneConfigUiApi
public val currentOptionWidth: Dp
    @Composable get() = shellBridge().optionWidth()

@ExperimentalOneConfigUiApi
public val currentOptionWidthOrNull: Dp?
    @Composable get() = shellBridge().optionWidthOrNull()

/**
 * Makes [width] the width that [currentOptionWidthOrNull] reports inside [content].
 *
 * Use this when a custom option lays out nested option rows of its own, so their controls size
 * against the room you actually gave them rather than the width of the row you are in.
 */
@ExperimentalOneConfigUiApi
@Composable
public fun ProvideOptionWidth(width: Dp, content: @Composable () -> Unit) {
    shellBridge().ProvideOptionWidth(width, content)
}
