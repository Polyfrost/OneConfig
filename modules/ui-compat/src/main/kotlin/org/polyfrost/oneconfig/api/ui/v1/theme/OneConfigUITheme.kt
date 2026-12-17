@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import org.polyfrost.design.ui.theme.PolyShapes
import org.polyfrost.design.ui.theme.PolySpacing
import org.polyfrost.design.ui.theme.PolyThemeData
import org.polyfrost.design.ui.theme.PolyTypography
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.theme.ThemeStyle as KitThemeStyle

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.PolyThemeData. This will be removed in a later release.", ReplaceWith("PolyThemeData", "org.polyfrost.design.ui.theme.PolyThemeData"))
@ExperimentalOneConfigUiApi
public abstract class OneConfigUITheme @InternalOneConfigUiApi constructor() {
    public abstract val name: String

    public abstract val pageBackground: Color
    public abstract val sidebarBackground: Color
    public abstract val chipBackground: Color
    public abstract val modCardBackground: Color
    public abstract val componentBackground: Color
    public abstract val popupBackground: Color

    public abstract val borderColor: Color
    public abstract val textColor: Color
    public abstract val textColorSecondary: Color
    public abstract val accentTextColor: Color

    public abstract val shadowColor: Color
    public abstract val controlThumbColor: Color
    public abstract val favoriteColor: Color

    public abstract val shadowEnabled: Boolean

    public abstract val backgroundShape: Shape
    public abstract val sideBarNavigationEntryShape: Shape
    public abstract val modCardShape: Shape
    public abstract val checkBoxShape: Shape
    public abstract val buttonShape: Shape
    public abstract val popupShape: Shape
    public abstract val circleShape: Shape

    public abstract val fontFamily: FontFamily
    public abstract val logoPath: String

    public open val style: ThemeStyle get() = ThemeStyle.Flat

    public open val isLight: Boolean get() = textColor.luminance() < 0.5f

    public open val translucentSelection: Boolean get() = false

    public val pageSurface: Color get() = pageBackground.compositeOver(if (isLight) Color.White else Color.Black)

    public open val error: Color get() = Color(0xFFE35B5B).legibleOn(pageSurface)

    public open val warning: Color get() = Color(0xFFFFAB1D).legibleOn(pageSurface)

    public open val success: Color get() = Color(0xFF3CAF77).legibleOn(pageSurface)

    public open val info: Color get() = Color(0xFF5B9BE3).legibleOn(pageSurface)

    public open val onError: Color get() = readableOn(error)

    public open val onSuccess: Color get() = readableOn(success)

    public open val mutedText: Color
        get() = if (textColorSecondary.contrastAgainst(pageSurface) >= 4.5f) textColorSecondary else textColor

    public open val scrimColor: Color get() = Color.Black.copy(alpha = if (isLight) 0.35f else 0.5f)

    public open val focusRingColor: Color get() = textColor

    public open val disabledAlpha: Float get() = 0.5f

    public open val hoverOverlayAlpha: Float get() = if (isLight) 0.06f else 0.08f

    public open val pressedOverlayAlpha: Float get() = if (isLight) 0.12f else 0.14f

    public open val controlTrackColor: Color get() = Color(0xFF74777F)

    public open val accentBrush: Brush get() = SolidColor(accentTextColor)

    public open val onMedia: Color get() = Color.White

    public open val onMediaShadow: Color get() = Color.Black.copy(alpha = 0.6f)

    public open val checkerLight: Color get() = if (isLight) Color(0xFFFFFFFF) else Color(0xFF9A9A9A)

    public open val checkerDark: Color get() = if (isLight) Color(0xFFD0D0D0) else Color(0xFF6A6A6A)

    public open val shapes: OneConfigShapes
        get() = OneConfigShapes(
            small = checkBoxShape,
            medium = buttonShape,
            large = modCardShape,
            field = sideBarNavigationEntryShape,
            pill = if (style == ThemeStyle.Pixel) RectangleShape else RoundedCornerShape(percent = 50),
            circle = circleShape,
        )

    public open val typography: OneConfigTypography get() = OneConfigTypography(fontFamily)

    public open val spacing: OneConfigSpacing get() = OneConfigSpacing.Default

    private fun readableOn(fill: Color): Color =
        if (Color.White.contrastAgainst(fill) >= Color.Black.contrastAgainst(fill)) Color.White else Color.Black
}

internal class KitThemeAdapter(val kit: PolyThemeData) : OneConfigUITheme() {
    override val name: String get() = kit.name
    override val pageBackground: Color get() = kit.pageBackground
    override val sidebarBackground: Color get() = kit.sidebarBackground
    override val chipBackground: Color get() = kit.chipBackground
    override val modCardBackground: Color get() = kit.modCardBackground
    override val componentBackground: Color get() = kit.componentBackground
    override val popupBackground: Color get() = kit.popupBackground
    override val borderColor: Color get() = kit.borderColor
    override val textColor: Color get() = kit.textColor
    override val textColorSecondary: Color get() = kit.textColorSecondary
    override val accentTextColor: Color get() = kit.accentTextColor
    override val shadowColor: Color get() = kit.shadowColor
    override val controlThumbColor: Color get() = kit.controlThumbColor
    override val favoriteColor: Color get() = kit.favoriteColor
    override val shadowEnabled: Boolean get() = kit.shadowEnabled
    override val backgroundShape: Shape get() = kit.backgroundShape
    override val sideBarNavigationEntryShape: Shape get() = kit.sideBarNavigationEntryShape
    override val modCardShape: Shape get() = kit.modCardShape
    override val checkBoxShape: Shape get() = kit.checkBoxShape
    override val buttonShape: Shape get() = kit.buttonShape
    override val popupShape: Shape get() = kit.popupShape
    override val circleShape: Shape get() = kit.circleShape
    override val fontFamily: FontFamily get() = kit.fontFamily
    override val logoPath: String get() = kit.logoPath
    override val style: ThemeStyle get() = kit.style.toOld()
    override val isLight: Boolean get() = kit.isLight
    override val translucentSelection: Boolean get() = kit.translucentSelection
    override val error: Color get() = kit.error
    override val warning: Color get() = kit.warning
    override val success: Color get() = kit.success
    override val info: Color get() = kit.info
    override val onError: Color get() = kit.onError
    override val onSuccess: Color get() = kit.onSuccess
    override val mutedText: Color get() = kit.mutedText
    override val scrimColor: Color get() = kit.scrimColor
    override val focusRingColor: Color get() = kit.focusRingColor
    override val disabledAlpha: Float get() = kit.disabledAlpha
    override val hoverOverlayAlpha: Float get() = kit.hoverOverlayAlpha
    override val pressedOverlayAlpha: Float get() = kit.pressedOverlayAlpha
    override val controlTrackColor: Color get() = kit.controlTrackColor
    override val accentBrush: Brush get() = kit.accentBrush
    override val onMedia: Color get() = kit.onMedia
    override val onMediaShadow: Color get() = kit.onMediaShadow
    override val checkerLight: Color get() = kit.checkerLight
    override val checkerDark: Color get() = kit.checkerDark
    override val shapes: OneConfigShapes get() = kit.shapes.toOld()
    override val typography: OneConfigTypography get() = kit.typography.toOld()
    override val spacing: OneConfigSpacing get() = kit.spacing.toOld()
}

internal class OldThemeAdapter(val old: OneConfigUITheme) : PolyThemeData() {
    override val name: String get() = old.name
    override val pageBackground: Color get() = old.pageBackground
    override val sidebarBackground: Color get() = old.sidebarBackground
    override val chipBackground: Color get() = old.chipBackground
    override val modCardBackground: Color get() = old.modCardBackground
    override val componentBackground: Color get() = old.componentBackground
    override val popupBackground: Color get() = old.popupBackground
    override val borderColor: Color get() = old.borderColor
    override val textColor: Color get() = old.textColor
    override val textColorSecondary: Color get() = old.textColorSecondary
    override val accentTextColor: Color get() = old.accentTextColor
    override val shadowColor: Color get() = old.shadowColor
    override val controlThumbColor: Color get() = old.controlThumbColor
    override val favoriteColor: Color get() = old.favoriteColor
    override val shadowEnabled: Boolean get() = old.shadowEnabled
    override val backgroundShape: Shape get() = old.backgroundShape
    override val sideBarNavigationEntryShape: Shape get() = old.sideBarNavigationEntryShape
    override val modCardShape: Shape get() = old.modCardShape
    override val checkBoxShape: Shape get() = old.checkBoxShape
    override val buttonShape: Shape get() = old.buttonShape
    override val popupShape: Shape get() = old.popupShape
    override val circleShape: Shape get() = old.circleShape
    override val fontFamily: FontFamily get() = old.fontFamily
    override val logoPath: String get() = old.logoPath
    override val style: KitThemeStyle get() = old.style.toKit()
    override val isLight: Boolean get() = old.isLight
    override val translucentSelection: Boolean get() = old.translucentSelection
    override val error: Color get() = old.error
    override val warning: Color get() = old.warning
    override val success: Color get() = old.success
    override val info: Color get() = old.info
    override val onError: Color get() = old.onError
    override val onSuccess: Color get() = old.onSuccess
    override val mutedText: Color get() = old.mutedText
    override val scrimColor: Color get() = old.scrimColor
    override val focusRingColor: Color get() = old.focusRingColor
    override val disabledAlpha: Float get() = old.disabledAlpha
    override val hoverOverlayAlpha: Float get() = old.hoverOverlayAlpha
    override val pressedOverlayAlpha: Float get() = old.pressedOverlayAlpha
    override val controlTrackColor: Color get() = old.controlTrackColor
    override val accentBrush: Brush get() = old.accentBrush
    override val onMedia: Color get() = old.onMedia
    override val onMediaShadow: Color get() = old.onMediaShadow
    override val checkerLight: Color get() = old.checkerLight
    override val checkerDark: Color get() = old.checkerDark
    override val shapes: PolyShapes get() = old.shapes.toKit()
    override val typography: PolyTypography get() = old.typography.toKit()
    override val spacing: PolySpacing get() = old.spacing.toKit()
}
