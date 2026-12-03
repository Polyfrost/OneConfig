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
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.oneconfig.internal.ui.screens.THEMES_ID
import org.polyfrost.oneconfig.utils.v1.Multithreading
import java.lang.ref.WeakReference
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger

object UiFonts {
    const val MIN_SIZE_ADJUST = 0.75f

    const val MAX_SIZE_ADJUST = 1.25f

    val folder: Path by lazy { ConfigManager.core().folder.resolve("OneConfig").resolve("fonts") }

    private var fontLoader: FontLoader? = null

    private val loader: FontLoader
        get() = fontLoader ?: FontLoader(folder, emptyList()).also { fontLoader = it }

    internal var background: Executor = Executor { Multithreading.submit(it) }

    internal var ui: Executor = Executor { Platform.screen().runOnUiThread(it) }

    var picks by mutableStateOf<Map<FontSlot, FontSlotSpec>>(emptyMap())
        private set

    var families by mutableStateOf<List<String>>(emptyList())
        private set

    internal var onLoaded: () -> Unit = {}

    private var loaded by mutableStateOf(LoadedFonts.None)

    private val loadRequest = AtomicInteger()

    private val scanRequest = AtomicInteger()

    private val work = Any()

    private class Applied(val base: UITheme, val fonts: LoadedFonts, val theme: UITheme)

    private class Produced(theme: UITheme, val base: UITheme) {
        val theme = WeakReference(theme)
    }

    @Volatile
    private var applied: Applied? = null

    private val produced = ArrayList<Produced>()

    fun apply(theme: UITheme): UITheme {
        val base = unwrap(theme)
        val fonts = loaded
        if (fonts.slots.isEmpty()) return base
        applied?.let { if (it.base === base && it.fonts === fonts) return it.theme }
        val result = fonts.applyTo(base) as? UITheme ?: base
        applied = Applied(base, fonts, result)
        if (result !== base) {
            synchronized(produced) {
                produced.removeAll { it.theme.get() == null }
                produced += Produced(result, base)
            }
        }
        return result
    }

    fun unwrap(theme: UITheme): UITheme = synchronized(produced) {
        produced.firstOrNull { it.theme.get() === theme }?.base ?: theme
    }

    fun problems(slot: FontSlot): List<FontProblem> = loaded.problems.filter { it.slot == slot }

    fun loadFromConfig() {
        usePicks(
            FontSlot.entries.mapNotNull { slot ->
                val saved = stored(slot)
                saved.family.trim().takeIf { it.isNotEmpty() }?.let { slot to FontSlotSpec(it, sizeAdjust = clampSize(saved.size)) }
            }.toMap(),
        )
    }

    internal fun usePicks(next: Map<FontSlot, FontSlotSpec>) {
        picks = next
        reload()
    }

    internal fun useLoader(loader: FontLoader) {
        fontLoader = loader
    }

    fun rescan() {
        val request = scanRequest.incrementAndGet()
        background.execute {
            val found = synchronized(work) {
                ensureFolder()
                loader.families(includeSystem = false).map { it.name }
            }
            ui.execute { if (scanRequest.get() == request) families = found }
        }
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
        val request = loadRequest.incrementAndGet()
        if (current.isEmpty()) {
            publish(request, LoadedFonts.None)
            return
        }
        background.execute {
            val fonts = synchronized(work) { loader.load(emptyMap(), current) }
            ui.execute { publish(request, fonts) }
        }
    }

    private fun publish(request: Int, fonts: LoadedFonts) {
        if (loadRequest.get() != request || loaded === fonts) return
        loaded = fonts
        onLoaded()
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
