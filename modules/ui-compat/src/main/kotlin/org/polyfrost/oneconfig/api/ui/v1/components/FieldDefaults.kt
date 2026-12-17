@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.FieldDefaults as KitFieldDefaults
import org.polyfrost.design.ui.components.FieldState as KitFieldState
import org.polyfrost.design.ui.components.fieldFrame as kitFieldFrame

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.FieldState. This will be removed in a later release.", ReplaceWith("FieldState", "org.polyfrost.design.ui.components.FieldState"))
@ExperimentalOneConfigUiApi
public enum class FieldState {
    Rest,
    Hovered,
    Focused,
    Invalid;

    public companion object {
        @JvmStatic
        public fun of(
            hovered: Boolean,
            focused: Boolean,
            invalid: Boolean = false,
        ): FieldState = KitFieldState.Companion.of(hovered = hovered, focused = focused, invalid = invalid).toOld()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.FieldDefaults. This will be removed in a later release.", ReplaceWith("FieldDefaults", "org.polyfrost.design.ui.components.FieldDefaults"))
@ExperimentalOneConfigUiApi
public object FieldDefaults {
    public val fill: Color
        @Composable get() = KitFieldDefaults.fill

    public val searchFill: Color
        @Composable get() = KitFieldDefaults.searchFill

    public val border: Color
        @Composable get() = KitFieldDefaults.border

    public val hoverBorder: Color
        @Composable get() = KitFieldDefaults.hoverBorder

    public val focusBorder: Color
        @Composable get() = KitFieldDefaults.focusBorder

    public val errorBorder: Color
        @Composable get() = KitFieldDefaults.errorBorder

    public val shape: Shape
        @Composable get() = KitFieldDefaults.shape

    public val contentSpacing: Dp
        get() = KitFieldDefaults.contentSpacing

    public fun horizontalPadding(
        size: ControlSize,
    ): Dp = KitFieldDefaults.horizontalPadding(size = size.toKit())

    @Composable
    public fun borderColor(
        state: FieldState,
    ): Color = KitFieldDefaults.borderColor(state = state.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.fieldFrame. This will be removed in a later release.", ReplaceWith("this.fieldFrame(state = state, fill = fill, shape = shape, glass = glass, hoverPull = hoverPull, enabled = enabled)", "org.polyfrost.design.ui.components.fieldFrame"))
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.fieldFrame(
    state: FieldState,
    fill: Color = FieldDefaults.fill,
    shape: Shape = FieldDefaults.shape,
    glass: Boolean = true,
    hoverPull: Boolean = false,
    enabled: Boolean = true,
): Modifier = this.kitFieldFrame(state = state.toKit(), fill = fill, shape = shape, glass = glass, hoverPull = hoverPull, enabled = enabled)
