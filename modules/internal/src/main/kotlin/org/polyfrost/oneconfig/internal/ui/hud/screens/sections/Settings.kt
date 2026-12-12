package org.polyfrost.oneconfig.internal.ui.hud.screens.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.components.NumberField
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.LegacyHudMarker
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.TreeConfigData
import org.polyfrost.oneconfig.internal.ui.api.settings.KeybindOptionData
import org.polyfrost.oneconfig.internal.ui.components.settings.Dropdown
import org.polyfrost.oneconfig.internal.ui.components.settings.KeybindOption
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.hud.HudSettingTarget
import org.polyfrost.oneconfig.internal.ui.hud.HudSettingsContent
import org.polyfrost.oneconfig.internal.ui.hud.hudOptionsCanReset
import org.polyfrost.oneconfig.internal.ui.hud.hudProperty
import org.polyfrost.oneconfig.internal.ui.hud.resetHudOptions
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.screens.ConfigListRow
import org.polyfrost.oneconfig.internal.ui.screens.HudConfigScreen
import org.polyfrost.oneconfig.internal.ui.screens.LocalConfigId
import org.polyfrost.oneconfig.internal.ui.screens.LocalOpenConfigPage
import org.polyfrost.oneconfig.internal.ui.screens.LocalSubmenuPath
import org.polyfrost.oneconfig.internal.ui.screens.hasWideControl
import org.polyfrost.oneconfig.internal.ui.search.ConfigListEntry
import org.polyfrost.oneconfig.internal.ui.search.SettingNode
import org.polyfrost.oneconfig.internal.ui.search.childPath
import java.util.Collections
import java.util.IdentityHashMap

private val VISIBILITY_OPTIONS = listOf("showInF3", "showInTab", "showInScreens", "showInChat")

/** The HUD's own options from its mod, followed by when it shows */
@Composable
fun Settings(hud: Hud?, query: String) {
    if (hud == null) return

    HudSettingsContent(hud) {
        var showInF3 by remember { mutableStateOf(hud.showInF3) }
        var showInTab by remember { mutableStateOf(hud.showInTab) }
        var showInScreens by remember { mutableStateOf(hud.showInScreens) }
        var showInChat by remember { mutableStateOf(hud.showInChat) }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rememberHudSettingsTree(hud)?.let { tree ->
                val owners = remember(tree) { linkedListOwners(hud.linkedOptions) }
                HudConfigScreen(tree, query) { entry -> LinkedOptionRow(entry, owners) }
            }

            if (hud.hasVisibilityKeyMode()) VisibilityKeyCard(hud, query)

            if (hud !is LegacyHudMarker) {
                val canReset = remember(showInF3, showInTab, showInScreens, showInChat) {
                    hudOptionsCanReset(hud, VISIBILITY_OPTIONS)
                }
                CardSection(
                    hudPanelText("visibility", "Visibility"), query, hudPanelText("show_in_f3", "Show in F3 Screen"), hudPanelText("show_in_tab", "Show in Tab List"), hudPanelText("show_in_screens", "Show in GUIs"), hudPanelText("show_in_chat", "Show in Chat"),
                    onReset = { resetHudOptions(hud, VISIBILITY_OPTIONS) },
                    canReset = canReset,
                    collapsedByDefault = !canReset,
                ) {
                    HudSettingTarget(hud, "showInF3") {
                        SwitchRow(
                            hudPanelText("show_in_f3", "Show in F3 Screen"),
                            showInF3,
                            { Snapshot.withMutableSnapshot { showInF3 = it; hud.showInF3 = it } },
                        )
                    }
                    HudSettingTarget(hud, "showInTab") {
                        SwitchRow(
                            hudPanelText("show_in_tab", "Show in Tab List"),
                            showInTab,
                            { Snapshot.withMutableSnapshot { showInTab = it; hud.showInTab = it } },
                        )
                    }
                    HudSettingTarget(hud, "showInScreens") {
                        SwitchRow(
                            hudPanelText("show_in_screens", "Show in GUIs"),
                            showInScreens,
                            { Snapshot.withMutableSnapshot { showInScreens = it; hud.showInScreens = it } },
                        )
                    }
                    HudSettingTarget(hud, "showInChat") {
                        SwitchRow(
                            hudPanelText("show_in_chat", "Show in Chat"),
                            showInChat,
                            { Snapshot.withMutableSnapshot { showInChat = it; hud.showInChat = it } },
                        )
                    }
                }
            }
        }
    }
}

/** The HUD's own tree followed by its [Hud.linkedOptions], as the Settings tab shows them */
@Composable
internal fun rememberHudSettingsTree(hud: Hud?): Tree? {
    val tree = hud?.tree
    val linked = hud?.linkedOptions.orEmpty()
    return remember(tree, linked.map(System::identityHashCode)) { withLinkedOptions(tree, linked) }
}

/**
 * A tree for display only, so the linked options never become part of the HUD's own tree.
 * Linked options get their own keys because their IDs can match the HUD's, and [Tree.put] would overwrite those.
 */
private fun withLinkedOptions(tree: Tree?, linked: List<Property<*>>): Tree? {
    if (linked.isEmpty()) return tree
    val items = LinkedHashMap<String, Node>(tree?.map.orEmpty())
    linked.forEachIndexed { i, prop -> items["linked:$i:${prop.id}"] = prop }
    return Tree(tree?.id, null, null, items)
}

private class LinkedOwner(val configId: String, val path: String?)

/** Where each linked list option sits in its own config, so its entries' Edit buttons can open them there */
private fun linkedListOwners(linked: List<Property<*>>): Map<Property<*>, LinkedOwner> {
    val lists = linked.filterTo(Collections.newSetFromMap(IdentityHashMap())) { TreeList.of(it) != null }
    if (lists.isEmpty()) return emptyMap()
    val out = IdentityHashMap<Property<*>, LinkedOwner>()
    for (config in ConfigRegistry.configs.toList()) {
        val tree = (config as? TreeConfigData)?.tree ?: continue
        findOwners(tree, null, config.id, lists, out)
    }
    return out
}

private fun findOwners(tree: Tree, path: String?, configId: String, wanted: Set<Property<*>>, out: MutableMap<Property<*>, LinkedOwner>) {
    for (node in tree.map.values) when (node) {
        is Property<*> -> if (node in wanted) out.putIfAbsent(node, LinkedOwner(configId, path))
        is Tree -> findOwners(node, childPath(path, node.id), configId, wanted, out)
    }
}

@Composable
private fun LinkedOptionRow(entry: ConfigListEntry, owners: Map<Property<*>, LinkedOwner>) {
    val prop = ((entry as? ConfigListEntry.Item)?.node as? SettingNode.Leaf)?.prop
    val owner = prop?.let(owners::get)
    if (owner == null) {
        ConfigListRow(entry, ::hasWideControl)
        return
    }
    CompositionLocalProvider(
        LocalConfigId provides owner.configId,
        LocalSubmenuPath provides owner.path,
        LocalOpenConfigPage provides ::openOutsideEditor,
    ) {
        ConfigListRow(entry, ::hasWideControl)
    }
}

@Suppress("DEPRECATION")
private fun openOutsideEditor(route: ModConfigRoute) = OneConfigUI.open(route)

@Composable
private fun VisibilityKeyCard(hud: Hud, query: String) {
    val keyProp = hudProperty(hud, "visibilityKeybind")
    if (hudProperty(hud, "visibilityKeyMode") == null) return
    val mode = hud.visibilityKeyMode
    val bound = keyProp == null || hud.visibilityKeybind.isBound

    val title = hudPanelText("visibility_keybind", "Visibility Keybind")
    val keyModeLabel = hudPanelText("key_mode", "Key Mode")
    val holdThresholdLabel = hudPanelText("hold_threshold", "Hold Threshold")
    CardSection(title, query, title, keyModeLabel, holdThresholdLabel) {
        if (keyProp != null) {
            HudSettingTarget(hud, "visibilityKeybind") {
                key(hud.visibilityKeybind) {
                    ControlRow(hudPanelText("key", "Key")) { KeybindOption(KeybindOptionData(keyProp)) }
                }
            }
        }
        if (bound) {
            HudSettingTarget(hud, "visibilityKeyMode") {
                ControlRow(keyModeLabel) {
                    Dropdown(keyModeLabels(), mode.ordinal, onSelect = {
                        Snapshot.withMutableSnapshot { hud.visibilityKeyMode = KeyPressMode.entries[it] }
                    }, width = 176.dp)
                }
            }
            if (mode == KeyPressMode.QuickPress) {
                HudSettingTarget(hud, "visibilityKeyHoldThreshold") {
                    ControlRow(holdThresholdLabel) {
                        NumberField(
                            hud.visibilityKeyHoldThreshold.toFloat(),
                            { Snapshot.withMutableSnapshot { hud.visibilityKeyHoldThreshold = it.toInt() } },
                            range = 50f..1000f,
                            step = 50f,
                            unit = "ms",
                            width = 176.dp,
                        )
                    }
                }
            }
        }
    }
}

private fun keyModeLabels(): List<String> = KeyPressMode.entries.map {
    when (it) {
        KeyPressMode.Held -> translated("oneconfig.preferences.key_mode.held", "Held")
        KeyPressMode.Toggle -> translated("oneconfig.preferences.key_mode.toggle", "Toggle")
        KeyPressMode.QuickPress -> translated("oneconfig.preferences.key_mode.quick_press", "Quick Press")
    }
}
