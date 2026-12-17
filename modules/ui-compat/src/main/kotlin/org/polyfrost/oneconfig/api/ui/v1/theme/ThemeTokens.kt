// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.theme.PolySpacing as KitPolySpacing
import org.polyfrost.design.ui.theme.contrastAgainst as kitContrastAgainst
import org.polyfrost.design.ui.theme.legibleOn as kitLegibleOn

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.ThemeStyle. This will be removed in a later release.", ReplaceWith("ThemeStyle", "org.polyfrost.design.ui.theme.ThemeStyle"))
@ExperimentalOneConfigUiApi
public enum class ThemeStyle {
    Flat,
    Glass,
    Pixel;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.PolyShapes. This will be removed in a later release.", ReplaceWith("PolyShapes", "org.polyfrost.design.ui.theme.PolyShapes"))
@ExperimentalOneConfigUiApi
public class OneConfigShapes(
    public val small: Shape,
    public val medium: Shape,
    public val large: Shape,
    public val field: Shape,
    public val pill: Shape,
    public val circle: Shape,
) 

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.PolyTypography. This will be removed in a later release.", ReplaceWith("PolyTypography", "org.polyfrost.design.ui.theme.PolyTypography"))
@ExperimentalOneConfigUiApi
public open class OneConfigTypography(
    public val title: TextStyle,
    public val heading: TextStyle,
    public val body: TextStyle,
    public val label: TextStyle,
    public val small: TextStyle,
    public val caption: TextStyle,
    public val eyebrow: TextStyle,
    public val mono: TextStyle,
    public val titleSmall: TextStyle = title.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    public val titleLarge: TextStyle = title.copy(fontSize = 22.sp, fontWeight = FontWeight.Medium),
    public val display: TextStyle = title.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    public val bodyMedium: TextStyle = body.copy(fontWeight = FontWeight.Medium),
    public val smallMedium: TextStyle = small.copy(fontWeight = FontWeight.Medium),
    public val headingMedium: TextStyle = heading.copy(fontWeight = FontWeight.Medium),
    public val captionMedium: TextStyle = caption.copy(fontWeight = FontWeight.Medium),
    public val titleMedium: TextStyle = title.copy(fontWeight = FontWeight.Medium),
    public val labelRegular: TextStyle = label.copy(fontWeight = FontWeight.Normal),
) {
    public constructor(fontFamily: FontFamily) : this(
        title = TextStyle(fontFamily = fontFamily, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
        heading = TextStyle(fontFamily = fontFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
        body = TextStyle(fontFamily = fontFamily, fontSize = 14.sp, fontWeight = FontWeight.Normal),
        label = TextStyle(fontFamily = fontFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        small = TextStyle(fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Normal),
        caption = TextStyle(fontFamily = fontFamily, fontSize = 11.sp, fontWeight = FontWeight.Normal),
        eyebrow = TextStyle(fontFamily = fontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.5.sp),
        mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Normal),
    )
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.PolySpacing. This will be removed in a later release.", ReplaceWith("PolySpacing", "org.polyfrost.design.ui.theme.PolySpacing"))
@ExperimentalOneConfigUiApi
public class OneConfigSpacing(
    public val xxs: Dp = 2.dp,
    public val xs: Dp = 4.dp,
    public val s: Dp = 6.dp,
    public val m: Dp = 8.dp,
    public val l: Dp = 12.dp,
    public val xl: Dp = 16.dp,
    public val xxl: Dp = 24.dp,
    public val pageGutter: Dp = 25.dp,
) {
    public companion object {
        @JvmField
        public val Default: OneConfigSpacing = KitPolySpacing.Companion.Default.toOld()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.contrastAgainst. This will be removed in a later release.", ReplaceWith("this.contrastAgainst(other = other)", "org.polyfrost.design.ui.theme.contrastAgainst"))
@ExperimentalOneConfigUiApi
public fun Color.contrastAgainst(
    other: Color,
): Float = this.kitContrastAgainst(other = other)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.theme.legibleOn. This will be removed in a later release.", ReplaceWith("this.legibleOn(surface = surface, minContrast = minContrast)", "org.polyfrost.design.ui.theme.legibleOn"))
@ExperimentalOneConfigUiApi
public fun Color.legibleOn(
    surface: Color,
    minContrast: Float = 4.5f,
): Color = this.kitLegibleOn(surface = surface, minContrast = minContrast)
