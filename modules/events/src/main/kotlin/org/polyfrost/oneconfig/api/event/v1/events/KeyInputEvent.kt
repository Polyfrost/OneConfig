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

/**
 * Raw key event dispatched by the Minecraft instance
 */
public open class KeyInputEvent public constructor(
    /**
     * The keycode that created this event
     *
     * A value of 0 means this was a character event and not a coded event (see [character])
     */
    @JvmField public val key: Int,
    /**
     * The character that created this event
     * A value of 0 means this was a coded event and not a character event (see [key])
     */
    @JvmField public val character: Char,
    /**
     * [RELEASED], [PRESSED], or [REPEAT]
     */
    @JvmField public val state: Int,
) : Event {

    public open operator fun component1(): Int = key

    public open operator fun component2(): Char = character

    public open operator fun component3(): Int = state

    public open val isPressed: Boolean
        get() = state != RELEASED

    public companion object {
        public const val RELEASED: Int = 0
        public const val PRESSED: Int = 1
        public const val REPEAT: Int = 2
    }
}
