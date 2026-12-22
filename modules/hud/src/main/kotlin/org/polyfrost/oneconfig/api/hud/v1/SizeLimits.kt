/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.hud.v1

private const val DRAG_SLACK = 0.5f

/**
 * The minimum and maximum size of one axis of a HUD, where 0 means no limit
 *
 * An axis is fixed when both ends are the same size. [pinPending] marks an axis that should be fixed at its size once the HUD has one, which is only known after it first renders.
 */
internal data class SizeLimits(
    val min: Float = 0f,
    val max: Float = 0f,
    val pinPending: Boolean = false,
) {
    /** [max], raised to [min] when set below it so the two can be stored in any order */
    val effectiveMax: Float get() = if (max > 0f && min > 0f) maxOf(max, min) else max

    val isFixed: Boolean get() = min > 0f && min == effectiveMax

    val isLimited: Boolean get() = min > 0f || max > 0f

    val pinsSize: Boolean get() = isFixed || pinPending

    fun withMin(value: Float): SizeLimits = SizeLimits(value.coerceAtLeast(0f), max)

    fun withMax(value: Float): SizeLimits = SizeLimits(min, value.coerceAtLeast(0f))

    /** These limits with a pending pin fixed at [rendered], raised to [floor], once the axis has a rendered size */
    fun settled(rendered: Float, floor: Float): SizeLimits =
        if (pinPending && rendered > 0f) pinned(maxOf(rendered, floor)) else this

    /**
     * The limits after the user drags this axis to [size] in the editor, where [box] is the size it has now
     *
     * A fixed or unlimited axis becomes fixed at [size]. Otherwise the drag moves the maximum, or the minimum when there is no maximum, and moves the other end too when the box wouldn't follow the drag without it.
     */
    fun draggedTo(size: Float, box: () -> Float): SizeLimits = when {
        isFixed -> pinned(size)
        effectiveMax > 0f -> {
            val now = box()
            val raiseMin = min > size || (size > now && now < effectiveMax - DRAG_SLACK)
            SizeLimits(if (raiseMin) size else min, size)
        }
        min > 0f -> {
            val now = box()
            val shrinking = size < now && now > min + DRAG_SLACK
            SizeLimits(size, if (shrinking) size else 0f)
        }
        else -> pinned(size)
    }

    companion object {
        val None = SizeLimits()

        val PendingPin = SizeLimits(pinPending = true)

        fun pinned(size: Float): SizeLimits = SizeLimits(size, size)
    }
}
