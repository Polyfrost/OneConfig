package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import org.polyfrost.compose.backend.PolyFontSource
import org.polyfrost.compose.render.FontManager
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.ReduceTransparency
import org.polyfrost.design.ui.internal.themes.UITheme
import org.polyfrost.design.ui.internal.themes.accentTextOn
import org.polyfrost.design.ui.theme.ThemeStyle
import org.polyfrost.design.ui.theme.contrastAgainst
import org.polyfrost.oneconfig.api.notifications.v1.NotificationTheme
import java.io.File
import kotlin.math.abs

private const val TOAST_MIN_ALPHA = 0.92f

private fun Color.withMinAlpha(min: Float): Color = if (alpha >= min) this else copy(alpha = min)

internal fun notificationFont(family: FontFamily?, weight: Int): PolyFontSource? =
    (family as? FontListFontFamily)?.fonts.orEmpty()
        .filterIsInstance<PolyFontSource>()
        .minWithOrNull(compareBy({ it.style != FontStyle.Normal }, { abs(it.weight.weight - weight) }))

fun syncNotificationTheme(source: UITheme) {
    val accent = Accent
    val theme = if (ReduceTransparency.enabled) source.withOpaqueSurfaces() else source
    val pixel = theme.style == ThemeStyle.Pixel
    val pixelText = theme.pixelFont
    val unitDensity = Density(1f)

    fun poly(color: Color): PolyColor = PolyColor(color.toArgb())

    fun onFill(fill: Color): Color =
        if (Color.White.contrastAgainst(fill) >= Color.Black.contrastAgainst(fill)) Color.White else Color.Black

    fun radius(shape: Shape, width: Float, height: Float): Float =
        (shape as? CornerBasedShape)?.topStart?.toPx(Size(width, height), unitDensity) ?: 0f

    fun fontKey(style: TextStyle): String? {
        val font = notificationFont(style.fontFamily, (style.fontWeight ?: FontWeight.Normal).weight) ?: return null
        val key = if (pixelText) "${font.key}#pixel" else font.key
        if (FontManager.fontData(key) != null) return key
        val loaded = FontManager.fontData(font.key)?.let { runCatching { FontManager.register(key, it, pixelText) }.isSuccess }
            ?: when {
                font.key.startsWith("res:") -> FontManager.loadFromResource(font.key.removePrefix("res:"), key, pixelAligned = pixelText)
                font.key.startsWith("file:") -> runCatching { FontManager.register(key, File(font.key.removePrefix("file:")).readBytes(), pixelText) }.isSuccess
                else -> false
            }
        return key.takeIf { loaded }
    }

    NotificationTheme.set(
        background = poly(theme.popupBackground.withMinAlpha(TOAST_MIN_ALPHA)),
        border = poly(theme.borderColor),
        textPrimary = poly(theme.textColor),
        textSecondary = poly(theme.textColorSecondary),
        accent = poly(accent),
        subtleButton = poly(theme.componentBackground.withMinAlpha(TOAST_MIN_ALPHA)),
        actionPrimaryText = poly(theme.accentTextOn(accent)),
        actionSubtleText = poly(theme.textColor),
        fontTitle = fontKey(theme.typography.heading),
        fontBody = fontKey(theme.typography.small),
        radiusCard = radius(theme.shapes.large, 340f, 72f),
        radiusButton = radius(theme.shapes.medium, 80f, 26f),
        radiusProgress = radius(theme.shapes.pill, 312f, 6f),
        success = poly(theme.success),
        error = poly(theme.error),
        warning = poly(theme.warning),
        info = poly(theme.info),
        onSuccess = poly(theme.onSuccess),
        onError = poly(theme.onError),
        onWarning = poly(onFill(theme.warning)),
        onInfo = poly(onFill(theme.info)),
    )
    NotificationTheme.useIconFolder(if (pixel) "minecraft" else null)
    NotificationTheme.useDisabledAlpha(theme.disabledAlpha)
}
