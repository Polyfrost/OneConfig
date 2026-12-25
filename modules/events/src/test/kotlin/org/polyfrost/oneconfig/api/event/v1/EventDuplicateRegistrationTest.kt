package org.polyfrost.oneconfig.api.event.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler

class EventDuplicateRegistrationTest {
    @Test
    fun registeringAnEventHandlerAgainDoesNotRunItTwice() {
        var calls = 0
        val handler = eventHandler { _: DuplicateEvent -> calls++; Unit }.register()

        EventManager.INSTANCE.post(DuplicateEvent())
        assertEquals(1, calls)

        assertTrue(EventManager.INSTANCE.unregister(handler))
        assertFalse(EventManager.INSTANCE.hasListeners(DuplicateEvent::class.java))
        EventManager.INSTANCE.post(DuplicateEvent())
        assertEquals(1, calls)

        handler.register()
        EventManager.INSTANCE.post(DuplicateEvent())
        handler.unregister()
        assertEquals(2, calls)
    }

    @Test
    fun registeringAHandlerWhileItRunsDoesNotRunItTwice() {
        var calls = 0
        val handler = object : EventHandler<ReentrantEvent>() {
            override fun handle(event: ReentrantEvent): Boolean {
                calls++
                register()
                return false
            }

            override fun getEventClass() = ReentrantEvent::class.java
        }.register()

        EventManager.INSTANCE.post(ReentrantEvent())
        EventManager.INSTANCE.post(ReentrantEvent())
        handler.unregister()

        assertEquals(2, calls)
    }

    @Test
    fun differentHandlersThatCountAsEqualBothRun() {
        val calls = ArrayList<String>()
        val handlers = listOf("A", "B").map { EqualHandler(it, calls).register() }

        EventManager.INSTANCE.post(EqualEvent())
        handlers.forEach { it.unregister() }

        assertEquals(listOf("A", "B"), calls.sorted())
        assertFalse(EventManager.INSTANCE.hasListeners(EqualEvent::class.java))
    }

    private class EqualHandler(private val name: String, private val calls: MutableList<String>) : EventHandler<EqualEvent>() {
        override fun handle(event: EqualEvent): Boolean {
            calls.add(name)
            return false
        }

        override fun getEventClass() = EqualEvent::class.java

        // this is the overload EventHandler leaves open for subclasses
        @Suppress("WrongEqualsTypeParameter")
        override fun equals(other: EventHandler<*>) = other is EqualHandler
    }

    class DuplicateEvent : Event

    class ReentrantEvent : Event

    class EqualEvent : Event
}
