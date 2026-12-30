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

package org.polyfrost.oneconfig.api.event.v1.events

import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.event.v1.EventManager

public open class MouseInputEvent public constructor(
    @JvmField public val button: Int,
    /**
     * [RELEASED] or [PRESSED].
     */
    @JvmField public val state: Int,
) : Event {

    public open operator fun component1(): Int = button

    public open operator fun component2(): Int = state

    /**
     * This event is only fired when the mouse is moved inside a screen
     *
     * The provided coordinates are SCREEN coordinates and not minecraft-specific ones
     */
    public class Moved private constructor() : Event {
        public var x: Float = 0f
            private set
        public var y: Float = 0f
            private set

        public operator fun component1(): Float = x

        public operator fun component2(): Float = y

        public companion object {
            private val INSTANCE = Moved()

            @ApiStatus.Internal
            @JvmStatic
            public fun post(x: Float, y: Float) {
                INSTANCE.x = x
                INSTANCE.y = y
                EventManager.INSTANCE.post(INSTANCE)
            }
        }
    }

    public companion object {
        public const val RELEASED: Int = 0
        public const val PRESSED: Int = 1
    }
}
