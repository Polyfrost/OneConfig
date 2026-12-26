package org.polyfrost.oneconfig.internal.ui.hud

import androidx.compose.runtime.snapshots.Snapshot
import org.polyfrost.design.ui.components.MenuAction
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.internal.ui.components.translated

internal enum class HudOrder { Front, Forward, Backward, Back }

/**
 * How far HUDs at [moving] have to shift to end up past the HUDs at [others], or 0 when they are there already
 *
 * All of [moving] shifts by the same amount, so HUDs which move together keep their order
 */
internal fun hudOrderShift(moving: List<Int>, others: List<Int>, order: HudOrder): Int {
    if (moving.isEmpty() || others.isEmpty()) return 0
    val low = moving.min()
    val high = moving.max()
    return when (order) {
        HudOrder.Front -> maxOf(0, others.max() + 1 - low)
        HudOrder.Forward -> others.filter { it >= low }.minOrNull()?.let { it + 1 - low } ?: 0
        HudOrder.Backward -> others.filter { it <= high }.maxOrNull()?.let { it - 1 - high } ?: 0
        HudOrder.Back -> minOf(0, others.min() - 1 - high)
    }
}

/** The menu which moves [targets] over or behind the other HUDs and chat, or null when other mods draw them */
internal fun hudOrderMenuEntry(targets: List<Hud>): MenuAction? {
    val moving = targets.flatMap(HudManager::mergeGroupOf).distinct().filter { it.canReorder }
    if (moving.isEmpty()) return null
    val instances = HudManager.activeInstances
    val others = instances.filter { it.canReorder && it !in moving }.map { it.zOrder }.toMutableList()
    // chat without a HUD of its own sits at 0
    if (instances.none { it.isChatWindow }) others += 0
    fun entry(order: HudOrder, label: String, icon: String?): MenuAction {
        val shift = hudOrderShift(moving.map { it.zOrder }, others, order)
        return MenuAction(
            label,
            { Snapshot.withMutableSnapshot { moving.forEach { it.zOrder += shift } } },
            icon = icon,
            enabled = shift != 0,
        )
    }
    return MenuAction(
        translated("oneconfig.hud.menu.order", "Order"),
        {},
        icon = "layers",
        children = listOf(
            entry(HudOrder.Front, translated("oneconfig.hud.menu.order.front", "Bring to front"), "pad-top"),
            entry(HudOrder.Forward, translated("oneconfig.hud.menu.order.forward", "Bring forward"), "up"),
            entry(HudOrder.Backward, translated("oneconfig.hud.menu.order.backward", "Send backward"), "down"),
            entry(HudOrder.Back, translated("oneconfig.hud.menu.order.back", "Send to back"), "pad-bottom"),
        ),
    )
}
