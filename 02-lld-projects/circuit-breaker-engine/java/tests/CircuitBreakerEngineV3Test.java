import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Circuit Breaker Engine v3-optimized: the bulkhead in front of a
 * breaker, the named registry with isolated breakers, and state-change listeners.
 *
 * <p>The clock is injected, so time moves by arithmetic and nothing sleeps.
 */
public class CircuitBreakerEngineV3Test {

    private AtomicLong fakeNow;
    private Clock fakeClock;
    private CircuitBreakerRegistry registry;

    @BeforeEach
    void setUp() {
        fakeNow = new AtomicLong(1_000L);
        fakeClock = fakeNow::get;
        registry = new CircuitBreakerRegistry(new CircuitBreakerConfig(2, 5_000L), fakeClock);
    }

    private static Callable<String> failing() {
        return () -> {
            throw new IllegalStateException("downstream is down");
        };
    }

    @Test
    void testRegistryReturnsTheSameBreakerPerName() {
        CircuitBreaker first = registry.get("payments");
        CircuitBreaker second = registry.get("payments");
        CircuitBreaker other = registry.get("search");

        assertSame(first, second, "the same name must give the same breaker");
        assertNotSame(first, other, "a different name must give a different breaker");
        assertEquals(2, registry.names().size());
        assertEquals("payments", first.getName());
    }

    @Test
    void testBreakersAreIsolatedPerName() throws Exception {
        CircuitBreaker payments = registry.get("payments");
        CircuitBreaker search = registry.get("search");

        for (int i = 0; i < 2; i++) {
            assertThrows(IllegalStateException.class, () -> payments.execute(failing()));
        }

        assertEquals("OPEN", payments.getStateName());
        assertEquals("CLOSED", search.getStateName(), "one dependency failing must not open another");
        assertEquals(0, search.getConsecutiveFailureCount());
    }

    @Test
    void testListenerGetsTheClosedToOpenTransition() throws Exception {
        List<String> events = new ArrayList<>();
        registry.addListener((name, from, to) -> events.add(name + ":" + from + "->" + to));
        CircuitBreaker payments = registry.get("payments");

        for (int i = 0; i < 2; i++) {
            assertThrows(IllegalStateException.class, () -> payments.execute(failing()));
        }

        assertEquals(Arrays.asList("payments:CLOSED->OPEN"), events);
    }

    @Test
    void testListenerGetsTheOpenToHalfOpenPromotion() throws Exception {
        List<String> events = new ArrayList<>();
        registry.addListener((name, from, to) -> events.add(name + ":" + from + "->" + to));
        CircuitBreaker payments = registry.get("payments");

        for (int i = 0; i < 2; i++) {
            assertThrows(IllegalStateException.class, () -> payments.execute(failing()));
        }
        fakeNow.addAndGet(5_000L);

        assertEquals("HALF_OPEN", payments.getStateName());
        assertEquals(Arrays.asList("payments:CLOSED->OPEN", "payments:OPEN->HALF_OPEN"), events);
    }

    @Test
    void testRemovedListenerStopsReceiving() throws Exception {
        List<String> events = new ArrayList<>();
        CircuitBreakerListener listener = (name, from, to) -> events.add(name + ":" + to);
        registry.addListener(listener);
        CircuitBreaker payments = registry.get("payments");
        registry.removeListener(listener);

        for (int i = 0; i < 2; i++) {
            assertThrows(IllegalStateException.class, () -> payments.execute(failing()));
        }

        assertEquals("OPEN", payments.getStateName());
        assertTrue(events.isEmpty(), "a removed listener must not be called");
        assertEquals(0, registry.listenerCount());
    }

    @Test
    void testBrokenListenerDoesNotBreakTheCallPath() throws Exception {
        registry.addListener((name, from, to) -> {
            throw new IllegalStateException("listener is broken");
        });
        List<String> events = new ArrayList<>();
        registry.addListener((name, from, to) -> events.add(name + ":" + to));
        CircuitBreaker payments = registry.get("payments");

        for (int i = 0; i < 2; i++) {
            assertThrows(IllegalStateException.class, () -> payments.execute(failing()));
        }

        assertEquals("OPEN", payments.getStateName());
        assertEquals(Arrays.asList("payments:OPEN"), events,
                "a broken listener must not stop the next one");
    }

    @Test
    void testBulkheadRejectsWhenFullAndIsNotABreakerFailure() throws Exception {
        CircuitBreaker search = registry.get("search");
        Bulkhead bulkhead = new Bulkhead(1);
        ExecutionWrapper wrapper = new ExecutionWrapper(search, BackoffPolicy.of(10L, 40L),
                Sleeper.none(), 3, bulkhead);

        assertTrue(bulkhead.tryAcquire(), "the test holds the only slot");

        BulkheadFullException rejected = assertThrows(BulkheadFullException.class,
                () -> wrapper.execute(() -> "never runs"));

        assertEquals(1, rejected.getMaxConcurrent());
        assertEquals(1L, bulkhead.rejectedCount());
        assertEquals("CLOSED", search.getStateName(), "a rejection must not move the breaker");
        assertEquals(0, search.getConsecutiveFailureCount());

        bulkhead.release();
        assertEquals("ok", wrapper.execute(() -> "ok"), "the slot is free again");
    }

    @Test
    void testBulkheadSlotIsReleasedAfterSuccessAndAfterFailure() throws Exception {
        CircuitBreaker payments = registry.get("payments");
        Bulkhead bulkhead = new Bulkhead(1);
        ExecutionWrapper wrapper = new ExecutionWrapper(payments, BackoffPolicy.of(10L, 40L),
                Sleeper.none(), 1, bulkhead);

        assertEquals("ok", wrapper.execute(() -> "ok"));
        assertEquals(0, bulkhead.inFlight(), "a successful call must give the slot back");

        assertThrows(IllegalStateException.class, () -> wrapper.execute(failing()));
        assertEquals(0, bulkhead.inFlight(), "a failed call must give the slot back too");
        assertEquals(2L, bulkhead.admittedCount());
    }

    @Test
    void testBulkheadNeverExceedsItsLimitUnderConcurrency() throws Exception {
        Bulkhead bulkhead = new Bulkhead(2);
        AtomicInteger peak = new AtomicInteger();
        AtomicInteger completed = new AtomicInteger();
        int threads = 8;

        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            Thread worker = new Thread(() -> {
                for (int attempt = 0; attempt < 50; attempt++) {
                    if (bulkhead.tryAcquire()) {
                        int now = bulkhead.inFlight();
                        peak.updateAndGet(current -> Math.max(current, now));
                        try {
                            completed.incrementAndGet();
                        } finally {
                            bulkhead.release();
                        }
                    }
                }
            });
            workers.add(worker);
            worker.start();
        }
        for (Thread worker : workers) {
            worker.join(5_000L);
        }

        assertTrue(peak.get() <= 2, "in-flight calls must never exceed the limit, saw " + peak.get());
        assertEquals(threads * 50, (int) (completed.get() + bulkhead.rejectedCount()),
                "every attempt was either admitted or rejected, never lost");
        assertEquals(0, bulkhead.inFlight());
    }

    @Test
    void testDirectBreakerSwallowsAThrowingListener() throws Exception {
        CircuitBreaker direct = new CircuitBreaker(new CircuitBreakerConfig(1, 5_000L), fakeClock,
                "direct", (name, from, to) -> {
                    throw new IllegalStateException("listener is broken");
                });

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> direct.execute(failing()));

        assertEquals("downstream is down", failure.getMessage(),
                "the call must surface the downstream failure, not the listener's");
        assertEquals("OPEN", direct.getStateName(), "the transition still happened");
    }

    @Test
    void testBadArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Bulkhead(0));
        assertThrows(IllegalArgumentException.class, () -> registry.get(" "));
        assertThrows(IllegalArgumentException.class, () -> registry.get(null));
        assertThrows(IllegalArgumentException.class, () -> registry.addListener(null));
        assertThrows(IllegalArgumentException.class,
                () -> new CircuitBreakerRegistry(null, fakeClock));
        assertThrows(IllegalStateException.class, () -> new Bulkhead(1).release());
    }
}
