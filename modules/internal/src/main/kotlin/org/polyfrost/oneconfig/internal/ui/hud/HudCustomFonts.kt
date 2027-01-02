@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.hud

import androidx.compose.runtime.mutableStateMapOf
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.theme.FontFace
import org.polyfrost.design.ui.theme.FontSlot
import org.polyfrost.design.ui.theme.FontSlotSpec
import org.polyfrost.oneconfig.api.hud.v1.Font
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.internal.HudFontResolver
import org.polyfrost.oneconfig.internal.ui.screens.fontChoices
import org.polyfrost.oneconfig.internal.ui.themes.UiFonts
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs

class HudFontFaces : HudFontResolver {
    override fun resolve(family: String, weight: Int, italic: Boolean): String? = HudCustomFonts.resolve(family, weight, italic)

    override fun onChange(listener: () -> Unit) {
        HudCustomFonts.listeners += listener
    }
}

internal object HudCustomFonts {
    private sealed class Entry(val revision: Long)

    private class Ready(val faces: List<FontFace>, revision: Long) : Entry(revision)

    private class Missing(revision: Long) : Entry(revision)

    private val entries = mutableStateMapOf<String, Entry>()

    private val loading: MutableSet<String> = ConcurrentHashMap.newKeySet()

    internal val listeners: MutableList<() -> Unit> = CopyOnWriteArrayList()

    internal fun changed() {
        for (listener in listeners) listener()
    }

    fun resolve(family: String, weight: Int, italic: Boolean): String? = face(family, weight, italic)?.key

    fun face(family: String, weight: Int, italic: Boolean): FontFace? =
        (entry(family) as? Ready)?.let { pickHudFace(it.faces, weight, italic) }

    fun missing(family: String): Boolean = entry(family) is Missing

    internal fun reset() {
        entries.clear()
        loading.clear()
    }

    private fun entry(family: String): Entry? {
        if (family.isEmpty()) return null
        val entry = entries[family]
        if (entry != null && entry.revision == UiFonts.revision) return entry
        request(family)
        return entries[family]
    }

    private fun request(family: String) {
        if (!loading.add(family)) return
        val revision = UiFonts.revision
        UiFonts.background.execute {
            val faces = try {
                synchronized(UiFonts.work) {
                    UiFonts.loader.load(emptyMap(), mapOf(FontSlot.Sans to FontSlotSpec(family)))
                }.slots[FontSlot.Sans]?.faces.orEmpty()
            } catch (_: RuntimeException) {
                emptyList()
            }
            UiFonts.ui.execute {
                loading.remove(family)
                entries[family] = if (faces.isEmpty()) Missing(revision) else Ready(faces, revision)
                changed()
            }
        }
    }
}

internal fun pickHudFace(faces: List<FontFace>, weight: Int, italic: Boolean): FontFace? =
    faces.minWithOrNull(
        compareBy<FontFace>({ it.italic != italic }, { abs(it.weight - weight) }, { if (weight >= 400) -it.weight else it.weight }),
    )

internal sealed interface HudFontChoice {
    data class Builtin(val font: Font) : HudFontChoice

    data class Family(val name: String) : HudFontChoice
}

internal fun hudFontChoice(hud: Hud): HudFontChoice =
    if (hud.fontFamily.isEmpty()) HudFontChoice.Builtin(hud.font) else HudFontChoice.Family(hud.fontFamily)

internal fun hudFontChoices(families: List<String>, picked: HudFontChoice? = null): List<HudFontChoice> =
    Font.entries.map { HudFontChoice.Builtin(it) } +
        fontChoices(families, (picked as? HudFontChoice.Family)?.name).map { HudFontChoice.Family(it) }

internal fun hudFontLabel(choice: HudFontChoice): String = when (choice) {
    is HudFontChoice.Builtin -> choice.font.name
    is HudFontChoice.Family -> choice.name
}

internal fun applyHudFontChoice(hud: Hud, choice: HudFontChoice) {
    when (choice) {
        is HudFontChoice.Builtin -> {
            hud.font = choice.font
            hud.fontFamily = ""
        }
        is HudFontChoice.Family -> hud.fontFamily = choice.name
    }
}
