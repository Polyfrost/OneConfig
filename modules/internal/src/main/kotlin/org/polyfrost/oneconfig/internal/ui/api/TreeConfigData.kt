package org.polyfrost.oneconfig.internal.ui.api

import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle
import org.polyfrost.oneconfig.api.ui.v1.ModCardIcons
import org.polyfrost.oneconfig.api.ui.v1.ModToggles
import org.polyfrost.oneconfig.internal.ui.components.asRenderText
import org.polyfrost.oneconfig.internal.ui.components.localizedValue

class TreeConfigData(
    val tree: Tree,
    override val source: ConfigSource,
    internal val explicitOnOpen: (() -> Unit)? = null,
) : ConfigData {
    override val id: String get() = tree.id ?: ""
    override val title: Any
        get() = localizedValue(tree.getMetadata<Any>("mod_card_title") ?: tree.title ?: id) ?: id

    /**
     * Explicit open handler or the tree's "on_click" metadata used by compat entries that open a mod's
     * own screen instead of an OC config
     */
    override val onOpen: (() -> Unit)?
        get() {
            explicitOnOpen?.let { return it }

            return when (val handler = tree.getMetadata<Any>("on_click")) {
                is Runnable -> handler::run
                is Function0<*> -> ({ handler.invoke() })
                else -> null
            }
        }

    /**
     * Returns the full resource path for the icon from "icon_path" metadata or an OC icon name from
     * "icon_name" metadata or null when the mod has no icon
     */
    override val icon: String?
        get() = ModCardIcons.resolve(
            id,
            tree.getMetadata<String>("mod_card_icon_path")
                ?: tree.getMetadata<String>("icon_path")
                ?: tree.getMetadata<String>("icon_name"),
        )

    override val authors: String?
        get() = tree.getMetadata<String>("mod_card_authors")?.nonBlankOrNull()
            ?: modInfo?.authors?.nonBlankOrNull()

    override val credits: String?
        get() = tree.getMetadata<String>("mod_card_credits")?.nonBlankOrNull()
            ?: modInfo?.credits?.nonBlankOrNull()

    override val version: String?
        get() = tree.getMetadata<String>("mod_card_version")?.nonBlankOrNull()
            ?: modInfo?.version?.nonBlankOrNull()

    override val category: Config.Category
        get() {
            val explicit = tree.getMetadata<Config.Category>("category")
            if (explicit != null && explicit != Config.Category.OTHER) return explicit
            return ThirdPartyModCategories.categoryFor(id, modInfo) ?: explicit ?: Config.Category.OTHER
        }

    override val description: String?
        get() = tree.getMetadata<String>("mod_card_description")?.nonBlankOrNull()
            ?: modInfo?.description?.nonBlankOrNull()

    override val toggle: ModToggle?
        @Suppress("UNCHECKED_CAST") // findMarkedSwitch only returns boolean properties
        get() = ModToggles.toggleFor(id)
            ?: tree.getMetadata<String>(CompatSnapshots.OWNER_METADATA).let { owner ->
                if (owner != null) ModToggles.toggleFor(owner)
                else tree.findMarkedSwitch()?.let { PropertyModToggle(it as Property<Boolean>) } ?: modId?.let(ModToggles::toggleFor)
            }
            ?: tree.findMasterSwitch()?.let(::PropertyModToggle)

    /** The id of the mod this card belongs to, found by its id or else by its title */
    val modId: String? get() = modInfo?.id

    // with the list it was found in, which the loader replaces when a mod is added or updated while the game runs
    private var resolved: Pair<Set<ModInfo>, ModInfo?>? = null

    // synchronized, as the search index reads it off the UI thread, and a read of an older list finishing last would
    // otherwise put back what it found
    private val modInfo: ModInfo?
        @Synchronized get() {
            val mods = ModInfo.loadedMods
            resolved?.takeIf { it.first === mods }?.let { return it.second }
            // the mod found before is looked up again by its id, so an update shows and a mod Hotwire turned off keeps its
            // card's details, rather than another mod of the same name taking them
            val before = resolved?.second
            val found = if (before != null) mods.firstOrNull { it.id == before.id } ?: before else findModInfo(mods)
            return found.also { resolved = mods to it }
        }

    private fun findModInfo(mods: Set<ModInfo>): ModInfo? {
        if (mods.isEmpty()) return null
        val ids = listOfNotNull(
            id.nonBlankOrNull(),
            id.substringBeforeLast('.').nonBlankOrNull()?.takeIf { it != id },
        )
        for (modId in ids) {
            mods.firstOrNull { it.id == modId }?.let { return it }
        }
        // the card title, then the tree's own title, as a card title set by another mod (such as a friendlier name) need not be the
        // name the mod is loaded under
        val names = listOfNotNull(title, localizedValue(tree.title)).mapNotNull { it.asRenderText().nonBlankOrNull() }
        for (name in names.distinct()) {
            mods.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun String.nonBlankOrNull(): String? = trim().takeIf { it.isNotEmpty() }
}
