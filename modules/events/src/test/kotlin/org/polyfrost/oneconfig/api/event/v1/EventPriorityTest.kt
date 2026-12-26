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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler

class EventPriorityTest {
    @Test
    fun handlersRunByPriorityThenRegistrationOrder() {
        val calls = ArrayList<String>()
        val names = listOf("A", "B", "C", "D", "E", "F", "G")
        val priorities = listOf(0, 0, 5, 0, 5, -1, 0)
        val registered = names.zip(priorities) { name, priority ->
            object : EventHandler<OrderEvent>() {
                override fun handle(event: OrderEvent): Boolean {
                    calls.add(name)
                    return false
                }

                override fun getEventClass(): Class<OrderEvent> = OrderEvent::class.java

                override fun getPriority(): Int = priority
            }.register()
        }

        EventManager.INSTANCE.post(OrderEvent())
        registered.forEach { it.unregister() }

        assertEquals(listOf("C", "E", "A", "B", "D", "G", "F"), calls)
    }

    class OrderEvent : Event
}
