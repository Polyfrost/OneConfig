package org.polyfrost.oneconfig.api.hud.v1

import org.polyfrost.oneconfig.api.hud.v1.internal.HudFontResolver
import java.util.ServiceConfigurationError
import java.util.ServiceLoader

internal object HudFonts {
    private const val BOLD_WEIGHT = 700

    private val service: HudFontResolver? by lazy {
        try {
            ServiceLoader.load(HudFontResolver::class.java, HudFontResolver::class.java.classLoader).firstOrNull()
        } catch (_: ServiceConfigurationError) {
            null
        }
    }

    @Volatile
    var override: HudFontResolver? = null

    fun resolve(family: String, weight: Int, italic: Boolean): String? {
        if (family.isEmpty()) return null
        val resolver = override ?: service ?: return null
        return try {
            resolver.resolve(family, weight, italic)
        } catch (_: RuntimeException) {
            null
        }
    }

    fun weightOf(hud: Hud): Int = when {
        hud.textBold || hud.textWeight == Weight.Bold -> BOLD_WEIGHT
        hud.textWeight == Weight.Thin -> 100
        hud.textWeight == Weight.Medium -> 500
        hud.textWeight == Weight.Black -> 900
        else -> 400
    }

    fun regularOf(hud: Hud): String? = resolve(hud.fontFamily, weightOf(hud), hud.textItalic)

    fun keysOf(hud: Hud): HudFontKeys? {
        val family = hud.fontFamily
        if (family.isEmpty()) return null
        val weight = weightOf(hud)
        val bold = maxOf(weight, BOLD_WEIGHT)
        val regular = resolve(family, weight, hud.textItalic) ?: return null
        return HudFontKeys(
            regular,
            resolve(family, bold, hud.textItalic) ?: regular,
            resolve(family, weight, true) ?: regular,
            resolve(family, bold, true) ?: regular,
        )
    }

    fun nameOf(hud: Hud): String? =
        keysOf(hud)?.regular ?: if (hud.font == Font.Poppins) hud.getPoppinsFontName() else null
}

internal data class HudFontKeys(val regular: String, val bold: String, val italic: String, val boldItalic: String) {
    fun pick(bold: Boolean, italic: Boolean): String = when {
        bold && italic -> boldItalic
        bold -> this.bold
        italic -> this.italic
        else -> regular
    }
}
