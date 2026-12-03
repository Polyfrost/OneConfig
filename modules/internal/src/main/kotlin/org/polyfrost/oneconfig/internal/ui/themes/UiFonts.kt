@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.internal.themes.UITheme
import org.polyfrost.design.ui.theme.FontLoader
import org.polyfrost.design.ui.theme.FontProblem
import org.polyfrost.design.ui.theme.FontSlot
import org.polyfrost.design.ui.theme.FontSlotSpec
import org.polyfrost.design.ui.theme.LoadedFonts
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.oneconfig.internal.ui.screens.THEMES_ID
import java.nio.file.Files
import java.nio.file.Path

object UiFonts {
    const val MIN_SIZE_ADJUST = 0.75f

    const val MAX_SIZE_ADJUST = 1.25f

    val folder: Path by lazy { ConfigManager.core().folder.resolve("OneConfig").resolve("fonts") }

    private val loader by lazy { FontLoader(folder, emptyList()) }

    var picks by mutableStateOf<Map<FontSlot, FontSlotSpec>>(emptyMap())
        private set

    var families by mutableStateOf<List<String>>(emptyList())
        private set

    private var loaded by mutableStateOf(LoadedFonts.None)

    private class Applied(val base: UITheme, val fonts: LoadedFonts, val theme: UITheme)

    @Volatile
    private var applied: Applied? = null

    fun apply(theme: UITheme): UITheme {
        val fonts = loaded
        if (fonts.slots.isEmpty()) return theme
        applied?.let { if (it.base === theme && it.fonts === fonts) return it.theme }
        val result = fonts.applyTo(theme) as? UITheme ?: theme
        applied = Applied(theme, fonts, result)
        return result
    }

    fun unwrap(theme: UITheme): UITheme = applied?.takeIf { it.theme === theme }?.base ?: theme

    fun problems(slot: FontSlot): List<FontProblem> = loaded.problems.filter { it.slot == slot }

    fun loadFromConfig() {
        picks = FontSlot.entries.mapNotNull { slot ->
            val saved = stored(slot)
            saved.family.trim().takeIf { it.isNotEmpty() }?.let { slot to FontSlotSpec(it, sizeAdjust = clampSize(saved.size)) }
        }.toMap()
        reload()
    }

    fun rescan() {
        ensureFolder()
        families = loader.families(includeSystem = false).map { it.name }
        reload()
    }

    fun pick(slot: FontSlot, family: String?) {
        val current = stored(slot)
        val name = family?.trim().orEmpty()
        if (name == current.family) return
        store(slot, Stored(name, current.size))
    }

    fun setSizeAdjust(slot: FontSlot, value: Float) {
        val current = stored(slot)
        val size = clampSize(value)
        if (size == current.size) return
        store(slot, Stored(current.family, size))
    }

    fun openFolder(): Boolean = ensureFolder() && DesktopHelper.open(folder.toFile())

    fun clampSize(value: Float): Float =
        if (value.isNaN()) 1f else (Math.round(value.coerceIn(MIN_SIZE_ADJUST, MAX_SIZE_ADJUST) * 100f) / 100f)

    private fun ensureFolder(): Boolean = try {
        Files.createDirectories(folder)
        true
    } catch (_: Exception) {
        false
    }

    private fun reload() {
        val current = picks
        loaded = if (current.isEmpty()) LoadedFonts.None else loader.load(emptyMap(), current)
    }

    private class Stored(val family: String, val size: Float)

    private fun stored(slot: FontSlot): Stored = when (slot) {
        FontSlot.Sans -> Stored(ThemeConfig.fontSans, ThemeConfig.fontSansSize)
        FontSlot.Display -> Stored(ThemeConfig.fontDisplay, ThemeConfig.fontDisplaySize)
        FontSlot.Mono -> Stored(ThemeConfig.fontMono, ThemeConfig.fontMonoSize)
        FontSlot.Pixel -> Stored(ThemeConfig.fontPixel, ThemeConfig.fontPixelSize)
    }

    private fun store(slot: FontSlot, value: Stored) {
        when (slot) {
            FontSlot.Sans -> {
                ThemeConfig.fontSans = value.family
                ThemeConfig.fontSansSize = value.size
            }
            FontSlot.Display -> {
                ThemeConfig.fontDisplay = value.family
                ThemeConfig.fontDisplaySize = value.size
            }
            FontSlot.Mono -> {
                ThemeConfig.fontMono = value.family
                ThemeConfig.fontMonoSize = value.size
            }
            FontSlot.Pixel -> {
                ThemeConfig.fontPixel = value.family
                ThemeConfig.fontPixelSize = value.size
            }
        }
        try {
            ConfigManager.active().save(THEMES_ID)
        } catch (_: Exception) {}
        loadFromConfig()
    }
}
