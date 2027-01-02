@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.themes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.internal.themes.UITheme
import org.polyfrost.design.ui.theme.FontInstall
import org.polyfrost.design.ui.theme.FontLoader
import org.polyfrost.design.ui.theme.FontProblem
import org.polyfrost.design.ui.theme.FontProblemReason
import org.polyfrost.design.ui.theme.FontSlot
import org.polyfrost.design.ui.theme.FontSlotSpec
import org.polyfrost.design.ui.theme.LoadedFonts
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.hud.HudCustomFonts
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

    internal val loader: FontLoader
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

    private var scanned = 0L

    internal var revision by mutableLongStateOf(0L)
        private set

    internal val work = Any()

    private var source: String? = null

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

    internal fun follow(spec: CustomThemeSpec?) {
        val id = spec?.themeId
        val next = spec?.fontSpecs().orEmpty()
        if (id == source && next == picks) return
        if (id != source) {
            source = id
            loaded = LoadedFonts.None
        }
        usePicks(next)
    }

    internal fun usePicks(next: Map<FontSlot, FontSlotSpec>) {
        picks = next
        reload()
    }

    internal fun useLoader(loader: FontLoader) {
        fontLoader = loader
    }

    private class Scan(val order: Long, val families: List<String>)

    fun rescan() {
        background.execute {
            val scan = synchronized(work) {
                ensureFolder()
                scan()
            }
            ui.execute { show(scan) }
        }
        reload()
    }

    private fun scan(): Scan = Scan(++scanned, loader.families(includeSystem = false).map { it.name })

    private fun show(scan: Scan) {
        if (scan.order <= revision) return
        revision = scan.order
        families = scan.families
        HudCustomFonts.changed()
    }

    internal class InstallFailure(val file: String, val reason: FontProblemReason)

    internal class InstallResult(val families: List<String>, val failures: List<InstallFailure>)

    internal fun install(paths: List<Path>, onDone: (InstallResult) -> Unit) {
        if (paths.isEmpty()) return
        background.execute {
            val (result, scan) = synchronized(work) {
                val outcomes = paths.map { it to loader.install(it) }
                InstallResult(
                    outcomes.mapNotNull { (it.second as? FontInstall.Installed)?.family }.distinct(),
                    outcomes.mapNotNull { (path, outcome) ->
                        (outcome as? FontInstall.Failed)?.let { InstallFailure(path.fileName?.toString() ?: path.toString(), it.reason) }
                    },
                ) to scan()
            }
            ui.execute {
                show(scan)
                reload()
                onDone(result)
            }
        }
    }

    fun openFolder(): Boolean = ensureFolder() && DesktopHelper.open(folder.toFile())

    fun clampSize(value: Float): Float =
        if (value.isNaN()) 1f else (Math.round(value.coerceIn(MIN_SIZE_ADJUST, MAX_SIZE_ADJUST) * 100f) / 100f)

    private fun ensureFolder(): Boolean = try {
        Files.createDirectories(loader.fontsFolder ?: folder)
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
}
