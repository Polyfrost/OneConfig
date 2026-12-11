package org.polyfrost.oneconfig.internal.ui.hud

import androidx.compose.runtime.snapshots.Snapshot
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.internal.ConfigVisualizer
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.ui.components.localizedGroup
import org.polyfrost.oneconfig.internal.ui.components.localizedLabel
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindEntry
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindGroup
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindGroupProvider
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindProviderRegistry
import org.polyfrost.oneconfig.internal.ui.keybind.isKeybindProperty

private const val VISIBILITY_KEYBIND = "visibilityKeybind"

object HudKeybindProvider : KeybindGroupProvider {
    @Volatile
    private var syncedRevision = Long.MIN_VALUE

    init {
        HudManager.addRegistrationListener(KeybindProviderRegistry::invalidate)
        Snapshot.registerApplyObserver { _, _ -> sync() }
    }

    private fun sync() {
        val revision = HudManager.revision.toLong() shl 32 or HudManager.instancesRevision.intValue.toLong()
        if (revision == syncedRevision) return
        syncedRevision = revision
        KeybindProviderRegistry.invalidate()
    }

    override fun groups(): List<KeybindGroup> {
        val byOwner = LinkedHashMap<String, MutableList<KeybindEntry>>()
        for (hud in placedHuds()) {
            val tree = hud.tree ?: continue
            val entries = ArrayList<KeybindEntry>()
            val hudTitle = localizedLabel(hud.title)?.takeIf { it.isNotBlank() } ?: hud.id
            val treeId = tree.id ?: hud.id
            if (hud.hasVisibilityKeybind()) {
                (tree[VISIBILITY_KEYBIND] as? Property<*>)?.takeIf { it.get() is OneConfigKeybind }?.let {
                    entries += entry("$treeId.$VISIBILITY_KEYBIND", hudTitle, it, forceVisible = true)
                }
            }
            tree.map.forEach { (id, node) -> collect(node, "$treeId.$id", hudTitle, entries) }
            if (entries.isNotEmpty()) byOwner.getOrPut(hud.configId ?: BUILTIN_HUD_CONFIG_ID) { ArrayList() } += entries
        }
        return byOwner.map { (ownerId, entries) ->
            KeybindGroup("huds.$ownerId", groupTitle(ownerId), groupIcon(ownerId), entries)
        }
    }

    private fun placedHuds(): List<Hud> =
        runCatching { ArrayList(HudManager.activeInstances).filterNotNull() }.getOrElse { emptyList() }

    private fun collect(node: Node, path: String, hudTitle: String, entries: MutableList<KeybindEntry>) {
        when (node) {
            is Property<*> -> if (node.isKeybindProperty() && node.isKeybindAction()) entries += entry(path, hudTitle, node)
            is Tree -> node.map.forEach { (id, child) -> collect(child, "$path.$id", hudTitle, entries) }
        }
    }

    private fun entry(path: String, hudTitle: String, prop: Property<*>, forceVisible: Boolean = false) = KeybindEntry(
        path = path,
        category = hudTitle,
        subcategory = prop.localizedGroup("subcategory", "subcategoryKey", ConfigVisualizer.DEFAULT_SUBCATEGORY),
        prop = prop,
        forceVisible = forceVisible,
        owner = hudTitle,
    )

    private fun Property<*>.isKeybindAction(): Boolean {
        val bind = runCatching { get() }.getOrNull() as? OneConfigKeybind ?: return true
        return KeybindManager.isRegistered(bind)
    }

    private fun groupTitle(ownerId: String): String {
        val name = if (ownerId == BUILTIN_HUD_CONFIG_ID) "OneConfig" else modNameFor(ownerId) ?: ownerId
        return translated("oneconfig.keybinds.hud_group", "%s HUDs", name)
    }

    private fun groupIcon(ownerId: String): String? =
        if (ownerId == BUILTIN_HUD_CONFIG_ID) BUILTIN_HUD_ICON
        else HudManager.iconFor(ownerId) ?: configForHud(ownerId)?.icon
}
