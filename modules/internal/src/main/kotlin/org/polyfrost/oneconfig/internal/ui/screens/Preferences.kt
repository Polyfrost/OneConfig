package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.search.SECTIONS
import org.polyfrost.oneconfig.internal.ui.search.SETTINGS_PAGE

const val PREFERENCES_ID = "oneconfig.json"

private const val PREFERENCES_PAGE = "oneconfig:preferences"
private const val HUDS_PAGE = "oneconfig:huds"
private const val KEYBINDS_PAGE = "oneconfig:keybinds"

private class Section(val key: String, val title: String, vararg val options: String)

private val MENU_SECTIONS = listOf(
    Section("opening", "Opening the Menu", "oneConfigKeybind", "minimalMenuKeybind", "keybindClosesGui", "pauseMenuButton", "rememberLastPage"),
    Section("open", "While the Menu Is Open", "pauseGame", "instantSearch", "searchDistance"),
    Section("sounds", "Sounds", "enableUISounds", "uiSoundVolume", "enableUIAmbience", "uiAmbienceVolume"),
    Section("general", "General", "profileSwitchToast", "showFirstLaunchMessage", "allowNetworkRequests"),
)

private val HUD_SECTIONS = listOf(
    Section("hiding", "Hiding HUDs", "hudToggleAllKeybind", "hudToggleAllKeyMode", "hudToggleAllHoldThreshold", "hideHudInMenu"),
    Section("hud_editor", "HUD Editor", "hudFirst", "restoreHudEditor"),
)

private val HUD_OPTIONS = HUD_SECTIONS.flatMap { it.options.asList() }.toSet()

@Composable
fun Preferences() = PreferencesPage(PREFERENCES_ID, ::menuPage)

@Composable
internal fun HudPreferences() = PreferencesPage(HUDS_PAGE, ::hudPage)

@Composable
private fun PreferencesPage(key: String, page: (Tree) -> Tree) {
    val revision = ConfigRegistry.revision
    val tree = ConfigRegistry.findTree(PREFERENCES_ID)

    if (tree == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(translated("oneconfig.preferences.empty", "No preferences available"), icon = "settings")
        }
        return
    }

    key(revision, tree) {
        val shown = remember { page(tree) }
        ConfigScreen(shown, pageKey = key)
    }
}

private fun sectionsOf(tree: Tree, sections: List<Section>): LinkedHashMap<String, List<Node>> =
    sections.associateTo(LinkedHashMap()) { section ->
        translated("oneconfig.preferences.section.${section.key}", section.title) to section.options.mapNotNull(tree::get)
    }

/** The options of [tree] about the menu, with any option neither page has a place for at the end */
internal fun menuPage(tree: Tree): Tree {
    val placed = MENU_SECTIONS.flatMap { it.options.asList() }.toSet() + HUD_OPTIONS
    val sections = sectionsOf(tree, MENU_SECTIONS)
    sections[translated("oneconfig.preferences.section.other", "Other")] = tree.map.filterKeys { it !in placed }.values.toList()
    return Tree.tree(PREFERENCES_ID).apply { addMetadata(SECTIONS, sections) }
}

/** The options of [tree] about every HUD at once */
internal fun hudPage(tree: Tree): Tree = Tree.tree(HUDS_PAGE).apply { addMetadata(SECTIONS, sectionsOf(tree, HUD_SECTIONS)) }

/** Lets search open the preferences on their page */
internal fun markPreferences(tree: Tree) = tree.onAllProps { id, option ->
    val page = when {
        option.getMetadata<Any?>("keybindsPageOnly") == true -> KEYBINDS_PAGE
        id in HUD_OPTIONS -> HUDS_PAGE
        else -> PREFERENCES_PAGE
    }
    option.addMetadata(SETTINGS_PAGE, page)
}
