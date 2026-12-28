package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

private const val OVERLAP_SLOP = 0.5f

/**
 * Places the canvas hint where it covers the least
 *
 * HUDs live anywhere on screen so a hint pinned to one edge sooner or later sits on top of the HUD being
 * worked on
 */
internal class HudHintPlacement(root: IntSize, hint: IntSize, private val margin: Float) {
    private val w = hint.width.toFloat()
    private val h = hint.height.toFloat()
    private val left = margin
    private val right = (root.width - w - margin).coerceAtLeast(left)
    private val top = margin
    private val bottom = (root.height - h - margin).coerceAtLeast(top)
    private val centerX = (root.width - w) / 2f

    private val preferred = listOf(
        Offset(centerX, bottom),
        Offset(centerX, top),
        Offset(left, bottom),
        Offset(right, bottom),
        Offset(left, top),
        Offset(right, top),
    )

    fun canStay(slot: Offset, obstacles: List<Rect>): Boolean =
        slot.x in left - OVERLAP_SLOP..right + OVERLAP_SLOP &&
            slot.y in top - OVERLAP_SLOP..bottom + OVERLAP_SLOP &&
            isClear(slot, obstacles, margin / 4f)

    fun centredOn(other: Offset, otherSize: IntSize): Offset = Offset(
        (other.x + (otherSize.width - w) / 2f).coerceIn(left, right),
        (other.y + (otherSize.height - h) / 2f).coerceIn(top, bottom),
    )

    fun findClear(obstacles: List<Rect>): Offset? {
        preferred.firstOrNull { isClear(it, obstacles, margin) }?.let { return it }
        val xs = obstacles.flatMap { listOf(it.left - margin - w, it.right + margin) }
            .filter { it in left..right }
            .sortedBy { abs(it - centerX) }
        val ys = obstacles.flatMap { listOf(it.top - margin - h, it.bottom + margin) }
            .filter { it in top..bottom }
            .sortedDescending()
        for (y in listOf(bottom, top)) {
            xs.firstOrNull { isClear(Offset(it, y), obstacles, margin) }?.let { return Offset(it, y) }
        }
        for (x in listOf(left, right)) {
            ys.firstOrNull { isClear(Offset(x, it), obstacles, margin) }?.let { return Offset(x, it) }
        }
        return null
    }

    /** Every edge and corner is scored by how much a HUD or panel would cover it and the clearest one wins */
    fun leastCovered(obstacles: List<Rect>): Offset = preferred.minBy { slot ->
        val box = Rect(slot.x, slot.y, slot.x + w, slot.y + h)
        obstacles.sumOf { overlapArea(box, it).toDouble() }
    }

    private fun isClear(slot: Offset, obstacles: List<Rect>, gap: Float): Boolean = obstacles.none { o ->
        slot.x + w > o.left - gap + OVERLAP_SLOP && slot.x < o.right + gap - OVERLAP_SLOP &&
            slot.y + h > o.top - gap + OVERLAP_SLOP && slot.y < o.bottom + gap - OVERLAP_SLOP
    }
}

/** Where the hint and the shortcuts button were last put, so each stays there for as long as its place is clear */
internal class HudHintSlots {
    var hint: Offset? = null
        private set
    var button: Offset? = null
        private set

    fun placeHint(placement: HudHintPlacement, buttonSize: IntSize, obstacles: List<Rect>) {
        hint = button?.let { placement.centredOn(it, buttonSize) }?.takeIf { placement.canStay(it, obstacles) }
            ?: hint?.takeIf { placement.canStay(it, obstacles) }
            ?: placement.findClear(obstacles)
            ?: placement.leastCovered(obstacles)
    }

    /** Returns whether there is a clear place for the button, preferably one that is clear of [withActionBars] too */
    fun placeButton(placement: HudHintPlacement, obstacles: List<Rect>, withActionBars: () -> List<Rect>): Boolean {
        val clear = button?.takeIf { placement.canStay(it, obstacles) }
            ?: placement.findClear(withActionBars())
            ?: placement.findClear(obstacles)
            ?: return false
        button = clear
        return true
    }
}
