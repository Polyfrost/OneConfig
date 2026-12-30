package org.polyfrost.oneconfig.internal

import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.design.ui.internal.themes.GlassTint
import org.polyfrost.design.ui.internal.themes.PaletteAccent
import org.polyfrost.design.ui.internal.themes.ReduceTransparency
import org.polyfrost.design.ui.internal.themes.pixelGridMode
import org.polyfrost.design.ui.internal.themes.uiScalePercent
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.annotations.Color
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.Include
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.internal.ui.shell.ShellController
import org.polyfrost.oneconfig.internal.ui.sound.SoundThemeSelection
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundEvent
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import org.polyfrost.oneconfig.internal.ui.themes.PrefsSync
import java.nio.file.Files

open class ThemeConfig : Config("themes.json", "assets/oneconfig/brand/oneconfig-icon.svg", "Themes", Category.QOL) {

    init {
        INSTANCE = this
    }

    override fun initialize(byConfigManager: Boolean) {
        if (tree == null) {
            polyfrostedRenameApplied = !Files.exists(ConfigManager.active().folder.resolve(id))
            preferencesMigrated = false
            soundTheme = SOUND_THEME_MATCH
            reduceTransparency = false
            glassTint = GlassTint.CLEAR
            paletteAccents = ""
        }
        super.initialize(byConfigManager)
        if (tree == null) {
            return
        }
        for (option in ANIMATION_OPTIONS) hideIf(option, "animations")
        for (option in TRANSPARENCY_OPTIONS) hideIf(option) { reduceTransparency }
        addCallback<Number>("pageOpacity") { v ->
            pageOpacity = v.toFloat()
            updateAppearance()
            false
        }
        addCallback<Number>("sidebarOpacity") { v ->
            sidebarOpacity = v.toFloat()
            updateAppearance()
            false
        }
        addCallback<Number>("glowOpacity") { v ->
            glowOpacity = v.toFloat()
            updateAppearance()
            false
        }
        addCallback<Boolean>("reduceTransparency") { v ->
            reduceTransparency = v
            ReduceTransparency.enabled = v
            PrefsSync.reduceTransparency(v)
            updateAppearance()
            false
        }
        addCallback<Boolean>("animations") { v ->
            PrefsSync.animations(v)
            false
        }
        addCallback<Number>("uiScale") { v ->
            uiScalePercent = v.toFloat()
            PrefsSync.uiScale(v.toFloat())
            false
        }
        addCallback<Number>("pixelGrid") { v ->
            pixelGridMode = v.toInt()
            false
        }
        addCallback<Boolean>("reducedMotion") { v ->
            PrefsSync.reducedMotion(v)
            false
        }
        addCallback<Boolean>("enableBackgroundBlur") { v ->
            PrefsSync.backgroundBlur(v)
            false
        }
        addCallback<Boolean>("guiOpenAnimation") { v ->
            PrefsSync.guiOpenAnimation(v)
            false
        }
        addCallback<Number>("glassTint") { v ->
            GlassTint.mode = v.toInt()
            false
        }
        addCallback<String>("paletteAccents") { v ->
            PaletteAccent.load(v)
            false
        }
        addCallback<Number>("soundTheme") { v ->
            SoundThemeSelection.value = v.toInt()
            UiSounds.onSoundThemeChanged(UiSoundEvent.CLICK)
            false
        }
    }

    override fun onInitialized(tree: Tree) {
        if (!preferencesMigrated) migrateFromPreferences(tree)
        updateAppearance()
        uiScalePercent = uiScale
        pixelGridMode = pixelGrid
        SoundThemeSelection.value = soundTheme
        GlassTint.mode = glassTint
        ReduceTransparency.enabled = reduceTransparency
        PaletteAccent.load(paletteAccents)
        PrefsSync.sync()
    }

    private fun migrateFromPreferences(tree: Tree) {
        val legacy = ConfigManager.active().folder.resolve(PREFERENCES_ID)
        if (Files.exists(legacy)) {
            val old = try {
                ConfigManager.active().getNoRegister(legacy)
            } catch (e: Exception) {
                LOGGER.error("Failed to read {} to move appearance settings into {}, retrying on the next load", PREFERENCES_ID, id, e)
                return
            }
            if (old != null) {
                for (key in MOVED_FROM_PREFERENCES) {
                    val value = old.get(key)
                    if (value !is Property<*>) continue
                    try {
                        getProperty(tree, key).overwrite(value, false, false, null)
                    } catch (e: Exception) {
                        LOGGER.error("Failed to move {} from {} into {}", key, PREFERENCES_ID, id, e)
                    }
                }
            }
        }
        preferencesMigrated = true
        save()
    }

    private fun persist(option: String, value: Any): Boolean {
        if (tree == null) return false
        getProperty(option).setAs(value)
        save()
        return true
    }

    companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/Themes")

        private const val PREFERENCES_ID = "oneconfig.json"

        private val MOVED_FROM_PREFERENCES: Array<String> = arrayOf("uiScale", "pixelGrid", "pageOpacity", "sidebarOpacity", "glowOpacity", "enableBackgroundBlur", "guiOpenAnimation", "guiClosingAnimation", "animationTime", "showPageAnimations", "pageAnimationDuration", "reducedMotion", "showOpeningPageAnimation")

        private val ANIMATION_OPTIONS: Array<String> = arrayOf("reducedMotion", "guiOpenAnimation", "guiClosingAnimation", "animationTime", "showPageAnimations", "pageAnimationDuration", "showOpeningPageAnimation")

        private val TRANSPARENCY_OPTIONS: Array<String> = arrayOf("pageOpacity", "sidebarOpacity", "glowOpacity", "enableBackgroundBlur")

        const val SOUND_THEME_MATCH: Int = 0
        const val SOUND_THEME_ONECONFIG: Int = 1
        const val SOUND_THEME_MINECRAFT: Int = 2

        @Include @JvmField var activeTheme: String = "Polyfrosted Dark"

        @Color(title = "Accent Color", description = "The accent color of the OneConfig Interface", icon = "paintbrush", gradient = true) @JvmField var accentColor: PolyColor = PolyColor(0xFF2B4BFF.toInt())

        @Switch(title = "Animations", description = "Turns every animation in OneConfig on or off", icon = "refresh") @JvmField var animations: Boolean = true

        @Include @JvmField var polyfrostedRenameApplied: Boolean = false

        @Include @JvmField var preferencesMigrated: Boolean = false

        @Slider(title = "oneconfig.preferences.ui_scale.title", subcategory = "oneconfig.preferences.category.gui", min = 50f, max = 200f, step = 5f, description = "oneconfig.preferences.ui_scale.description") @JvmField var uiScale: Float = 100f

        @Switch(title = "oneconfig.preferences.reduce_transparency.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.reduce_transparency.description") @JvmField var reduceTransparency: Boolean = false

        @Switch(title = "oneconfig.preferences.reduced_motion.title", subcategory = "oneconfig.preferences.category.animations", description = "oneconfig.preferences.reduced_motion.description") @JvmField var reducedMotion: Boolean = false

        @Switch(title = "oneconfig.preferences.opening_animation.title", subcategory = "oneconfig.preferences.category.animations", description = "oneconfig.preferences.opening_animation.description") @JvmField var guiOpenAnimation: Boolean = true

        @Switch(title = "oneconfig.preferences.closing_animation.title", subcategory = "oneconfig.preferences.category.animations", description = "oneconfig.preferences.closing_animation.description") @JvmField var guiClosingAnimation: Boolean = true

        @Slider(title = "oneconfig.preferences.opening_time.title", subcategory = "oneconfig.preferences.category.animations", min = 0.05f, max = 2f, step = 0.05f, description = "oneconfig.preferences.opening_time.description") @JvmField var animationTime: Float = 0.6f

        @Switch(title = "oneconfig.preferences.show_page_animations.title", subcategory = "oneconfig.preferences.category.animations", description = "oneconfig.preferences.show_page_animations.description") @JvmField var showPageAnimations: Boolean = true

        @Slider(title = "oneconfig.preferences.page_animation_duration.title", subcategory = "oneconfig.preferences.category.animations", min = 0.1f, max = 0.6f, step = 0.05f, description = "oneconfig.preferences.page_animation_duration.description") @JvmField var pageAnimationDuration: Float = 0.3f

        @Switch(title = "oneconfig.preferences.show_opening_page_animation.title", subcategory = "oneconfig.preferences.category.animations", description = "oneconfig.preferences.show_opening_page_animation.description") @JvmField var showOpeningPageAnimation: Boolean = false

        @Dropdown(title = "oneconfig.preferences.pixel_grid.title", subcategory = "oneconfig.preferences.category.advanced", options = ["oneconfig.preferences.pixel_grid.auto", "oneconfig.preferences.pixel_grid.always", "oneconfig.preferences.pixel_grid.never"], description = "oneconfig.preferences.pixel_grid.description") @JvmField var pixelGrid: Int = 0

        @Slider(title = "oneconfig.preferences.page_opacity.title", subcategory = "oneconfig.preferences.category.advanced", min = 0f, max = 100f, step = 1f, description = "oneconfig.preferences.page_opacity.description") @JvmField var pageOpacity: Float = 88f

        @Slider(title = "oneconfig.preferences.sidebar_opacity.title", subcategory = "oneconfig.preferences.category.advanced", min = 0f, max = 100f, step = 1f, description = "oneconfig.preferences.sidebar_opacity.description") @JvmField var sidebarOpacity: Float = 80f

        @Slider(title = "oneconfig.preferences.glow_opacity.title", subcategory = "oneconfig.preferences.category.advanced", min = 0f, max = 100f, step = 1f, description = "oneconfig.preferences.glow_opacity.description") @JvmField var glowOpacity: Float = 25f

        @Switch(title = "oneconfig.preferences.background_blur.title", subcategory = "oneconfig.preferences.category.advanced", description = "oneconfig.preferences.background_blur.description") @JvmField var enableBackgroundBlur: Boolean = true

        @Include @JvmField var soundTheme: Int = SOUND_THEME_MATCH

        @Include @JvmField var glassTint: Int = GlassTint.CLEAR

        @Include @JvmField var paletteAccents: String = ""

        @JvmField var INSTANCE: ThemeConfig? = null

        @JvmStatic
        fun selectSoundTheme(value: Int) {
            if (INSTANCE?.persist("soundTheme", value) != true) soundTheme = value
        }

        @JvmStatic
        fun selectGlassTint(value: Int) {
            setIncluded("glassTint", value)
        }

        @JvmStatic
        fun savePaletteAccents() {
            setIncluded("paletteAccents", PaletteAccent.encode())
        }

        private fun setIncluded(key: String, value: Any) {
            if (INSTANCE?.persist(key, value) == true) return
            if (key == "glassTint") glassTint = value as Int
            else paletteAccents = value as String
        }

        private fun updateAppearance() {
            val appearance = ShellController.shared.appearance
            if (reduceTransparency) {
                appearance.update(100f, 100f, 0f)
            } else {
                appearance.update(pageOpacity, sidebarOpacity, glowOpacity)
            }
        }
    }
}
