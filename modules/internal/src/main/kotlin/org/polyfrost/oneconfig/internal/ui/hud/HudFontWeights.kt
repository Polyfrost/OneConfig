package org.polyfrost.oneconfig.internal.ui.hud

import org.polyfrost.oneconfig.api.hud.v1.Font
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.Weight
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.hudPanelText
import kotlin.math.abs

private val Weight.value: Int
    get() = when (this) {
        Weight.Thin -> 100
        Weight.Regular -> 400
        Weight.Medium -> 500
        Weight.Bold -> 700
        Weight.Black -> 900
    }

/** The installed font drawn for this HUD, or null when that is [Hud.font] because none is picked or it was removed */
private val Hud.installedFont: String?
    get() = fontFamily.takeIf { it.isNotEmpty() && !HudCustomFonts.missing(it) }

/**
 * The weight each [Weight] is drawn as in [hud]'s font, which is another one when the font has no face for it
 *
 * Every weight stands for itself while an installed font is still loading
 */
internal fun drawnWeights(hud: Hud): Map<Weight, Weight> {
    val family = hud.installedFont
    if (family != null) {
        return drawnWeights { HudCustomFonts.face(family, it, hud.textItalic)?.weight }
    }
    return Weight.entries.associateWith { if (hud.font == Font.Minecraft) Weight.Regular else it }
}

/** Weights that get the same face from [faceWeight] are all drawn as the one closest to that face */
internal fun drawnWeights(faceWeight: (Int) -> Int?): Map<Weight, Weight> {
    val faces = Weight.entries.associateWith { faceWeight(it.value) ?: return Weight.entries.associateWith { weight -> weight } }
    return faces.mapValues { (_, face) -> faces.keys.filter { faces[it] == face }.minBy { abs(it.value - face) } }
}

/** Why [weight] can't be picked for [huds], or null when the font of at least one of them has it */
internal fun weightUnavailableReason(huds: Collection<Hud>, weight: Weight): String? {
    if (huds.any { drawnWeights(it)[weight] == weight }) return null
    // the Minecraft font has no bold weight, but the Bold button does the same
    if (weight == Weight.Bold && huds.all { it.font == Font.Minecraft && it.installedFont == null }) {
        return hudPanelText("weight_unavailable_bold", "Unavailable with this font. Use the Bold button instead.")
    }
    return hudPanelText("weight_unavailable", "Unavailable with this font")
}
