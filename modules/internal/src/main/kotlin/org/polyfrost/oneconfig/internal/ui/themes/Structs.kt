package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTypography
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigUITheme
import org.polyfrost.oneconfig.api.ui.v1.theme.ThemeStyle
import java.util.concurrent.ConcurrentHashMap

/** Sets a panel background color's alpha from an opacity percentage between 0 and 100 */
fun Color.withOpacityPercent(percent: Float): Color =
    copy(alpha = (percent / 100f).coerceIn(0f, 1f))

const val DEFAULT_PAGE_OPACITY = 88f

const val DEFAULT_SIDEBAR_OPACITY = 80f

fun Color.scaleOpacity(percent: Float, defaultPercent: Float): Color {
    val scaled = if (percent <= defaultPercent) {
        alpha * percent / defaultPercent
    } else {
        alpha + (1f - alpha) * (percent - defaultPercent) / (100f - defaultPercent)
    }
    return copy(alpha = scaled.coerceIn(0f, 1f))
}

fun glassOpacity(percent: Float, defaultPercent: Float): Float =
    (percent / defaultPercent).coerceIn(0f, 1f)

fun UITheme.surfaceOpacity(color: Color, percent: Float, defaultPercent: Float): Color =
    if (liquidGlass) color.scaleOpacity(percent, defaultPercent) else color.withOpacityPercent(percent)

data class UITheme(
    val previewImage: String,
    override val name: String,

    override val pageBackground: Color,
    override val sidebarBackground: Color,
    override val chipBackground: Color,
    override val modCardBackground: Color,
    override val componentBackground: Color,
    override val popupBackground: Color,

    override val borderColor: Color,
    override val textColor: Color,
    override val textColorSecondary: Color,
    override val accentTextColor: Color,

    override val shadowColor: Color,
    override val controlThumbColor: Color,
    override val favoriteColor: Color,

    override val shadowEnabled: Boolean,

    override val backgroundShape: Shape,
    override val sideBarNavigationEntryShape: Shape,
    override val modCardShape: Shape,
    override val checkBoxShape: Shape,
    override val buttonShape: Shape,
    override val popupShape: Shape,
    override val circleShape: Shape,

    val branding: UIBranding,
    override val typography: UITypography,
    val iconOverrides: Map<String, String> = emptyMap(),
) : OneConfigUITheme() {
    override val fontFamily: FontFamily get() = typography.family

    override val logoPath: String get() = brandedLogoPath(this)

    override var controlTrackColor: Color = DefaultControlTrackColor
        private set

    override val style: ThemeStyle
        get() = when {
            isMinecraftStyle -> ThemeStyle.Pixel
            liquidGlass -> ThemeStyle.Glass
            else -> ThemeStyle.Flat
        }

    override val focusRingColor: Color
        get() = if (isMinecraftStyle) (if (isLight) Color.Black else Color.White) else Accent

    override val accentBrush: Brush get() = AccentBrush

    private var lightMode: Boolean? = null

    override val isLight: Boolean get() = lightMode ?: super.isLight

    fun withControlTrackColor(color: Color): UITheme =
        copy().also {
            it.controlTrackColor = color
            it.lightMode = lightMode
        }

    internal fun withLightMode(light: Boolean): UITheme =
        if (light == isLight) this else copy().also {
            it.controlTrackColor = controlTrackColor
            it.lightMode = light
        }

    internal fun withAccentText(color: Color): UITheme =
        if (color == accentTextColor) this else copy(accentTextColor = color).also {
            it.controlTrackColor = controlTrackColor
            it.lightMode = lightMode
        }

    internal fun withOpaqueSurfaces(): UITheme {
        val page = pageBackground.copy(alpha = 1f)
        return copy(
            pageBackground = page,
            sidebarBackground = sidebarBackground.compositeOver(page),
            chipBackground = chipBackground.compositeOver(page),
            modCardBackground = modCardBackground.compositeOver(page),
            componentBackground = componentBackground.compositeOver(page),
            popupBackground = popupBackground.compositeOver(page),
        ).also {
            it.controlTrackColor = controlTrackColor
            it.lightMode = lightMode
        }
    }

    // The shapes below are kept out of the constructor. PolyPlus calls the generated copy() with the
    // exact signature it was compiled against, so a new constructor parameter crashes every released
    // build of it on startup. They are looked up by theme id so they also survive that copy()
    val modIconShape: Shape get() = (extraShapes[previewImage] ?: DefaultExtraShapes).first

    val scrollBarShape: Shape get() = (extraShapes[previewImage] ?: DefaultExtraShapes).second

    fun withShapes(modIconShape: Shape, scrollBarShape: Shape): UITheme =
        also { extraShapes[previewImage] = modIconShape to scrollBarShape }

    val glowEnabled: Boolean get() = previewImage !in glowlessThemes

    fun withoutGlow(): UITheme =
        also { glowlessThemes += previewImage }

    val insetModFooter: Boolean get() = previewImage in insetFooterThemes

    fun withInsetModFooter(): UITheme =
        also { insetFooterThemes += previewImage }

    override val translucentSelection: Boolean get() = previewImage in translucentSelectionThemes

    fun withTranslucentSelection(): UITheme =
        also { translucentSelectionThemes += previewImage }

    val liquidGlass: Boolean get() = previewImage in liquidGlassThemes

    fun withLiquidGlass(): UITheme =
        also { liquidGlassThemes += previewImage }

    internal fun withoutGlassEffects(): UITheme =
        also {
            liquidGlassThemes -= previewImage
            cursorEffectThemes -= previewImage
        }

    val cursorEffects: Boolean get() = previewImage in cursorEffectThemes

    fun withCursorEffects(): UITheme =
        also { cursorEffectThemes += previewImage }

    val isMinecraftStyle: Boolean get() = previewImage in minecraftStyleThemes

    val pixelFont: Boolean get() = typography == MinecraftTypography

    fun withMinecraftStyle(): UITheme =
        also { minecraftStyleThemes += previewImage }

    companion object {
        val DefaultControlTrackColor = Color(0xFF74777F)

        private val DefaultExtraShapes: Pair<Shape, Shape> = RoundedCornerShape(4.dp) to RoundedCornerShape(8.dp)

        private val extraShapes = ConcurrentHashMap<String, Pair<Shape, Shape>>()

        private val glowlessThemes: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private val insetFooterThemes: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private val translucentSelectionThemes: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private val liquidGlassThemes: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private val cursorEffectThemes: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private val minecraftStyleThemes: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private val keyedFlags: List<MutableSet<String>>
            get() = listOf(glowlessThemes, insetFooterThemes, translucentSelectionThemes, liquidGlassThemes, cursorEffectThemes, minecraftStyleThemes)

        internal fun copyExtras(from: String, to: String) {
            if (from == to) return
            for (set in keyedFlags) {
                if (from in set) set += to else set -= to
            }
            val shapes = extraShapes[from]
            if (shapes != null) extraShapes[to] = shapes else extraShapes.remove(to)
        }

        internal fun clearExtras(id: String) {
            for (set in keyedFlags) set -= id
            extraShapes.remove(id)
        }
    }
}

data class UIBranding(
    val logoPath: String
)

data class UITypography(
    val family: FontFamily,
) : OneConfigTypography(family)

private fun brandedLogoPath(theme: UITheme): String = OneConfigTheme.logoOverride ?: theme.branding.logoPath
