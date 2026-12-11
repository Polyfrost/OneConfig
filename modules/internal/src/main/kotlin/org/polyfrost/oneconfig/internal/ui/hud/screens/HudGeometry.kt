package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudGroup
import org.polyfrost.oneconfig.api.hud.v1.HudGroups
import org.polyfrost.oneconfig.api.hud.v1.HudManager

internal fun designerSelection(hud: Hud): List<Hud> {
    val selection = HudDesignSession.activeSelection
    return if (hud in selection) selection else listOf(hud)
}

internal fun selectionOrigin(huds: Collection<Hud>): Offset? {
    if (huds.isEmpty()) return null
    return Offset(huds.minOf { it.x }, huds.minOf { it.y })
}

/**
 * What of [huds] can be moved, the same as dragging them on the canvas
 *
 * Each HUD is judged as part of what a click on it picks at the level the user is working at, which is the
 * group inside [entered] it sits in or the HUD alone. That is held only once all of it is locked, while a
 * locked HUD in a group that is not rides along with it
 */
internal fun draggableHuds(huds: Collection<Hud>, entered: HudGroup? = HudDesignSession.enteredGroup): List<Hud> =
    huds.filter { hud -> !unitOf(hud, entered).all { it.locked } }

internal fun moveHudsBy(selection: Collection<Hud>, dx: Float, dy: Float): Boolean {
    if (selection.isEmpty()) return false
    val huds = draggableHuds(selection)
    if (huds.isEmpty()) {
        notifyHudLocked()
        return false
    }
    if (dx == 0f && dy == 0f) return true
    val free = huds.filter { !it.isAnchored }
    val cdx = clampGroupDelta(dx, free, HudManager.guiScreenWidth, { it.x }, { it.scaledWidth })
    val cdy = clampGroupDelta(dy, free, HudManager.guiScreenHeight, { it.y }, { it.scaledHeight })
    if (cdx == 0f && cdy == 0f) return true
    val oneOff = moveSession == null
    if (oneOff) {
        HudManager.setMergeExclusions(huds)
        for (hud in huds) hud.onEditorDragStart()
    }
    try {
        val targets = huds.map { Triple(it, it.x + cdx, it.y + cdy) }
        Snapshot.withMutableSnapshot { applyHudTargets(targets) }
    } finally {
        if (oneOff) {
            HudManager.setMergeExclusions(emptySet())
            for (hud in huds) hud.onEditorDragEnd()
        }
    }
    return true
}

private var moveSession: List<Hud>? = null

internal fun beginHudMove(huds: Collection<Hud>) {
    endHudMove()
    val session = huds.toList()
    moveSession = session
    HudManager.setMergeExclusions(session)
    for (hud in session) hud.onEditorDragStart()
}

internal fun endHudMove() {
    val session = moveSession ?: return
    moveSession = null
    HudManager.setMergeExclusions(emptySet())
    for (hud in session) hud.onEditorDragEnd()
}

internal fun clampMoveFrom(starts: Map<Hud, Pair<Float, Float>>, dx: Float, dy: Float): Pair<Float, Float> {
    val free = HudGroups.roots(starts.keys)
    val cdx = clampGroupDelta(dx, free, HudManager.guiScreenWidth, { starts.getValue(it).first }, { it.scaledWidth })
    val cdy = clampGroupDelta(dy, free, HudManager.guiScreenHeight, { starts.getValue(it).second }, { it.scaledHeight })
    return cdx to cdy
}

internal fun moveHudsFrom(starts: Map<Hud, Pair<Float, Float>>, dx: Float, dy: Float) {
    val (cdx, cdy) = clampMoveFrom(starts, dx, dy)
    applyHudTargets(HudGroups.roots(starts.keys).mapNotNull { member ->
        val (x, y) = starts[member] ?: return@mapNotNull null
        Triple(member, x + cdx, y + cdy)
    })
}

private inline fun clampGroupDelta(
    delta: Float,
    huds: List<Hud>,
    screen: Float,
    pos: (Hud) -> Float,
    size: (Hud) -> Float,
): Float {
    if (screen <= 0f) return delta
    var lo = Float.NEGATIVE_INFINITY
    var hi = Float.POSITIVE_INFINITY
    for (hud in huds) {
        val p = pos(hud)
        val s = size(hud)
        val far = screen - s
        lo = maxOf(lo, minOf(0f, far) - p)
        hi = minOf(hi, maxOf(0f, far) - p)
    }
    if (lo > hi) return delta
    return delta.coerceIn(minOf(lo, 0f), maxOf(hi, 0f))
}

internal fun applyHudTargets(targets: List<Triple<Hud, Float, Float>>) {
    val huds = targets.map { it.first }
    val ordered = targets.sortedBy { (hud) -> huds.count { it !== hud && hud.anchorChainContains(it) } }
    repeat(ordered.size + 1) {
        var moved = false
        for ((hud, tx, ty) in ordered) if (hud.x != tx || hud.y != ty) { hud.setAbsolutePosition(tx, ty); moved = true }
        if (!moved) return
    }
}
