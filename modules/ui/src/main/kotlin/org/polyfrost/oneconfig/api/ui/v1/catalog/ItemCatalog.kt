package org.polyfrost.oneconfig.api.ui.v1.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.compose.render.RenderContext
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.PickerEntry
import org.polyfrost.oneconfig.api.ui.v1.internal.catalogBridge
import java.util.Collections

/** An item, identified by its registry ID such as `minecraft:golden_apple`, with the localized name players see. */
@ExperimentalOneConfigUiApi
public data class ItemDescriptor(override val id: String, override val displayName: String) : PickerEntry

/** An item icon that stays registered with the renderer until [close] is called. */
@ExperimentalOneConfigUiApi
public interface ItemIconHandle : AutoCloseable {
    /** Draws the icon into the given rectangle and returns whether it was drawn. */
    public fun draw(ctx: RenderContext, x: Float, y: Float, w: Float, h: Float, alpha: Float = 1f): Boolean

    override fun close()
}

/**
 * The items the running game knows about. Empty on platforms that cannot list them.
 *
 * The list is read from the registry on first use and kept, so do not call this before the game has started.
 */
@ExperimentalOneConfigUiApi
public object ItemCatalog {
    public fun items(): List<ItemDescriptor> =
        Collections.unmodifiableList(catalogBridge().items())
}

/** The item catalog without duplicates, sorted by name so tiles keep their place between recompositions. */
@ExperimentalOneConfigUiApi
@Composable
public fun rememberItemCatalog(key: Any? = Unit): List<ItemDescriptor> = catalogBridge().rememberItemCatalog(key)

/** The icon handle for the item [id], or `null` until item icons are available. */
@ExperimentalOneConfigUiApi
@Composable
public fun rememberItemIconHandle(id: String): ItemIconHandle? = catalogBridge().rememberItemIconHandle(id)

/**
 * Calls [open] to get an icon handle for as long as item icons are available and the enclosing HUD, if
 * there is one, is visible. The handle is closed when [key] changes or the composition leaves.
 */
@ExperimentalOneConfigUiApi
@Composable
public fun <T : ItemIconHandle> rememberItemIconHandle(key: Any?, open: () -> T?): T? =
    catalogBridge().rememberItemIconHandle(key, open)

/** The icon for the item [id], or the [placeholder] icon while it is unknown. [framed] adds the theme's chip background. */
@ExperimentalOneConfigUiApi
@Composable
public fun ItemIcon(
    id: String,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
    alpha: Float = 1f,
    placeholder: String = "eye-off",
) {
    ItemIcon(rememberItemIconHandle(id), modifier, framed, alpha, placeholder)
}

/** Draws [itemIcon], or the [placeholder] icon while it is `null`. */
@ExperimentalOneConfigUiApi
@Composable
public fun ItemIcon(
    itemIcon: ItemIconHandle?,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
    alpha: Float = 1f,
    placeholder: String = "eye-off",
) {
    catalogBridge().ItemIcon(itemIcon, modifier, framed, alpha, placeholder)
}
