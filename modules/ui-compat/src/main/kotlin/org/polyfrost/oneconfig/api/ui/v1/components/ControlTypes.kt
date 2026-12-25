// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigShapes
import org.polyfrost.design.ui.components.ControlDefaults as KitControlDefaults

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ControlSize. This will be removed in a later release.", ReplaceWith("ControlSize", "org.polyfrost.design.ui.components.ControlSize"))
@ExperimentalOneConfigUiApi
public enum class ControlSize {
    Compact,
    Regular,
    Large,
    ExtraLarge;

    public val height: Dp
        get() = toKit().height
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ControlStyle. This will be removed in a later release.", ReplaceWith("ControlStyle", "org.polyfrost.design.ui.components.ControlStyle"))
@ExperimentalOneConfigUiApi
public enum class ControlStyle {
    Primary,
    Secondary,
    Ghost,
    Danger,
    DangerFilled,
    Tinted,
    Glass,
    Footer;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShapeToken. This will be removed in a later release.", ReplaceWith("ShapeToken", "org.polyfrost.design.ui.components.ShapeToken"))
@ExperimentalOneConfigUiApi
public enum class ShapeToken {
    Small,
    Medium,
    Large,
    Field,
    Pill,
    Circle;

    public fun resolve(
        shapes: OneConfigShapes,
    ): Shape = toKit().resolve(shapes = shapes.toKit())

    public val shape: Shape
        @Composable get() = toKit().shape
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ControlMetrics. This will be removed in a later release.", ReplaceWith("ControlMetrics", "org.polyfrost.design.ui.components.ControlMetrics"))
@ExperimentalOneConfigUiApi
@Immutable
public class ControlMetrics(
    public val height: Dp,
    public val horizontalPadding: Dp,
    public val fontSize: TextUnit,
    public val iconSize: Dp,
    public val shape: ShapeToken,
) 

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ControlDefaults. This will be removed in a later release.", ReplaceWith("ControlDefaults", "org.polyfrost.design.ui.components.ControlDefaults"))
@ExperimentalOneConfigUiApi
public object ControlDefaults {
    public val size: ControlSize
        get() = KitControlDefaults.size.toOld()

    public val disabledAlpha: Float
        @Composable get() = KitControlDefaults.disabledAlpha

    public fun metrics(
        size: ControlSize,
    ): ControlMetrics = KitControlDefaults.metrics(size = size.toKit()).toOld()

    public val Framed: ControlIndication
        get() = KitControlDefaults.Framed.toOld()

    public val Bare: ControlIndication
        get() = KitControlDefaults.Bare.toOld()

    public val Item: ControlIndication
        get() = KitControlDefaults.Item.toOld()

    public val Media: ControlIndication
        get() = KitControlDefaults.Media.toOld()

    public val PressOnly: ControlIndication
        get() = KitControlDefaults.PressOnly.toOld()

    public val Underlay: ControlIndication
        get() = KitControlDefaults.Underlay.toOld()
}
