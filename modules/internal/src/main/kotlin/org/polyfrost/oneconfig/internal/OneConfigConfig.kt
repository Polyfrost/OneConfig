package org.polyfrost.oneconfig.internal

import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.Include
import org.polyfrost.oneconfig.api.config.v1.annotations.Keybind
import org.polyfrost.oneconfig.api.config.v1.annotations.Number
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindUtils
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.ui.hud.screens.HudDesignSession
import org.polyfrost.oneconfig.internal.ui.shell.ShellState
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicReference

open class OneConfigConfig : Config("oneconfig.json", "assets/oneconfig/brand/oneconfig-icon.svg", "OneConfig", Category.QOL) {

    init {
        INSTANCE = this
    }

    override fun initialize(byConfigManager: Boolean) {
        var hadPreferences = false
        if (tree == null) {
            percentMigrated = false
            uiSoundVolume = 100f
            uiAmbienceVolume = 100f
            hudDragUiOpacity = 60f
            hadPreferences = Files.exists(ConfigManager.active().folder.resolve(id))
        }
        super.initialize(byConfigManager)
        if (tree == null) {
            return
        }
        loadNetworkPreference()
        migrateOpeningBehavior()
        addDependency("restoreHudEditor",
                "Remember last page"
            ) { if (rememberLastPage != REMEMBER_NEVER) Property.Display.SHOWN else Property.Display.DISABLED }
        migrateToPercent(hadPreferences)
        for (option in SOUND_OPTIONS) hideIf(option, "enableUISounds")
        hideIf("pauseMenuButton") { !pauseMenuButtonAvailable }
        hideIf("showFirstLaunchMessage") { !firstLaunchMessageAvailable }
        hideIf("enableUIMusicDucking", "enableUIAmbience")
        hideIf("uiAmbienceVolume", "enableUIAmbience")
        hideIf("marqueeSelectionAnimDuration", "marqueeSelectionAnim")
        for (option in KEYBINDS_PAGE_ONLY) getProperty(option).addMetadata("keybindsPageOnly", true)
        addCallback<Boolean>("enableUIAmbience") { _ ->
            UiSounds.refreshAmbience()
            false
        }
        addCallback<Boolean>("enableUIMusicDucking") { _ ->
            UiSounds.refreshAmbience()
            false
        }
        addCallback<Float>("uiAmbienceVolume") { _ ->
            UiSounds.refreshAmbience()
            false
        }
        // also refreshed once below because a keybind loaded from disk carries no action
        addCallback<OneConfigKeybind>("oneConfigKeybind") { kb ->
            refreshKeybind(kb)
            false
        }
        refreshKeybind(oneConfigKeybind)
        addCallback<OneConfigKeybind>("minimalMenuKeybind") { _ ->
            refreshMinimalKeybind()
            false
        }
        refreshMinimalKeybind()
        addCallback<OneConfigKeybind>("searchKeybind") { _ ->
            refreshSearchKeybind()
            false
        }
        refreshSearchKeybind()
        addCallback<OneConfigKeybind>("paletteKeybind") { _ ->
            refreshPaletteKeybind()
            false
        }
        refreshPaletteKeybind()
        addCallback<OneConfigKeybind>("hudDuplicateKeybind") { _ ->
            refreshHudDuplicateKeybind()
            false
        }
        refreshHudDuplicateKeybind()
        addCallback<OneConfigKeybind>("hudSettingsKeybind") { _ ->
            refreshHudSettingsKeybind()
            false
        }
        refreshHudSettingsKeybind()
        addCallback<OneConfigKeybind>("hudVisibilityKeybind") { _ ->
            refreshHudVisibilityKeybind()
            false
        }
        refreshHudVisibilityKeybind()
        addCallback<OneConfigKeybind>("hudResetKeybind") { _ ->
            refreshHudResetKeybind()
            false
        }
        refreshHudResetKeybind()
        addCallback<OneConfigKeybind>("hudCopyKeybind") { _ ->
            refreshHudCopyKeybind()
            false
        }
        refreshHudCopyKeybind()
        addCallback<OneConfigKeybind>("hudCutKeybind") { _ ->
            refreshHudCutKeybind()
            false
        }
        refreshHudCutKeybind()
        addCallback<OneConfigKeybind>("hudPasteKeybind") { _ ->
            refreshHudPasteKeybind()
            false
        }
        refreshHudPasteKeybind()
        addCallback<OneConfigKeybind>("hudDeleteKeybind") { _ ->
            refreshHudDeleteKeybind()
            false
        }
        refreshHudDeleteKeybind()
        addCallback<OneConfigKeybind>("hudSelectAllKeybind") { _ ->
            refreshHudSelectAllKeybind()
            false
        }
        refreshHudSelectAllKeybind()
        addCallback<OneConfigKeybind>("hudLockKeybind") { _ ->
            refreshHudLockKeybind()
            false
        }
        refreshHudLockKeybind()
        addCallback<OneConfigKeybind>("hudUndoKeybind") { _ ->
            refreshHudUndoKeybind()
            false
        }
        refreshHudUndoKeybind()
        addCallback<OneConfigKeybind>("hudRedoKeybind") { _ ->
            refreshHudRedoKeybind()
            false
        }
        refreshHudRedoKeybind()
        addCallback<OneConfigKeybind>("hudRedoAltKeybind") { _ ->
            refreshHudRedoAltKeybind()
            false
        }
        refreshHudRedoAltKeybind()
        addCallback<OneConfigKeybind>("hudShortcutsKeybind") { _ ->
            refreshHudShortcutsKeybind()
            false
        }
        refreshHudShortcutsKeybind()
        addCallback<OneConfigKeybind>("hudShortcutsAltKeybind") { _ ->
            refreshHudShortcutsAltKeybind()
            false
        }
        refreshHudShortcutsAltKeybind()
        addCallback<OneConfigKeybind>("hudToggleAllKeybind") { _ ->
            refreshHudToggleAllKeybind()
            false
        }
        refreshHudToggleAllKeybind()
        addCallback<KeyPressMode>("hudToggleAllKeyMode") { _ ->
            HudManager.resetAllHudsKey()
            false
        }
        addDependency("hudToggleAllHoldThreshold",
                "Mode"
            ) { if (hudToggleAllKeyMode == KeyPressMode.QuickPress) Property.Display.SHOWN else Property.Display.DISABLED }
    }

    private fun loadNetworkPreference() {
        allowNetworkRequests = !Files.exists(networkDisabledMarker())
        getProperty("allowNetworkRequests").setAs(allowNetworkRequests)
        if (startupNetworkAllowed == null) startupNetworkAllowed = allowNetworkRequests
        addCallback<Boolean>("allowNetworkRequests") { allowed ->
            !ConfigManager.isRebindingProfiles() && !setNetworkDisabledMarker(!allowed)
        }
    }

    private fun migrateToPercent(hadPreferences: Boolean) {
        if (percentMigrated) return
        val saved: Float?
        val legacy: Float?
        try {
            saved = if (hadPreferences) storedNumber(id, "hudDragUiOpacity") else null
            legacy = storedNumber("themes.json", "hudDragUiOpacity")
        } catch (_: Exception) {
            return
        }
        if (saved == null || saved <= 1f) {
            if (legacy != null) hudDragUiOpacity = toPercent(legacy)
            else if (saved != null) hudDragUiOpacity = toPercent(saved)
        }
        uiSoundVolume = toPercent(uiSoundVolume)
        uiAmbienceVolume = toPercent(uiAmbienceVolume)
        percentMigrated = true
        save()
    }

    private fun migrateOpeningBehavior() {
        if (openingBehavior < 0) return
        rememberLastPage = when (openingBehavior) {
            // previous page
            2 -> REMEMBER_ALWAYS
            // smart reset, 37.5 is halfway between 15 seconds and 1 minute
            3 -> if (timeBeforeReset > 37.5f) 2 else 1
            // mods or preferences
            else -> REMEMBER_NEVER
        }
        openingBehavior = -1
        save()
    }

    private fun persist(option: String, value: Boolean) {
        if (tree == null) return
        try {
            getProperty(option).setAs(value)
        } catch (_: Exception) {
            // the static field already holds the value, and the config saves it later
        }
        save()
    }

    companion object {
        private val KEYS = Platform.compatibility().keys()
        private val HUD_ACTION_MODS = KeybindUtils.actionModifier
        private val HUD_REDO_MODS = (HUD_ACTION_MODS.toInt() or KeyModifiers.SHIFT.toInt()).toByte()

        // the open action comes from the minecraft module via setOpenAction since it cannot be serialized
        @Keybind(title = "oneconfig.preferences.keybind.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.keybind.description") @JvmField var oneConfigKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyRightShift), null, KeyModifiers.NONE, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.minimal_keybind.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.minimal_keybind.description") @JvmField var minimalMenuKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyBackslash), null, KeyModifiers.NONE, 0L) { _ -> true }

        @Switch(title = "oneconfig.preferences.keybind_closes_gui.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.keybind_closes_gui.description") @JvmField var keybindClosesGui: Boolean = false

        @Switch(title = "oneconfig.preferences.hud_first.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.hud_first.description") @JvmField var hudFirst: Boolean = false

        @Switch(title = "oneconfig.preferences.pause_menu_button.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.pause_menu_button.description") @JvmField var pauseMenuButton: Boolean = true

        @Keybind(title = "oneconfig.preferences.hud_settings_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_settings_keybind.description") @JvmField var hudSettingsKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyE), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_visibility_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_visibility_keybind.description") @JvmField var hudVisibilityKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyH), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_lock_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_lock_keybind.description") @JvmField var hudLockKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyL), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_copy_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_copy_keybind.description") @JvmField var hudCopyKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyC), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_cut_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_cut_keybind.description") @JvmField var hudCutKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyX), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_paste_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_paste_keybind.description") @JvmField var hudPasteKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyV), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_duplicate_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_duplicate_keybind.description") @JvmField var hudDuplicateKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyD), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_reset_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_reset_keybind.description") @JvmField var hudResetKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyR), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_delete_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_delete_keybind.description") @JvmField var hudDeleteKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyDelete), null, KeyModifiers.NONE, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_select_all_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_select_all_keybind.description") @JvmField var hudSelectAllKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyA), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_undo_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_undo_keybind.description") @JvmField var hudUndoKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyZ), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_redo_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_redo_keybind.description") @JvmField var hudRedoKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyZ), null, HUD_REDO_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_redo_alt_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_redo_alt_keybind.description") @JvmField var hudRedoAltKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyY), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_shortcuts_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_shortcuts_keybind.description") @JvmField var hudShortcutsKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyF1), null, KeyModifiers.NONE, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.hud_shortcuts_alt_keybind.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_shortcuts_alt_keybind.description") @JvmField var hudShortcutsAltKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keySlash), null, HUD_ACTION_MODS, 0L) { _ -> true }

        @Switch(title = "oneconfig.preferences.hud_show_keybind_hints.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_show_keybind_hints.description") @JvmField var showKeybindHints: Boolean = true

        @Switch(title = "oneconfig.preferences.hud_marquee_anim.title", subcategory = "oneconfig.preferences.category.hud_editor", description = "oneconfig.preferences.hud_marquee_anim.description") @JvmField var marqueeSelectionAnim: Boolean = true

        @Slider(title = "oneconfig.preferences.hud_marquee_anim_duration.title", subcategory = "oneconfig.preferences.category.hud_editor", min = 50f, max = 500f, step = 10f, description = "oneconfig.preferences.hud_marquee_anim_duration.description") @JvmField var marqueeSelectionAnimDuration: Float = 150f

        @Keybind(title = "oneconfig.preferences.hud_toggle_all_keybind.title", subcategory = "oneconfig.preferences.category.huds", description = "oneconfig.preferences.hud_toggle_all_keybind.description") @JvmField var hudToggleAllKeybind: OneConfigKeybind = OneConfigKeybind(null, null, KeyModifiers.NONE, 0L) { _ -> true }

        @Dropdown(title = "oneconfig.preferences.hud_toggle_all_mode.title", subcategory = "oneconfig.preferences.category.huds", options = ["oneconfig.preferences.key_mode.held", "oneconfig.preferences.key_mode.toggle", "oneconfig.preferences.key_mode.quick_press"], description = "oneconfig.preferences.hud_toggle_all_mode.description") @JvmField var hudToggleAllKeyMode: KeyPressMode = KeyPressMode.Held

        @Slider(title = "oneconfig.preferences.hud_toggle_all_hold_threshold.title", subcategory = "oneconfig.preferences.category.huds", min = 50f, max = 1000f, step = 50f, description = "oneconfig.preferences.hud_toggle_all_hold_threshold.description") @JvmField var hudToggleAllHoldThreshold: Float = 300f

        @Slider(title = "oneconfig.preferences.hud_drag_ui_opacity.title", subcategory = "oneconfig.preferences.category.hud_editor", min = 0f, max = 100f, step = 5f, description = "oneconfig.preferences.hud_drag_ui_opacity.description") @JvmField var hudDragUiOpacity: Float = 60f

        @Switch(title = "oneconfig.preferences.pause_game.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.pause_game.description") @JvmField var pauseGame: Boolean = false

        @Switch(title = "oneconfig.preferences.hide_hud_in_menu.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.hide_hud_in_menu.description") @JvmField var hideHudInMenu: Boolean = false

        @Dropdown(title = "oneconfig.preferences.remember_last_page.title", subcategory = "oneconfig.preferences.category.gui", options = ["oneconfig.preferences.remember_last_page.never", "oneconfig.preferences.remember_last_page.15_seconds", "oneconfig.preferences.remember_last_page.1_minute", "oneconfig.preferences.remember_last_page.5_minutes", "oneconfig.preferences.remember_last_page.always"], description = "oneconfig.preferences.remember_last_page.description") @JvmField var rememberLastPage: Int = 1

        @Include private var openingBehavior = -1

        @Suppress("VarCouldBeVal") // loaded through reflection
        @Include private var timeBeforeReset = 15f

        @Include @JvmField var hudEditorTourSeen: Boolean = false

        @Include @JvmField var hotwireTourSeen: Boolean = false

        @Include @JvmField var percentMigrated: Boolean = false

        @Switch(title = "oneconfig.preferences.restore_hud_editor.title", subcategory = "oneconfig.preferences.category.gui", description = "oneconfig.preferences.restore_hud_editor.description") @JvmField var restoreHudEditor: Boolean = false

        @Switch(title = "oneconfig.preferences.instant_search.title", subcategory = "oneconfig.preferences.category.search", description = "oneconfig.preferences.instant_search.description") @JvmField var instantSearch: Boolean = true

        @Switch(title = "oneconfig.preferences.animate_search_results.title", subcategory = "oneconfig.preferences.category.search", description = "oneconfig.preferences.animate_search_results.description") @JvmField var animateSearchResults: Boolean = false

        @Keybind(title = "oneconfig.preferences.search_keybind.title", subcategory = "oneconfig.preferences.category.search", description = "oneconfig.preferences.search_keybind.description") @JvmField var searchKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyF), null, KeybindUtils.actionModifier, 0L) { _ -> true }

        @Keybind(title = "oneconfig.preferences.palette_keybind.title", subcategory = "oneconfig.preferences.category.search", description = "oneconfig.preferences.palette_keybind.description") @JvmField var paletteKeybind: OneConfigKeybind = OneConfigKeybind(intArrayOf(KEYS.keyK), null, KeybindUtils.actionModifier, 0L) { _ -> true }

        @Number(title = "oneconfig.preferences.search_distance.title", subcategory = "oneconfig.preferences.category.search", min = 0f, max = 10f, description = "oneconfig.preferences.search_distance.description") @JvmField var searchDistance: Int = 2

        @Switch(title = "oneconfig.preferences.ui_sounds.title", subcategory = "oneconfig.preferences.category.sounds", description = "oneconfig.preferences.ui_sounds.description") @JvmField var enableUISounds: Boolean = true

        @Switch(title = "oneconfig.preferences.menu_sounds.title", subcategory = "oneconfig.preferences.category.sounds", description = "oneconfig.preferences.menu_sounds.description") @JvmField var enableUIMenuSounds: Boolean = true

        @Switch(title = "oneconfig.preferences.click_sounds.title", subcategory = "oneconfig.preferences.category.sounds", description = "oneconfig.preferences.click_sounds.description") @JvmField var enableUIClickSounds: Boolean = true

        @Switch(title = "oneconfig.preferences.slider_sounds.title", subcategory = "oneconfig.preferences.category.sounds", description = "oneconfig.preferences.slider_sounds.description") @JvmField var enableUISliderSounds: Boolean = true

        @Switch(title = "oneconfig.preferences.hud_editor_sounds.title", subcategory = "oneconfig.preferences.category.sounds", description = "oneconfig.preferences.hud_editor_sounds.description") @JvmField var enableHudEditorSounds: Boolean = true

        @Switch(title = "oneconfig.preferences.ui_ambience.title", subcategory = "oneconfig.preferences.category.sounds", description = "oneconfig.preferences.ui_ambience.description") @JvmField var enableUIAmbience: Boolean = true

        @Switch(title = "oneconfig.preferences.duck_music.title", subcategory = "oneconfig.preferences.category.sounds", description = "oneconfig.preferences.duck_music.description") @JvmField var enableUIMusicDucking: Boolean = true

        @Slider(title = "oneconfig.preferences.ui_sound_volume.title", subcategory = "oneconfig.preferences.category.sounds", min = 0f, max = 100f, step = 5f, description = "oneconfig.preferences.ui_sound_volume.description") @JvmField var uiSoundVolume: Float = 100f

        @Slider(title = "oneconfig.preferences.ui_ambience_volume.title", subcategory = "oneconfig.preferences.category.sounds", min = 0f, max = 100f, step = 5f, description = "oneconfig.preferences.ui_ambience_volume.description") @JvmField var uiAmbienceVolume: Float = 100f

        @Switch(title = "oneconfig.preferences.show_first_launch_message.title", subcategory = "oneconfig.preferences.category.general", description = "oneconfig.preferences.show_first_launch_message.description") @JvmField var showFirstLaunchMessage: Boolean = true

        @Switch(title = "oneconfig.preferences.profile_switch_toast.title", subcategory = "oneconfig.preferences.category.general", description = "oneconfig.preferences.profile_switch_toast.description") @JvmField var profileSwitchToast: Boolean = true

        @Switch(title = "oneconfig.preferences.allow_network_requests.title", subcategory = "oneconfig.preferences.category.general", description = "oneconfig.preferences.allow_network_requests.description") @JvmField var allowNetworkRequests: Boolean = true

        /**
         * The live instance used to persist programmatic changes such as [markFirstLaunchShown]
         */
        @JvmField var INSTANCE: OneConfigConfig? = null

        /**
         * The action run when [oneConfigKeybind] is pressed
         *
         * Held here rather than on the keybind because deserialization rebuilds the keybind with a null action
         */
        private var openAction: ((Boolean) -> Boolean)? = null

        @JvmField var pauseMenuButtonAvailable: Boolean = false

        @JvmField var firstLaunchMessageAvailable: Boolean = false

        @Volatile private var startupNetworkAllowed: Boolean? = null

        /**
         * The keybind currently registered with the [KeybindManager] rebuilt whenever the keys or action change
         */
        private var registeredKeybind: OneConfigKeybind? = null

        /**
         * The action run when [minimalMenuKeybind] is pressed and the keybind registered for it
         */
        private var minimalOpenAction: ((Boolean) -> Boolean)? = null
        private val registeredMinimalKeybind = AtomicReference<OneConfigKeybind>()

        /**
         * The keybind registered with the [KeybindManager] for duplicating the selected HUD in the design studio
         */
        private var registeredHudDuplicateKeybind: OneConfigKeybind? = null

        /**
         * The keybind registered with the [KeybindManager] for focusing the search field
         */
        private var registeredSearchKeybind: OneConfigKeybind? = null

        private var registeredPaletteKeybind: OneConfigKeybind? = null

        /**
         * The keybinds registered with the [KeybindManager] for the remaining HUD editor actions
         */
        private val registeredHudSettingsKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudVisibilityKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudResetKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudCopyKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudCutKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudPasteKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudDeleteKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudSelectAllKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudLockKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudUndoKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudRedoKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudRedoAltKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudShortcutsKeybind = AtomicReference<OneConfigKeybind>()
        private val registeredHudShortcutsAltKeybind = AtomicReference<OneConfigKeybind>()

        /**
         * The keybind registered with the [KeybindManager] for temporarily hiding every HUD
         */
        private var registeredHudToggleAllKeybind: OneConfigKeybind? = null

        /**
         * Rebuilds the keybind which temporarily hides every HUD
         *
         * Built as a [BindNotInScreen] so it never fires while a screen is open
         */
        private fun refreshHudToggleAllKeybind() {
            registeredHudToggleAllKeybind?.let(KeybindManager::unregister)
            registeredHudToggleAllKeybind = null
            HudManager.resetAllHudsKey()
            val src = hudToggleAllKeybind
            if (!src.isBound) return
            registeredHudToggleAllKeybind = KeybindManager.register(
                BindNotInScreen(src.keyCodes, src.mouseBtns, src.mods, 0L) { pressed ->
                    HudManager.allHudsKeyInput(pressed, hudToggleAllKeyMode, hudToggleAllHoldThreshold.toLong())
                    true
                },
            )
        }

        private val SOUND_OPTIONS: Array<String> = arrayOf("enableUIMenuSounds", "enableUIClickSounds", "enableUISliderSounds", "enableHudEditorSounds", "uiSoundVolume")

        private val KEYBINDS_PAGE_ONLY: Array<String> = arrayOf(
                "searchKeybind", "paletteKeybind", "hudSettingsKeybind", "hudVisibilityKeybind", "hudLockKeybind", "hudCopyKeybind", "hudCutKeybind",
                "hudPasteKeybind", "hudDuplicateKeybind", "hudResetKeybind", "hudDeleteKeybind", "hudSelectAllKeybind",
                "hudUndoKeybind", "hudRedoKeybind", "hudRedoAltKeybind", "hudShortcutsKeybind", "hudShortcutsAltKeybind"
        )

        private fun toPercent(value: Float): Float = if (value <= 1f) value * 100f else value

        @Throws(Exception::class)
        private fun storedNumber(file: String, key: String): Float? {
            val path = ConfigManager.active().folder.resolve(file)
            if (!Files.exists(path)) return null
            val stored = ConfigManager.active().getNoRegister(path)
            val value = stored?.get(key)
            if (value !is Property<*>) return null
            val raw = value.getAs<Any>()
            return if (raw is kotlin.Number) raw.toFloat() else null
        }

        private const val REMEMBER_NEVER = 0
        private const val REMEMBER_ALWAYS = 4
        private val REMEMBER_LAST_PAGE_SECONDS: LongArray = longArrayOf(15L, 60L, 300L)

        @JvmStatic
        fun remembersPageClosedAt(closedAt: Long): Boolean {
            val option = rememberLastPage
            if (option <= REMEMBER_NEVER) return false
            if (option >= REMEMBER_ALWAYS) return true
            return closedAt > 0L && System.currentTimeMillis() - closedAt <= REMEMBER_LAST_PAGE_SECONDS[option - 1] * 1000L
        }

        /**
         * When the OneConfig keybind last closed the GUI so the same press cannot immediately reopen it
         */
        @Volatile private var keybindClosedAt = 0L

        /**
         * How long a keybind-driven close blocks the open action for
         */
        private const val KEYBIND_CLOSE_GRACE_MS = 300L

        /**
         * Records that the OneConfig keybind just closed the GUI
         *
         * The keybind manager evaluates presses at the end of a frame after the screen has been drawn so without this
         * mark the same press would reopen the GUI when the closing animation is disabled
         *
         * @see consumeKeybindClose
         */
        @JvmStatic
        fun notifyKeybindClosedGui() {
            keybindClosedAt = System.currentTimeMillis()
        }

        /**
         * True if the press being handled is the one that just closed the GUI
         *
         * Consumes the mark so only the first press after a close is dropped
         */
        @JvmStatic
        fun consumeKeybindClose(): Boolean {
            val at = keybindClosedAt
            if (at == 0L) return false
            keybindClosedAt = 0L
            return System.currentTimeMillis() - at <= KEYBIND_CLOSE_GRACE_MS
        }

        /**
         * Supplies the action run when the OneConfig keybind is pressed
         *
         * Called by the minecraft module because the action references platform classes this module cannot depend on
         *
         * @see openAction
         */
        @JvmStatic
        fun setOpenAction(action: (Boolean) -> Boolean) {
            openAction = action
            refreshKeybind(oneConfigKeybind)
        }

        private fun networkDisabledMarker(): Path = ConfigManager.internal().folder.resolve("network-disabled")

        private fun setNetworkDisabledMarker(disabled: Boolean): Boolean {
            try {
                if (disabled) {
                    if (!Files.exists(networkDisabledMarker())) Files.createFile(networkDisabledMarker())
                } else {
                    Files.deleteIfExists(networkDisabledMarker())
                }
                return true
            } catch (e: IOException) {
                LogManager.getLogger("OneConfig").error("Failed to save the network request preference", e)
                return false
            }
        }

        /**
         * Whether the preferences loaded at startup allow network requests, fixed until restart so profile switches do not change it
         */
        @JvmStatic
        fun networkAllowed(): Boolean = startupNetworkAllowed == true

        /**
         * Supplies the action run when [minimalMenuKeybind] is pressed, see [setOpenAction]
         */
        @JvmStatic
        fun setMinimalOpenAction(action: (Boolean) -> Boolean) {
            minimalOpenAction = action
            refreshMinimalKeybind()
        }

        private fun refreshMinimalKeybind() {
            refreshHudEditorKeybind(minimalMenuKeybind, registeredMinimalKeybind, minimalOpenAction ?: return)
        }

        /**
         * Rebuilds the registered keybind from `src`'s GLFW keys plus [openAction] and re-registers it
         * with the [KeybindManager]
         */
        private fun refreshKeybind(src: OneConfigKeybind?) {
            registeredKeybind?.let(KeybindManager::unregister)
            registeredKeybind = openAction?.let { registerBound(src, it) }
        }

        private fun registerBound(src: OneConfigKeybind?, action: (Boolean) -> Boolean, whileTyping: Boolean = false): OneConfigKeybind? {
            if (src == null || !src.isBound) return null
            val keybind = OneConfigKeybind(src.keyCodes, src.mouseBtns, src.mods, src.durationNanos, action)
            if (whileTyping) keybind.firesWhileTyping = true
            return KeybindManager.register(keybind)
        }

        private fun refreshPaletteKeybind() {
            registeredPaletteKeybind?.let(KeybindManager::unregister)
            registeredPaletteKeybind = registerBound(paletteKeybind, ShellState::handlePaletteKeybind, whileTyping = true)
        }

        /**
         * Rebuilds the registered search keybind from `searchKeybind`'s GLFW keys and re-registers it
         * with the [KeybindManager]
         *
         * The action is resolved here rather than stored on the keybind so it survives deserialization, and it fires
         * while typing so it still works with a text field focused
         */
        private fun refreshSearchKeybind() {
            registeredSearchKeybind?.let(KeybindManager::unregister)
            registeredSearchKeybind = registerBound(searchKeybind, ShellState::handleSearchKeybind, whileTyping = true)
        }

        /**
         * Rebuilds the registered duplicate-HUD keybind from `hudDuplicateKeybind`'s GLFW keys and re-registers it
         * with the [KeybindManager]
         *
         * The action is resolved here rather than stored on the keybind so it survives deserialization
         */
        private fun refreshHudDuplicateKeybind() {
            registeredHudDuplicateKeybind?.let(KeybindManager::unregister)
            registeredHudDuplicateKeybind = registerBound(hudDuplicateKeybind, HudDesignSession::handleDuplicate)
        }

        /**
         * Rebuilds one of the additional HUD editor keybinds from its config field's GLFW keys and re-registers it
         * with the [KeybindManager]
         *
         * The action is resolved here rather than stored on the keybind so it survives deserialization
         */
        private fun refreshHudEditorKeybind(
            src: OneConfigKeybind?,
            slot: AtomicReference<OneConfigKeybind>,
            action: (Boolean) -> Boolean,
            strictShift: Boolean = false,
        ) {
            val old = slot.getAndSet(null)
            if (old != null) {
                KeybindManager.unregister(old)
            }
            if (src == null || !src.isBound) {
                return
            }
            val keybind = object : OneConfigKeybind(
                    src.keyCodes,
                    src.mouseBtns,
                    src.mods,
                    src.durationNanos,
                    action) {
                override fun test(downKeys: Set<Int>, downMouse: Set<Int>, currentMods: Byte): Boolean {
                    // a keybind matches with extra modifiers held, so Ctrl+Shift+Z would undo as well as redo
                    val extraShift = (currentMods.toInt() and KeyModifiers.SHIFT.toInt()) != 0 && (mods.toInt() and KeyModifiers.SHIFT.toInt()) == 0
                    return !(strictShift && extraShift) && super.test(downKeys, downMouse, currentMods)
                }
            }
            KeybindManager.register(keybind)
            slot.set(keybind)
        }

        private fun refreshHudSettingsKeybind() {
            refreshHudEditorKeybind(
                    hudSettingsKeybind,
                    registeredHudSettingsKeybind,
                    HudDesignSession::handleOpenSettings)
        }

        private fun refreshHudVisibilityKeybind() {
            refreshHudEditorKeybind(
                    hudVisibilityKeybind,
                    registeredHudVisibilityKeybind,
                    HudDesignSession::handleToggleVisibility)
        }

        private fun refreshHudResetKeybind() {
            refreshHudEditorKeybind(
                    hudResetKeybind,
                    registeredHudResetKeybind,
                    HudDesignSession::handleReset)
        }

        private fun refreshHudCopyKeybind() {
            refreshHudEditorKeybind(
                    hudCopyKeybind,
                    registeredHudCopyKeybind,
                    HudDesignSession::handleCopy)
        }

        private fun refreshHudCutKeybind() {
            refreshHudEditorKeybind(
                    hudCutKeybind,
                    registeredHudCutKeybind,
                    HudDesignSession::handleCut)
        }

        private fun refreshHudPasteKeybind() {
            refreshHudEditorKeybind(
                    hudPasteKeybind,
                    registeredHudPasteKeybind,
                    HudDesignSession::handlePaste)
        }

        private fun refreshHudDeleteKeybind() {
            refreshHudEditorKeybind(
                    hudDeleteKeybind,
                    registeredHudDeleteKeybind,
                    HudDesignSession::handleDelete)
        }

        private fun refreshHudSelectAllKeybind() {
            refreshHudEditorKeybind(
                    hudSelectAllKeybind,
                    registeredHudSelectAllKeybind,
                    HudDesignSession::handleSelectAll)
        }

        private fun refreshHudLockKeybind() {
            refreshHudEditorKeybind(
                    hudLockKeybind,
                    registeredHudLockKeybind,
                    HudDesignSession::handleLock)
        }

        private fun refreshHudUndoKeybind() {
            refreshHudEditorKeybind(
                    hudUndoKeybind,
                    registeredHudUndoKeybind,
                    HudDesignSession::handleUndo,
                    true)
        }

        private fun refreshHudRedoKeybind() {
            refreshHudEditorKeybind(
                    hudRedoKeybind,
                    registeredHudRedoKeybind,
                    HudDesignSession::handleRedo)
        }

        private fun refreshHudRedoAltKeybind() {
            refreshHudEditorKeybind(
                    hudRedoAltKeybind,
                    registeredHudRedoAltKeybind,
                    HudDesignSession::handleRedo)
        }

        private fun refreshHudShortcutsKeybind() {
            refreshHudEditorKeybind(
                    hudShortcutsKeybind,
                    registeredHudShortcutsKeybind,
                    HudDesignSession::handleShortcuts)
        }

        private fun refreshHudShortcutsAltKeybind() {
            refreshHudEditorKeybind(
                    hudShortcutsAltKeybind,
                    registeredHudShortcutsAltKeybind,
                    HudDesignSession::handleShortcuts)
        }

        /**
         * Called once after the first-launch message has been shown
         *
         * Turns [showFirstLaunchMessage] off and persists it until the user re-enables it from the menu
         */
        @JvmStatic
        fun markFirstLaunchShown() {
            if (!showFirstLaunchMessage) {
                return
            }
            showFirstLaunchMessage = false
            INSTANCE?.persist("showFirstLaunchMessage", false)
        }

        @JvmStatic
        fun markHudEditorTourSeen() {
            if (hudEditorTourSeen) {
                return
            }
            hudEditorTourSeen = true
            INSTANCE?.persist("hudEditorTourSeen", true)
        }

        fun markHotwireTourSeen() {
            if (hotwireTourSeen) {
                return
            }
            hotwireTourSeen = true
            INSTANCE?.persist("hotwireTourSeen", true)
        }
    }
}
