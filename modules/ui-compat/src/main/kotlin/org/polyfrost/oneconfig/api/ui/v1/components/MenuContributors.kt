@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import java.util.concurrent.ConcurrentHashMap
import org.polyfrost.design.ui.components.MenuEntry as KitMenuEntry
import org.polyfrost.oneconfig.api.ui.v1.menu.ModCardMenuContributors as LiveModCardMenuContributors
import org.polyfrost.oneconfig.api.ui.v1.menu.OptionMenuContributors as LiveOptionMenuContributors

@Deprecated(
    "Moved to org.polyfrost.oneconfig.api.ui.v1.menu.OptionMenuContributors, which uses design-ui menu entries. This will be removed in a later release.",
    ReplaceWith("OptionMenuContributors", "org.polyfrost.oneconfig.api.ui.v1.menu.OptionMenuContributors"),
)
@ExperimentalOneConfigUiApi
public object OptionMenuContributors {
    private val wrappers = ConcurrentHashMap<(Property<*>) -> List<MenuEntry>, (Property<*>) -> List<KitMenuEntry>>()

    @JvmStatic
    public fun register(contributor: (Property<*>) -> List<MenuEntry>) {
        LiveOptionMenuContributors.register(wrappers.computeIfAbsent(contributor) { old -> { property -> old(property).map { it.toKit() } } })
    }

    @JvmStatic
    public fun unregister(contributor: (Property<*>) -> List<MenuEntry>): Boolean {
        val wrapper = wrappers.remove(contributor) ?: return false
        return LiveOptionMenuContributors.unregister(wrapper)
    }

    @JvmStatic
    public fun entriesFor(property: Property<*>): List<MenuEntry> =
        LiveOptionMenuContributors.entriesFor(property).map { it.toOld() }

    @JvmStatic
    @JvmOverloads
    public fun builtInEntries(property: Property<*>, onReset: (() -> Unit)? = null): List<MenuEntry> =
        LiveOptionMenuContributors.builtInEntries(property, onReset).map { it.toOld() }
}

@Deprecated(
    "Moved to org.polyfrost.oneconfig.api.ui.v1.menu.ModCardMenuContributors, which uses design-ui menu entries. This will be removed in a later release.",
    ReplaceWith("ModCardMenuContributors", "org.polyfrost.oneconfig.api.ui.v1.menu.ModCardMenuContributors"),
)
@ExperimentalOneConfigUiApi
public object ModCardMenuContributors {
    private val wrappers = ConcurrentHashMap<(String) -> List<MenuEntry>, (String) -> List<KitMenuEntry>>()

    @JvmStatic
    public fun register(contributor: (modId: String) -> List<MenuEntry>) {
        LiveModCardMenuContributors.register(wrappers.computeIfAbsent(contributor) { old -> { modId -> old(modId).map { it.toKit() } } })
    }

    @JvmStatic
    public fun unregister(contributor: (modId: String) -> List<MenuEntry>): Boolean {
        val wrapper = wrappers.remove(contributor) ?: return false
        return LiveModCardMenuContributors.unregister(wrapper)
    }

    @JvmStatic
    public fun entriesFor(modId: String): List<MenuEntry> =
        LiveModCardMenuContributors.entriesFor(modId).map { it.toOld() }
}
