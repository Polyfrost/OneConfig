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

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.events.InitializationEvent
import org.polyfrost.oneconfig.api.event.v1.internal.EventClassValidator
import org.polyfrost.oneconfig.api.event.v1.invoke.EventCollector
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler
import org.polyfrost.oneconfig.api.event.v1.invoke.impl.AnnotationEventMapper
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.utils.v1.LogScanner
import org.polyfrost.oneconfig.utils.v1.TableHelper
import java.util.ArrayDeque
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Consumer
import java.util.stream.Collectors
import kotlin.reflect.KClass

/**
 * Manages all events from OneConfig
 */
public class EventManager private constructor() {
    private val collectors = ArrayDeque<EventCollector>(2)
    private val cache = Collections.synchronizedMap(WeakHashMap<Any, Iterable<EventHandler<*>>>(5))
    private val handlers = ConcurrentHashMap<Class<out Event>, MutableList<EventHandler<*>>>(8)

    init {
        registerCollector(AnnotationEventMapper())
        if (Platform.compatibility().isDevelopment) {
            register(EventHandler.of(InitializationEvent::class.java, Runnable {
                if (handlers.isNotEmpty()) {
                    LOGGER.info(registeredHandlersDebugTable)
                }
            }))
        }
    }

    public val registeredHandlersDebugTable: String
        get() {
            val classes = Array(handlers.size + 1) { "" }
            val handles = Array(handlers.size + 1) { "" }
            classes[0] = "Event Class"
            handles[0] = "Handlers"
            var i = 1
            for (entry in handlers.entries) {
                handles[i] = entry.value.size.toString()
                classes[i++] = entry.key.name.replace("org.polyfrost.oneconfig.api.event.v1.events.", "builtin.")
            }
            return TableHelper.makeTableFromColumns("Registered Event Handlers:", classes, handles)
        }

    /**
     * Registers an object to the event manager
     *
     * Set removable to true if you want to unregister these events later
     *
     * @param object The object to register
     */
    public fun register(`object`: Any) {
        register(`object`, false)
    }

    /**
     * Register an object to the event manager
     *
     * @param removable whether this object's event handlers can be removed
     */
    public fun register(`object`: Any?, removable: Boolean) {
        require(`object` !is Class<*>) { "Pass an instance of an object, not the class itself!" }
        requireNotNull(`object`) { "Object cannot be null!" }
        var registeredSomething = false
        for (m in collectors) {
            val h = m.collect(`object`) ?: continue
            val iter = h.iterator()
            if (!iter.hasNext()) {
                continue
            }
            if (removable) {
                cache[`object`] = h
            }
            while (iter.hasNext()) {
                register(iter.next())
                registeredSomething = true
            }
        }
        require(registeredSomething) { "Didn't find any valid event handlers in " +
                    `object`.javaClass
                            .name +
                    "! Make sure you are passing an instance, and that you have a method annotated with @Subscribe or that your custom collector is registered before you call register." }
    }

    @SafeVarargs
    public fun register(vararg handlers: EventHandler<out Event>) {
        for (handler in handlers) {
            register(handler)
        }
    }

    /**
     * Register an event handler
     *
     * Does nothing if this handler instance is already registered.
     *
     * @param handler The handler to register
     * @throws IllegalArgumentException if the handler's event class is not a concrete, postable event type
     */
    public fun register(handler: EventHandler<*>) {
        EventClassValidator.validate(handler.getEventClass())
        val handles = handlers.computeIfAbsent(handler.getEventClass()) { _ -> CopyOnWriteArrayList<EventHandler<*>>() }
        synchronized(handles) {
            // not contains, since handlers can override equals and different ones must all run
            if (handles.any { it === handler }) return
            // comparing only reads the priorities, so handlers of different events compare too
            @Suppress("UNCHECKED_CAST")
            val idx = Collections.binarySearch(handles as List<EventHandler<Event>>, handler as EventHandler<Event>)
            handles.add(if (idx < 0) -idx - 1 else idx, handler)
        }
    }

    @SafeVarargs
    public fun unregister(vararg handlers: EventHandler<out Event>) {
        for (handler in handlers) {
            unregister(handler)
        }
    }

    public fun unregister(handler: EventHandler<*>): Boolean {
        val set = handlers[handler.getEventClass()] ?: return false
        synchronized(set) {
            return set.remove(handler)
        }
    }

    /**
     * Remove the event handlers that were provided by the given object
     * This method only works if the object was registered with removable true
     */
    public fun unregister(`object`: Any): Boolean {
        val h = cache.remove(`object`)
            ?: throw IllegalArgumentException(
                    "Event handling object needs to be registered with removable as true to be unregistered; use register(Object, true)")
        var state = true
        for (handler in h) {
            if (!unregister(handler)) {
                state = false
            }
        }
        return state
    }

    public fun registerCollector(collector: EventCollector) {
        collectors.addFirst(collector)
    }

    public fun hasListeners(cls: Class<out Event>): Boolean {
        val handles = handlers[cls]
        return !handles.isNullOrEmpty()
    }

    /**
     * Posts an event to any registered listeners
     *
     * @param event The event to post
     */
    // handlers are stored per event class, so they all take this event, and the list is copy-on-write
    @Suppress("UNCHECKED_CAST")
    public fun <E : Event> post(event: E?) {
        if (event == null) {
            return
        }
        val handles = handlers[event.javaClass]
        if (handles.isNullOrEmpty()) {
            return
        }
        val evc = event as? Event.Cancellable
        for (handler in handles) {
            if (evc != null && evc.cancelled) {
                return
            }
            try {
                if ((handler as EventHandler<E>).handle(event)) {
                    synchronized(handles) {
                        handles.remove(handler)
                    }
                }
            } catch (ex: EventException) {
                throw ex
            } catch (throwable: Throwable) {
                //noinspection StringConcatenationArgumentToLogCall
                LOGGER.error("Failed to invoke event handler for " + event.javaClass.name, throwable)
                if (Platform.compatibility().isDevelopment) {
                    throw EventException(
                            "Event handler " + handler.javaClass
                                    .name + " for " + handler.getEventClass().name + " failed",
                            throwable)
                }
                if (handler.onError()) {
                    LOGGER.error(
                            "removing {} registered to {} as it has failed too many times ({})",
                            handler,
                            event.javaClass.name,
                            EventHandler.ERROR_THRESHOLD)
                    val blamed = LogScanner.identifyFromStacktrace(throwable)
                            .stream()
                            .map(ModInfo::name)
                            .collect(Collectors.joining(", "))
                    Platform.compatibility().displayChatMessage(
                            Component.text(
                                    "Something internally in the mod(s) " + blamed + " has failed. Please report this to their developers and attach the log."
                            ).color(NamedTextColor.RED)
                    )
                    unregister(handler)
                }
            }
        }
    }

    public companion object {
        /**
         * The instance of the [EventManager]
         */
        @JvmField public val INSTANCE: EventManager = EventManager()
        private val LOGGER = LogManager.getLogger("OneConfig/Events")

        /**
         * Convenience method for registering an event handler
         * Equal to
         * [EventManager.INSTANCE]`.register(`[EventHandler.of]`)`
         */
        @JvmStatic
        public fun <E : Event> register(cls: Class<E>, handler: Consumer<E>): EventHandler<E> = EventHandler.of(cls, handler).register()

        @JvmStatic
        public fun <E : Event> register(cls: Class<E>, handler: Runnable): EventHandler<E> = EventHandler.of(cls, handler).register()

        /**
         * Convenience method for registering an event handler
         * Equal to
         * [EventManager.INSTANCE]`.register(`[EventHandler.of]`)`
         */
        @JvmStatic
        public fun <E : Event> register(cls: KClass<E>, handler: Consumer<E>): EventHandler<E> = EventHandler.of(cls.java, handler).register()
    }
}
