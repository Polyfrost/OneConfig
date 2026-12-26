@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.snapshots.Snapshot
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.copy
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.ConcurrentHashMap

@ExperimentalOneConfigUiApi
public data class HudStyle(
    public val font: Font = Font.Minecraft,
    public val textColor: PolyColor = PolyColor(0xFFFFFFFF.toInt()),
    public val shadow: Boolean = false,
    public val shadowColor: PolyColor = PolyColor(0x40000000),
    public val background: Boolean = true,
    public val backgroundColor: PolyColor = PolyColor(0x80000000.toInt()),
    public val border: Boolean = false,
    public val borderColor: PolyColor = PolyColor(0xFF000000.toInt()),
    public val borderSize: Float = 1f,
    public val radius: Float = 4f,
    public val padding: Float = 4f,
    public val scale: Float = 1f,
    public val textScale: Float = 1f,
    public val textWeight: Weight = Weight.Regular,
    public val caseType: Int = 0,
    public val textBold: Boolean = false,
    public val textItalic: Boolean = false,
    public val textUnderline: Boolean = false,
    public val shadowOffsetX: Float = 2f,
    public val shadowOffsetY: Float = 2f,
    public val paddingTop: Float? = null,
    public val paddingBottom: Float? = null,
    public val paddingLeft: Float? = null,
    public val paddingRight: Float? = null,
    public val useGuiScale: Boolean = true,
    public val fontFamily: String = "",
) {
    @Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
    public constructor(
        font: Font = Font.Minecraft,
        textColor: PolyColor = PolyColor(0xFFFFFFFF.toInt()),
        shadow: Boolean = false,
        shadowColor: PolyColor = PolyColor(0x40000000),
        background: Boolean = true,
        backgroundColor: PolyColor = PolyColor(0x80000000.toInt()),
        border: Boolean = false,
        borderColor: PolyColor = PolyColor(0xFF000000.toInt()),
        borderSize: Float = 1f,
        radius: Float = 4f,
        padding: Float = 4f,
        scale: Float = 1f,
        textScale: Float = 1f,
        textWeight: Weight = Weight.Regular,
        caseType: Int = 0,
        textBold: Boolean = false,
        textItalic: Boolean = false,
        textUnderline: Boolean = false,
        shadowOffsetX: Float = 2f,
        shadowOffsetY: Float = 2f,
        paddingTop: Float? = null,
        paddingBottom: Float? = null,
        paddingLeft: Float? = null,
        paddingRight: Float? = null,
        useGuiScale: Boolean = true,
    ) : this(
        font, textColor, shadow, shadowColor, background, backgroundColor, border, borderColor, borderSize, radius, padding, scale, textScale, textWeight, caseType, textBold, textItalic, textUnderline, shadowOffsetX, shadowOffsetY, paddingTop, paddingBottom, paddingLeft, paddingRight, useGuiScale,
        "",
    )

    @Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
    public fun copy(
        font: Font = this.font,
        textColor: PolyColor = this.textColor,
        shadow: Boolean = this.shadow,
        shadowColor: PolyColor = this.shadowColor,
        background: Boolean = this.background,
        backgroundColor: PolyColor = this.backgroundColor,
        border: Boolean = this.border,
        borderColor: PolyColor = this.borderColor,
        borderSize: Float = this.borderSize,
        radius: Float = this.radius,
        padding: Float = this.padding,
        scale: Float = this.scale,
        textScale: Float = this.textScale,
        textWeight: Weight = this.textWeight,
        caseType: Int = this.caseType,
        textBold: Boolean = this.textBold,
        textItalic: Boolean = this.textItalic,
        textUnderline: Boolean = this.textUnderline,
        shadowOffsetX: Float = this.shadowOffsetX,
        shadowOffsetY: Float = this.shadowOffsetY,
        paddingTop: Float? = this.paddingTop,
        paddingBottom: Float? = this.paddingBottom,
        paddingLeft: Float? = this.paddingLeft,
        paddingRight: Float? = this.paddingRight,
        useGuiScale: Boolean = this.useGuiScale,
    ): HudStyle = HudStyle(
        font, textColor, shadow, shadowColor, background, backgroundColor, border, borderColor, borderSize, radius, padding, scale, textScale, textWeight, caseType, textBold, textItalic, textUnderline, shadowOffsetX, shadowOffsetY, paddingTop, paddingBottom, paddingLeft, paddingRight, useGuiScale,
        fontFamily,
    )
}

@ExperimentalOneConfigUiApi
public object HudStyles {
    private val defaults = ConcurrentHashMap<String, HudStyle>()
    private val builtInStyles = ConcurrentHashMap<Class<out Hud>, HudStyle>()
    private val stock = HudStyle()

    @JvmStatic
    public val builtIn: HudStyle get() = HudStyle()

    @JvmStatic
    public fun getDefault(modId: String): HudStyle = defaults[modId]?.deepCopy() ?: HudStyle()

    /**
     * Sets the style new and untouched HUDs of [modId] use. A field left equal to a stock [HudStyle] keeps each HUD
     * class's own built-in value, and HUD values that differ from the previous default are never overwritten.
     */
    @JvmStatic
    public fun setDefault(modId: String, style: HudStyle) {
        val next = style.deepCopy()
        val previous = defaults.put(modId, next)
        if (previous == next) return
        Snapshot.withMutableSnapshot { forEachHud(modId) { applyStyle(it, previous, next) } }
    }

    @JvmStatic
    public fun applyToAll(modId: String, block: (Hud) -> Unit) {
        Snapshot.withMutableSnapshot { forEachHud(modId, block) }
    }

    internal fun applyDefaultTo(hud: Hud) {
        val modId = hud.configId ?: return
        val style = defaults[modId] ?: return
        applyStyle(hud, null, style)
    }

    internal fun captureBuiltIn(hud: Hud) {
        if (hud is OneConfigHudCompat || builtInStyles.containsKey(hud.javaClass)) return
        builtInStyles.putIfAbsent(hud.javaClass, styleOf(hud))
    }

    private fun styleOf(hud: Hud): HudStyle = HudStyle(
        font = hud.font,
        textColor = hud.textPolyColor.copy(),
        shadow = hud.showShadow,
        shadowColor = hud.shadowPolyColor.copy(),
        background = hud.showBackground,
        backgroundColor = hud.bgPolyColor.copy(),
        border = hud.borderEnabled,
        borderColor = hud.borderPolyColor.copy(),
        borderSize = hud.borderSize,
        radius = hud.bgRadius,
        scale = hud.customScale,
        textScale = hud.textScale,
        textWeight = hud.textWeight,
        caseType = hud.caseType,
        textBold = hud.textBold,
        textItalic = hud.textItalic,
        textUnderline = hud.textUnderline,
        shadowOffsetX = hud.shadowOffsetX,
        shadowOffsetY = hud.shadowOffsetY,
        paddingTop = hud.padTop,
        paddingBottom = hud.padBottom,
        paddingLeft = hud.padLeft,
        paddingRight = hud.padRight,
        useGuiScale = hud.useGuiScale,
        fontFamily = hud.fontFamily,
    )

    private inline fun forEachHud(modId: String, block: (Hud) -> Unit) {
        val seen = Collections.newSetFromMap(IdentityHashMap<Hud, Boolean>())
        for (hud in HudManager.providers().toList()) if (hud.configId == modId && seen.add(hud)) block(hud)
        for (hud in HudManager.activeInstances.toList()) if (hud.configId == modId && seen.add(hud)) block(hud)
    }

    private fun applyStyle(hud: Hud, previous: HudStyle?, to: HudStyle) {
        val builtIn = builtInStyles[hud.javaClass] ?: stock
        fun <T> resolve(style: HudStyle?, pick: (HudStyle) -> T): T {
            if (style == null) return pick(builtIn)
            val value = pick(style)
            return if (value == pick(stock)) pick(builtIn) else value
        }
        fun resolveColor(style: HudStyle?, pick: (HudStyle) -> PolyColor): PolyColor {
            if (style == null) return pick(builtIn)
            val value = pick(style)
            return if (value.sameAs(pick(stock))) pick(builtIn) else value
        }
        fun <T> kept(current: T, pick: (HudStyle) -> T): Boolean = current == resolve(previous, pick)
        fun keptColor(current: PolyColor, pick: (HudStyle) -> PolyColor): Boolean = current.sameAs(resolveColor(previous, pick))
        fun <T> target(pick: (HudStyle) -> T): T = resolve(to, pick)
        fun targetColor(pick: (HudStyle) -> PolyColor): PolyColor = resolveColor(to, pick).copy()
        fun fontSource(style: HudStyle?): HudStyle =
            if (style == null || (style.font == stock.font && style.fontFamily == stock.fontFamily)) builtIn else style
        fun side(style: HudStyle?, pick: (HudStyle) -> Float?): Float {
            if (style != null) {
                val value = pick(style) ?: style.padding
                if (value != stock.padding || style.padding != stock.padding) return value
            }
            return pick(builtIn) ?: builtIn.padding
        }
        val fromFont = fontSource(previous)
        if (hud.font == fromFont.font && hud.fontFamily == fromFont.fontFamily) {
            val toFont = fontSource(to)
            hud.font = toFont.font
            hud.fontFamily = toFont.fontFamily
        }
        if (keptColor(hud.textPolyColor) { it.textColor }) hud.textPolyColor = targetColor { it.textColor }
        if (kept(hud.showShadow) { it.shadow }) hud.showShadow = target { it.shadow }
        if (keptColor(hud.shadowPolyColor) { it.shadowColor }) hud.shadowPolyColor = targetColor { it.shadowColor }
        if (hud.hasBackground()) {
            if (kept(hud.showBackground) { it.background }) hud.showBackground = target { it.background }
            if (keptColor(hud.bgPolyColor) { it.backgroundColor }) hud.bgPolyColor = targetColor { it.backgroundColor }
            if (hud.hasBorder()) {
                if (kept(hud.borderEnabled) { it.border }) hud.borderEnabled = target { it.border }
                if (keptColor(hud.borderPolyColor) { it.borderColor }) hud.borderPolyColor = targetColor { it.borderColor }
                if (kept(hud.borderSize) { it.borderSize }) hud.borderSize = target { it.borderSize }
            }
            if (kept(hud.bgRadius) { it.radius }) hud.bgRadius = target { it.radius }
        }
        if (hud.padTop == side(previous) { it.paddingTop }) hud.padTop = side(to) { it.paddingTop }
        if (hud.padBottom == side(previous) { it.paddingBottom }) hud.padBottom = side(to) { it.paddingBottom }
        if (hud.padLeft == side(previous) { it.paddingLeft }) hud.padLeft = side(to) { it.paddingLeft }
        if (hud.padRight == side(previous) { it.paddingRight }) hud.padRight = side(to) { it.paddingRight }
        if (kept(hud.customScale) { it.scale }) hud.customScale = target { it.scale }
        if (kept(hud.textScale) { it.textScale }) hud.textScale = target { it.textScale }
        if (kept(hud.textWeight) { it.textWeight }) hud.textWeight = target { it.textWeight }
        if (kept(hud.caseType) { it.caseType }) hud.caseType = target { it.caseType }
        if (kept(hud.textBold) { it.textBold }) hud.textBold = target { it.textBold }
        if (kept(hud.textItalic) { it.textItalic }) hud.textItalic = target { it.textItalic }
        if (kept(hud.textUnderline) { it.textUnderline }) hud.textUnderline = target { it.textUnderline }
        if (kept(hud.shadowOffsetX) { it.shadowOffsetX }) hud.shadowOffsetX = target { it.shadowOffsetX }
        if (kept(hud.shadowOffsetY) { it.shadowOffsetY }) hud.shadowOffsetY = target { it.shadowOffsetY }
        val useGuiScale = target { it.useGuiScale }
        if (kept(hud.useGuiScale) { it.useGuiScale } && hud.useGuiScale != useGuiScale) {
            if (!useGuiScale) hud.fixedGuiScale = Platform.compatibility().options().guiScale.takeIf { it > 0f } ?: 1f
            hud.useGuiScale = useGuiScale
        }
    }

    private fun PolyColor.sameAs(other: PolyColor): Boolean =
        rawArgb == other.rawArgb && chroma == other.chroma && chromaSpeed == other.chromaSpeed

    private fun HudStyle.deepCopy(): HudStyle = copy(
        textColor = textColor.copy(),
        shadowColor = shadowColor.copy(),
        backgroundColor = backgroundColor.copy(),
        borderColor = borderColor.copy(),
    )
}
