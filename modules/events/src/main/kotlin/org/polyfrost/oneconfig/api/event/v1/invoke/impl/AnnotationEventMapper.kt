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

package org.polyfrost.oneconfig.api.event.v1.invoke.impl

import org.polyfrost.oneconfig.api.event.v1.EventException
import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.internal.EventClassValidator
import org.polyfrost.oneconfig.api.event.v1.invoke.EventCollector
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler
import org.polyfrost.oneconfig.utils.v1.MHUtils
import java.lang.reflect.Method

public open class AnnotationEventMapper : EventCollector {
    override fun collect(`object`: Any): List<EventHandler<*>> {
        val methods = `object`.javaClass.declaredMethods
        val list = ArrayList<EventHandler<*>>(Math.min(10, methods.size))
        for (m in methods) {
            val ann = m.getAnnotation(Subscribe::class.java) ?: continue
            list.add(create(m, `object`, ann.priority))
        }
        return list
    }

    private companion object {

        // the parameter was checked to be an Event above
        @Suppress("UNCHECKED_CAST")
        private fun create(m: Method, owner: Any, priority: Int): EventHandler<*> {
            val description = m.declaringClass.name + "." + m.name
            if (m.parameterCount != 1) {
                throw EventException("Failed to register @Subscribe handler " + description + ": method must have exactly 1 parameter of a concrete event type")
            }
            val parameterType = m.parameterTypes[0]
            val problem = EventClassValidator.describeProblem(parameterType)
            if (problem != null) {
                throw EventException("Failed to register @Subscribe handler " + description + ": " + problem)
            }
            val cls = parameterType as Class<Event>
            try {
                if (m.returnType === Boolean::class.java) {
                    val f = MHUtils.getPredicateHandle(owner, m.name, cls).getOrThrow()
                    return object : EventHandler<Event>() {
                        override fun handle(event: Event): Boolean = f.test(event)

                        override fun getEventClass(): Class<Event> = cls

                        override fun getPriority(): Int = priority
                    }
                } else if (m.returnType === Void.TYPE) {
                    val f = MHUtils.getConsumerHandle(owner, m.name, cls).getOrThrow()
                    return object : EventHandler<Event>() {
                        override fun handle(event: Event): Boolean {
                            f.accept(event)
                            return false
                        }

                        override fun getEventClass(): Class<Event> = cls

                        override fun getPriority(): Int = priority
                    }
                } else throw EventException("Failed to register event handler: Method must return boolean or void")
            } catch (e: Throwable) {
                throw EventException("Failed to register event handler: signature should be public void method(Event event) {}", e)
            }
        }
    }
}
