@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import org.polyfrost.compose.backend.asComposeImageBitmap
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.internal.components.rememberSvgResourcePainter
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.design.ui.theme.ThemeStyle
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

object CatTheme {
    @JvmStatic
    var enabled: Boolean by mutableStateOf(false)
}

internal enum class CatExpression(val layer: String) {
    Default("face"),
    Happy("face-happy"),
    Sleepy("face-sleepy"),
}

internal class CatArt(val pixel: Boolean, private val layers: Map<String, Painter>) {
    operator fun get(name: String): Painter? = layers[name]
}

internal val CatHeadLayers = arrayOf("head", "outline", "ears", "face", "face-happy", "face-sleepy")

private val pixelLayers = ConcurrentHashMap<String, Painter>()

private fun pixelLayer(path: String): Painter? =
    pixelLayers[path] ?: CatTheme::class.java.getResourceAsStream(path)
        ?.use { it.readBytes() }
        ?.let { PolyBitmap.decode(it) }
        ?.let { BitmapPainter(it.asComposeImageBitmap(), filterQuality = FilterQuality.None) }
        ?.also { pixelLayers[path] = it }

@Composable
internal fun rememberCatArt(vararg names: String): CatArt {
    if (PolyTheme.current.style == ThemeStyle.Pixel) {
        return remember(*names) {
            CatArt(true, names.mapNotNull { n -> pixelLayer("/assets/oneconfig/images/cat/pixel/$n.png")?.let { n to it } }.toMap())
        }
    }
    val layers = names.mapNotNull { n -> rememberSvgResourcePainter("/assets/oneconfig/images/cat/smooth/$n.svg")?.let { n to it } }.toMap()
    return CatArt(false, layers)
}

private fun DrawScope.drawCatLayer(art: CatArt, name: String, topLeft: Offset, size: Size, tint: Color?, alpha: Float) {
    val painter = art[name] ?: return
    translate(topLeft.x, topLeft.y) {
        with(painter) { draw(size, alpha, tint?.let { ColorFilter.tint(it) }) }
    }
}

internal fun DrawScope.pixelUnit(): Float = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()

internal fun DrawScope.drawCatHead(
    art: CatArt,
    center: Offset,
    headSize: Float,
    headColor: Color,
    featureColor: Color,
    expression: CatExpression,
    innerEarAlpha: Float = 0.85f,
    borderColor: Color = Color.Transparent,
    alpha: Float = 1f,
) {
    val topLeft: Offset
    val size: Size
    if (art.pixel) {
        val p = pixelUnit()
        size = Size(15f * p, 15f * p)
        topLeft = Offset((center.x - 7.5f * p).roundToInt().toFloat(), (center.y - 8.5f * p).roundToInt().toFloat())
    } else {
        val s = headSize / 38f
        size = Size(46f * s, 38f * s)
        topLeft = Offset(center.x - 23f * s, center.y - 19f * s)
    }
    drawCatLayer(art, "head", topLeft, size, headColor, alpha)
    if (borderColor.alpha > 0f) drawCatLayer(art, "outline", topLeft, size, borderColor, alpha)
    if (innerEarAlpha > 0f) drawCatLayer(art, "ears", topLeft, size, null, innerEarAlpha * alpha)
    drawCatLayer(art, expression.layer, topLeft, size, featureColor, alpha)
}

@Composable
internal fun PeekingCat(modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val bodyColor = lerp(theme.sidebarBackground.copy(alpha = 1f), theme.componentBackground, 0.72f)
    val pawColor = lerp(bodyColor, theme.textColor, 0.08f)
    val rimColor = theme.borderColor
    val featureColor = theme.textColor
    val art = rememberCatArt("peek-body", "peek-rim", "peek-ears", "peek-face", "peek-paws", "peek-paws-rim")
    Canvas(modifier.size(58.dp, 24.dp)) {
        val unit = if (art.pixel) pixelUnit() else 1.dp.toPx()
        val artSize = Size(58f * unit, 24f * unit)
        val topLeft = Offset(0f, size.height - artSize.height)
        drawCatLayer(art, "peek-body", topLeft, artSize, bodyColor, 1f)
        drawCatLayer(art, "peek-rim", topLeft, artSize, rimColor, 1f)
        drawCatLayer(art, "peek-ears", topLeft, artSize, null, 0.72f)
        drawCatLayer(art, "peek-face", topLeft, artSize, featureColor, 1f)
        drawCatLayer(art, "peek-paws", topLeft, artSize, pawColor, 1f)
        drawCatLayer(art, "peek-paws-rim", topLeft, artSize, rimColor, 1f)
    }
}
