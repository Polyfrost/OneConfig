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

package org.polyfrost.oneconfig.api.event.v1

import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler
import java.util.function.Consumer

public object EventDelay {

    /**
     * Schedules a Consumer to be called after a certain amount of polls from the given event
     *
     * If the amount of polls is below 1 the Consumer is called immediately with a null event
     */
    @JvmStatic
    public fun <E : Event> of(cls: Class<E>, polls: Int, function: Consumer<E>) {
        if (polls < 1) {
            // documented to get null here, which E can't say
            @Suppress("UNCHECKED_CAST")
            (function as Consumer<E?>).accept(null)
        } else {
            object : EventHandler<E>() {
                private var delay = polls

                override fun handle(event: E): Boolean {
                    if (--delay < 1) {
                        // unregister first so the function re-posting this event (e.g. via a nested frame) can't re-fire it
                        unregister()
                        function.accept(event)
                        return true
                    }
                    return false
                }

                override fun getEventClass(): Class<E> = cls
            }.register()
        }
    }

    /**
     * [of] with a Runnable
     */
    @JvmStatic
    public fun <E : Event> of(cls: Class<E>, polls: Int, function: Runnable) {
        of(cls, polls) { _ -> function.run() }
    }

    /**
     * [of] with TickEvent.End
     */
    @JvmStatic
    public fun tick(ticks: Int, function: Runnable) {
        of(TickEvent.End::class.java, ticks, function)
    }
}
