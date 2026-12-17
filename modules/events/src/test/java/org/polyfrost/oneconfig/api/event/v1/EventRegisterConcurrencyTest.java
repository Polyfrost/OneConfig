package org.polyfrost.oneconfig.api.event.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.event.v1.events.Event;
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventRegisterConcurrencyTest {
    private static final int THREADS = 8;
    private static final int ITERATIONS = 500;

    @Test
    void concurrentRegistrationKeepsPriorityOrder() throws InterruptedException, ExecutionException {
        List<Integer> called = new ArrayList<>();
        run(thread -> {
            for (int i = 0; i < ITERATIONS; i++) {
                EventManager.INSTANCE.register(new RecordingHandler((thread * 31 + i * 17) % 101, called, false));
            }
        });

        EventManager.INSTANCE.post(new TestEvent());

        assertEquals(THREADS * ITERATIONS, called.size());
        for (int i = 1; i < called.size(); i++) {
            assertTrue(called.get(i - 1) >= called.get(i), "handlers are out of priority order at " + i);
        }
    }

    @Test
    void concurrentRemovalDoesNotBreakRegistration() throws InterruptedException, ExecutionException {
        run(thread -> {
            for (int i = 0; i < ITERATIONS; i++) {
                RecordingHandler handler = new RecordingHandler(i % 7, new ArrayList<>(), true);
                EventManager.INSTANCE.register(handler);
                if (thread % 2 == 0) {
                    EventManager.INSTANCE.unregister(handler);
                } else {
                    EventManager.INSTANCE.post(new RemovalEvent());
                }
            }
        });

        EventManager.INSTANCE.post(new RemovalEvent());
        assertTrue(!EventManager.INSTANCE.hasListeners(RemovalEvent.class));
    }

    private static void run(Worker worker) throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            CyclicBarrier start = new CyclicBarrier(THREADS);
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int t = 0; t < THREADS; t++) {
                int thread = t;
                tasks.add(() -> {
                    start.await();
                    worker.run(thread);
                    return null;
                });
            }
            for (Future<Void> result : pool.invokeAll(tasks)) {
                result.get();
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private interface Worker {
        void run(int thread);
    }

    public static final class TestEvent implements Event {
    }

    public static final class RemovalEvent implements Event {
    }

    private static final class RecordingHandler extends EventHandler<Event> {
        private final int priority;
        private final List<Integer> called;
        private final boolean removing;

        private RecordingHandler(int priority, List<Integer> called, boolean removing) {
            this.priority = priority;
            this.called = called;
            this.removing = removing;
        }

        @Override
        public boolean handle(Event event) {
            if (!removing) called.add(priority);
            return removing;
        }

        @Override
        // both test event classes are events
        @SuppressWarnings({"unchecked", "rawtypes"})
        public Class<Event> getEventClass() {
            return (Class) (removing ? RemovalEvent.class : TestEvent.class);
        }

        @Override
        public int getPriority() {
            return priority;
        }
    }
}
