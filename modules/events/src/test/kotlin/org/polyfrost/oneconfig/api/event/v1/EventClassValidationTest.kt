package org.polyfrost.oneconfig.api.event.v1

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.event.v1.internal.EventClassValidator
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler
import org.polyfrost.oneconfig.api.event.v1.invoke.impl.Subscribe
import java.util.function.Consumer

class EventClassValidationTest {
    @Test
    fun creatingHandlerForParentEventTypeFailsAndSuggestsConcreteSubtypes() {
        val e = assertThrows(IllegalArgumentException::class.java) { EventHandler.of(TickEvent::class.java, Consumer<TickEvent> { _ ->
        }) }
        assertTrue(e.message.orEmpty().contains("TickEvent.Start"))
        assertTrue(e.message.orEmpty().contains("TickEvent.End"))
    }

    @Test
    fun creatingHandlerForConcreteEventTypeSucceeds() {
        assertDoesNotThrow { EventHandler.of(TickEvent.Start::class.java, Consumer<TickEvent.Start> { _ ->
        }).register().unregister() }
    }

    @Test
    fun registeringCustomHandlerForParentEventTypeFails() {
        val handler = object : EventHandler<TickEvent>() {
            override fun handle(event: TickEvent): Boolean = false

            override fun getEventClass(): Class<TickEvent> = TickEvent::class.java
        }
        assertThrows(IllegalArgumentException::class.java) { EventManager.INSTANCE.register(handler) }
    }

    @Test
    fun subscribeMethodWithParentEventTypeFailsWithMethodNamed() {
        val e = assertThrows(EventException::class.java) { EventManager.INSTANCE.register(BadSubscriber()) }
        assertTrue(e.message.orEmpty().contains("onTick"))
        assertTrue(e.message.orEmpty().contains("TickEvent.Start"))
    }

    @Test
    fun subscribeMethodWithNonEventParameterFails() {
        val e = assertThrows(EventException::class.java) { EventManager.INSTANCE.register(NotAnEventSubscriber()) }
        assertTrue(e.message.orEmpty().contains("does not implement Event"))
    }

    @Test
    fun subscribeMethodWithConcreteEventTypeSucceeds() {
        val subscriber = GoodSubscriber()
        assertDoesNotThrow {
            EventManager.INSTANCE.register(subscriber, true)
            EventManager.INSTANCE.unregister(subscriber)
        }
    }

    @Test
    fun validatorAcceptsConcreteTypesAndRejectsAbstractOnes() {
        assertNull(EventClassValidator.describeProblem(TickEvent.End::class.java))
        assertTrue(EventClassValidator.describeProblem(TickEvent::class.java).orEmpty().contains("abstract"))
        assertTrue(EventClassValidator.describeProblem(Event::class.java).orEmpty().contains("abstract"))
        assertTrue(EventClassValidator.describeProblem(String::class.java).orEmpty().contains("does not implement Event"))
    }

    // the collector only looks at the signatures of these
    @Suppress("UnusedParameter", "EmptyFunctionBlock") // only the signatures matter
    class BadSubscriber {
        @Subscribe
        fun onTick(event: TickEvent) {
        }
    }

    @Suppress("UnusedParameter", "EmptyFunctionBlock") // only the signatures matter
    class NotAnEventSubscriber {
        @Subscribe
        fun onSomething(value: String) {
        }
    }

    @Suppress("UnusedParameter", "EmptyFunctionBlock") // only the signatures matter
    class GoodSubscriber {
        @Subscribe
        fun onTick(event: TickEvent.End) {
        }
    }
}
