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

package org.polyfrost.oneconfig.api.event.v1.invoke

import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.internal.EventClassValidator
import java.util.function.Consumer
import java.util.function.Predicate
import kotlin.experimental.ExperimentalTypeInference

/**
 * Class which represents an event handler
 *
 * @param E The event type
 * @see of
 */
public abstract class EventHandler<E : Event> : Comparable<EventHandler<E>> {
    private var errors: Byte = 0

    public abstract fun handle(event: E): Boolean

    public abstract fun getEventClass(): Class<E>

    /**
     * Set the priority of this event handler
     * Higher priority handlers are called first
     * The default priority is 0
     * Handlers with the same priority run in order of registration
     */
    public open fun getPriority(): Int = 0

    final override fun compareTo(other: EventHandler<E>): Int = other.getPriority().compareTo(getPriority())

    /**
     * Convenience method for registering this event handler
     * Equivalent to `EventManager.INSTANCE.register(this)`
     *
     * @return this
     */
    public fun register(): EventHandler<E> {
        EventManager.INSTANCE.register(this)
        return this
    }

    public fun unregister(): EventHandler<E> {
        EventManager.INSTANCE.unregister(this)
        return this
    }

    @ApiStatus.Internal
    public fun onError(): Boolean = errors++ > ERROR_THRESHOLD

    final override fun equals(other: Any?): Boolean {
        if (other === this) return true
        if (other !is EventHandler<*>) return false
        return this.equals(other)
    }

    // subclasses override this typed overload, which equals(Object) delegates to
    @Suppress("WrongEqualsTypeParameter")
    public open fun equals(other: EventHandler<*>): Boolean = false

    final override fun hashCode(): Int = getEventClass().hashCode() + (31 * System.identityHashCode(this))

    public companion object {
        public const val ERROR_THRESHOLD: Byte = 10

        /**
         * Create an event handler from a consumer in a fabric-style way
         *
         * @param cls     the event class
         * @param handler the predicate for the event where returning true removes the event handler
         * @param E     the event type
         * @return the event handler
         */
        // lets Kotlin callers pick the overload by what their lambda returns, with nothing stable that does the same
        @OptIn(ExperimentalTypeInference::class)
        @OverloadResolutionByLambdaReturnType
        @JvmStatic
        public fun <E : Event> ofRemoving(cls: Class<E>, handler: Predicate<in E>): EventHandler<E> {
            EventClassValidator.validate(cls)
            return object : EventHandler<E>() {
                override fun handle(event: E): Boolean = handler.test(event)

                override fun getEventClass(): Class<E> = cls
            }
        }

        /**
         * Create an event handler from a consumer in a fabric-style way
         *
         * @param cls     the event class
         * @param handler the consumer
         * @param E     the event type
         * @return the event handler
         */
        // lets Kotlin callers pick the overload by what their lambda returns, with nothing stable that does the same
        @OptIn(ExperimentalTypeInference::class)
        @OverloadResolutionByLambdaReturnType
        @JvmStatic
        public fun <E : Event> of(cls: Class<E>, handler: Consumer<in E>): EventHandler<E> {
            EventClassValidator.validate(cls)
            return object : EventHandler<E>() {
                override fun handle(event: E): Boolean {
                    handler.accept(event)
                    return false
                }

                override fun getEventClass(): Class<E> = cls
            }
        }

        // lets Kotlin callers pick the overload by what their lambda returns, with nothing stable that does the same
        @OptIn(ExperimentalTypeInference::class)
        @OverloadResolutionByLambdaReturnType
        @JvmStatic
        public fun <E : Event> of(cls: Class<E>, handler: Runnable): EventHandler<E> {
            EventClassValidator.validate(cls)
            return object : EventHandler<E>() {
                override fun handle(event: E): Boolean {
                    handler.run()
                    return false
                }

                override fun getEventClass(): Class<E> = cls
            }
        }
    }
}
