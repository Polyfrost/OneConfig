@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.ButtonDefaults as KitButtonDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ButtonDefaults. This will be removed in a later release.", ReplaceWith("ButtonDefaults", "org.polyfrost.design.ui.components.ButtonDefaults"))
@ExperimentalOneConfigUiApi
public object ButtonDefaults {
    public val style: ControlStyle
        get() = KitButtonDefaults.style.toOld()

    public val size: ControlSize
        get() = KitButtonDefaults.size.toOld()

    public val contentSpacing: Dp
        get() = KitButtonDefaults.contentSpacing

    public const val FILLED_HOVER_ALPHA: Float = 0.75f

    public const val DANGER_REST_ALPHA: Float = 0.12f

    public const val DANGER_HOVER_ALPHA: Float = 0.2f

    public const val DANGER_BORDER_ALPHA: Float = 0.4f

    public const val DANGER_BORDER_HOVER_ALPHA: Float = 0.6f

    public const val TINT_REST_ALPHA: Float = 0.16f

    public const val TINT_HOVER_ALPHA: Float = 0.28f

    public const val TINT_BORDER_ALPHA: Float = 0.55f

    public const val GLASS_FILL_ALPHA: Float = 0.5f

    public const val GLASS_HOVER_FILL_ALPHA: Float = 0.65f

    public val glassBorderWidth: Dp
        get() = KitButtonDefaults.glassBorderWidth

    public val glassBorderBrush: Brush
        get() = KitButtonDefaults.glassBorderBrush

    public val Lift: ControlIndication
        get() = KitButtonDefaults.Lift.toOld()

    public fun indication(
        style: ControlStyle,
    ): ControlIndication = KitButtonDefaults.indication(style = style.toKit()).toOld()

    public val shape: Shape
        @Composable get() = KitButtonDefaults.shape

    @Composable
    public fun shape(
        style: ControlStyle,
    ): Shape = KitButtonDefaults.shape(style = style.toKit())

    public fun horizontalPadding(
        size: ControlSize,
    ): Dp = KitButtonDefaults.horizontalPadding(size = size.toKit())

    public fun fontSize(
        size: ControlSize,
    ): TextUnit = KitButtonDefaults.fontSize(size = size.toKit())

    public fun iconSize(
        size: ControlSize,
    ): Dp = KitButtonDefaults.iconSize(size = size.toKit())

    @Composable
    public fun contentColor(
        style: ControlStyle,
    ): Color = KitButtonDefaults.contentColor(style = style.toKit())
}
