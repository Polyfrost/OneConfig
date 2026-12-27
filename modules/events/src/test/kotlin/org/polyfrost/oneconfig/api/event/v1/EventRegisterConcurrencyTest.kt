package org.polyfrost.oneconfig.api.event.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.event.v1.events.Event
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors

class EventRegisterConcurrencyTest {

    @Test
    fun concurrentRegistrationKeepsPriorityOrder() {
        val called = ArrayList<Int>()
        run { thread ->
            for (i in 0 until ITERATIONS) {
                EventManager.INSTANCE.register(RecordingHandler((thread * 31 + i * 17) % 101, called, false))
            }
        }

        EventManager.INSTANCE.post(TestEvent())

        assertEquals(THREADS * ITERATIONS, called.size)
        for (i in 1 until called.size) {
            assertTrue(called[i - 1] >= called[i], "handlers are out of priority order at " + i)
        }
    }

    @Test
    fun concurrentRemovalDoesNotBreakRegistration() {
        run { thread ->
            for (i in 0 until ITERATIONS) {
                val handler = RecordingHandler(i % 7, ArrayList<Int>(), true)
                EventManager.INSTANCE.register(handler)
                if (thread % 2 == 0) {
                    EventManager.INSTANCE.unregister(handler)
                } else {
                    EventManager.INSTANCE.post(RemovalEvent())
                }
            }
        }

        EventManager.INSTANCE.post(RemovalEvent())
        assertTrue(!EventManager.INSTANCE.hasListeners(RemovalEvent::class.java))
    }

    @Test
    fun concurrentRegistrationOfOneHandlerRunsItOnce() {
        val called = ArrayList<Int>()
        val handler = RecordingHandler(0, called, false)
        run { _ -> EventManager.INSTANCE.register(handler) }

        EventManager.INSTANCE.post(TestEvent())
        EventManager.INSTANCE.unregister(handler)

        assertEquals(1, called.size)
    }

    private fun interface Worker {
        fun run(thread: Int)
    }

    class TestEvent : Event

    class RemovalEvent : Event

    private class RecordingHandler(private val priority: Int, private val called: MutableList<Int>, private val removing: Boolean) : EventHandler<Event>() {

        override fun handle(event: Event): Boolean {
            if (!removing) called.add(priority)
            return removing
        }

        @Suppress("UNCHECKED_CAST") // both test event classes are events
        override fun getEventClass(): Class<Event> = (if (removing) RemovalEvent::class.java else TestEvent::class.java) as Class<Event>

        override fun getPriority(): Int = priority
    }

    private companion object {
        private const val THREADS = 8
        private const val ITERATIONS = 500

        private fun run(worker: Worker) {
            val pool = Executors.newFixedThreadPool(THREADS)
            try {
                val start = CyclicBarrier(THREADS)
                val tasks = ArrayList<Callable<Void>>()
                for (t in 0 until THREADS) {
                    val thread = t
                    tasks.add {
                        start.await()
                        worker.run(thread)
                        null
                    }
                }
                for (result in pool.invokeAll(tasks)) {
                    result.get()
                }
            } finally {
                pool.shutdownNow()
            }
        }
    }
}
