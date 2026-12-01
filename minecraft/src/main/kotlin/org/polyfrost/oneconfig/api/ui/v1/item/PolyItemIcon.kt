package org.polyfrost.oneconfig.api.ui.v1.item

import androidx.compose.runtime.Composable
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import org.polyfrost.compose.composables.NodeCanvas
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.minecraft.mc.NodeMcItemIcon
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.internal.ui.components.item.MinecraftItemCatalogService

/** Draws the item identified by its registry ID, or a placeholder while it is unavailable. */
@Deprecated("Use NodeMcItemIcon from PolyCompose", level = DeprecationLevel.HIDDEN)
@Composable
fun PolyItemIcon(
    id: String,
    size: Float = 16f,
    modifier: PolyModifier = PolyModifier,
    placeholderColor: PolyColor = PolyColor(0xFFAAAAAA.toInt()),
) {
    val item = MinecraftItemCatalogService.item(id)
    if (item != null) {
        NodeMcItemIcon(item, size, modifier)
        return
    }
    NodeCanvas(modifier.size(size, size)) { x, y, w, h ->
        rectStroke(x, y, w, h, placeholderColor, strokeWidth = 1f, radius = 1f)
        line(x, y, x + w, y + h, placeholderColor, strokeWidth = 1f)
    }
}

/** Draws the default icon for [item]. */
@Deprecated(
    "Use NodeMcItemIcon from PolyCompose",
    ReplaceWith("NodeMcItemIcon(item, size, modifier)", "org.polyfrost.compose.minecraft.mc.NodeMcItemIcon"),
    DeprecationLevel.HIDDEN,
)
@Composable
fun PolyItemIcon(item: Item, size: Float = 16f, modifier: PolyModifier = PolyModifier) {
    NodeMcItemIcon(item, size, modifier)
}

/**
 * Draws a live stack including its optional count, durability, and cooldown decorations.
 *
 * @param countOverride text shown instead of the stack count, or `null` to show the normal vanilla count
 */
@Deprecated(
    "Use NodeMcItemIcon from PolyCompose",
    ReplaceWith("NodeMcItemIcon(stack, size, modifier, decorations, countOverride)", "org.polyfrost.compose.minecraft.mc.NodeMcItemIcon"),
    DeprecationLevel.HIDDEN,
)
@Composable
fun PolyItemIcon(
    stack: ItemStack,
    size: Float = 16f,
    modifier: PolyModifier = PolyModifier,
    decorations: Boolean = true,
    countOverride: String? = null,
) {
    NodeMcItemIcon(stack, size, modifier, decorations, countOverride)
}
