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

@Composable
fun Preferences() {
    val revision = ConfigRegistry.revision
    val tree = ConfigRegistry.findTree(PREFERENCES_ID)

    if (tree == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(translated("oneconfig.preferences.empty", "No preferences available"), icon = "settings")
        }
        return
    }

    key(revision, tree) {
        val page = remember { preferencesPage(tree) }
        ConfigScreen(page, pageKey = PREFERENCES_ID)
    }
}

private const val PREFERENCES_PAGE = "oneconfig:preferences"
private const val KEYBINDS_PAGE = "oneconfig:keybinds"

private val SECTION_OPTIONS = listOf(
    "opening" to "Opening the Menu" to listOf("oneConfigKeybind", "minimalMenuKeybind", "keybindClosesGui", "hudFirst", "pauseMenuButton", "rememberLastPage", "restoreHudEditor"),
    "open" to "While the Menu Is Open" to listOf("pauseGame", "hideHudInMenu", "instantSearch"),
    "sounds" to "Sounds" to listOf("enableUISounds", "uiSoundVolume", "enableUIAmbience", "uiAmbienceVolume"),
    "huds" to "HUDs" to listOf("hudToggleAllKeybind", "hudToggleAllKeyMode"),
    "general" to "General" to listOf("profileSwitchToast", "showFirstLaunchMessage", "allowNetworkRequests"),
)

/** [tree] in the order the Settings page shows it, with any option not placed above at the end */
private fun preferencesPage(tree: Tree): Tree {
    val placed = SECTION_OPTIONS.flatMap { it.second }.toSet()
    val sections = LinkedHashMap<String, List<Node>>()
    SECTION_OPTIONS.forEach { (title, options) ->
        sections[translated("oneconfig.preferences.section.${title.first}", title.second)] = options.mapNotNull(tree::get)
    }
    sections[translated("oneconfig.preferences.section.other", "Other")] = tree.map.filterKeys { it !in placed }.values.toList()
    return Tree.tree(PREFERENCES_ID).apply { addMetadata(SECTIONS, sections) }
}

/** Lets search open the preferences on their page of Settings */
internal fun markPreferences(tree: Tree) = tree.onAllProps { _, option ->
    option.addMetadata(SETTINGS_PAGE, if (option.getMetadata<Any?>("keybindsPageOnly") == true) KEYBINDS_PAGE else PREFERENCES_PAGE)
}
