import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit and concurrency tests for Circuit Breaker Engine v1-basic.
 * Uses an injectable fake clock so every test runs deterministically with zero sleep.
 */
public class CircuitBreakerEngineTest {

    private AtomicLong fakeNow;
    private Clock fakeClock;

    @BeforeEach
    void setUp() {
        fakeNow = new AtomicLong(1_000L);
        fakeClock = fakeNow::get;
    }

    @Test
    void testStartsClosed() {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(3, 5_000L), fakeClock);
        assertEquals("CLOSED", cb.getStateName());
        assertEquals(0, cb.getConsecutiveFailureCount());
    }

    @Test
    void testConsecutiveFailuresBelowThresholdStayClosed() {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(3, 5_000L), fakeClock);

        for (int i = 0; i < 2; i++) {
            assertThrows(RuntimeException.class, () -> cb.execute(() -> {
                throw new RuntimeException("boom");
            }));
        }

        assertEquals("CLOSED", cb.getStateName());
        assertEquals(2, cb.getConsecutiveFailureCount());
    }

    @Test
    void testSuccessResetsFailureCount() throws Exception {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(3, 5_000L), fakeClock);

        assertThrows(RuntimeException.class, () -> cb.execute(() -> {
            throw new RuntimeException("fail-1");
        }));
        assertThrows(RuntimeException.class, () -> cb.execute(() -> {
            throw new RuntimeException("fail-2");
        }));
        assertEquals(2, cb.getConsecutiveFailureCount());

        assertEquals("ok", cb.execute(() -> "ok"));
        assertEquals("CLOSED", cb.getStateName());
        assertEquals(0, cb.getConsecutiveFailureCount());
    }

    @Test
    void testReachingThresholdOpensCircuit() {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(3, 5_000L), fakeClock);

        for (int i = 0; i < 3; i++) {
            assertThrows(RuntimeException.class, () -> cb.execute(() -> {
                throw new RuntimeException("downstream error");
            }));
        }

        assertEquals("OPEN", cb.getStateName());
    }

    @Test
    void testOpenRejectsFastWithException() {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L), fakeClock);
        tripCircuit(cb, 2);

        AtomicInteger invoked = new AtomicInteger(0);
        assertThrows(CircuitBreakerOpenException.class, () -> cb.execute(() -> {
            invoked.incrementAndGet();
            return "never";
        }));
        assertEquals(0, invoked.get(), "Underlying action must not execute when OPEN");
    }

    @Test
    void testOpenWithFallbackReturnsFallback() throws Exception {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L), fakeClock);
        tripCircuit(cb, 2);

        ExecutionWrapper wrapper = new ExecutionWrapper(cb);
        AtomicInteger invoked = new AtomicInteger(0);
        String result = wrapper.execute(
                () -> {
                    invoked.incrementAndGet();
                    return "primary";
                },
                cause -> "fallback:" + cause.getClass().getSimpleName()
        );

        assertEquals("fallback:CircuitBreakerOpenException", result);
        assertEquals(0, invoked.get());
    }

    @Test
    void testResetTimeoutMovesToHalfOpenUsingFakeClock() {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L), fakeClock);
        tripCircuit(cb, 2);
        assertEquals("OPEN", cb.getStateName());

        fakeNow.addAndGet(4_999L);
        assertEquals("OPEN", cb.getStateName());

        fakeNow.addAndGet(1L);
        assertEquals("HALF_OPEN", cb.getStateName());
    }

    @Test
    void testHalfOpenSuccessClosesCircuit() throws Exception {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L), fakeClock);
        tripCircuit(cb, 2);
        fakeNow.addAndGet(5_000L);

        assertEquals("recovered", cb.execute(() -> "recovered"));
        assertEquals("CLOSED", cb.getStateName());
        assertEquals(0, cb.getConsecutiveFailureCount());
    }

    @Test
    void testHalfOpenFailureReopensAndRestartsTimer() {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L), fakeClock);
        tripCircuit(cb, 2);

        // Advance to t=6000ms -> enters HALF_OPEN
        fakeNow.addAndGet(5_000L);
        assertThrows(RuntimeException.class, () -> cb.execute(() -> {
            throw new RuntimeException("still unhealthy");
        }));

        assertEquals("OPEN", cb.getStateName());

        // Timer restarted at t=6000ms: at t=10999ms must still be OPEN, at t=11000ms HALF_OPEN.
        fakeNow.addAndGet(4_999L);
        assertEquals("OPEN", cb.getStateName());

        fakeNow.addAndGet(1L);
        assertEquals("HALF_OPEN", cb.getStateName());
    }

    @Test
    void testLimitedPermittedCallsInHalfOpen() throws Exception {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L, 2), fakeClock);
        tripCircuit(cb, 2);
        fakeNow.addAndGet(5_000L);

        // Hold two in-flight probes in HALF_OPEN and verify a third is rejected immediately.
        CountDownLatch twoStarted = new CountDownLatch(2);
        CountDownLatch releaseProbes = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        try {
            Future<String> p1 = pool.submit(() -> cb.execute(() -> {
                twoStarted.countDown();
                releaseProbes.await(500, TimeUnit.MILLISECONDS);
                return "probe-1";
            }));
            Future<String> p2 = pool.submit(() -> cb.execute(() -> {
                twoStarted.countDown();
                releaseProbes.await(500, TimeUnit.MILLISECONDS);
                return "probe-2";
            }));

            assertTrue(twoStarted.await(500, TimeUnit.MILLISECONDS));
            assertThrows(CircuitBreakerOpenException.class, () -> cb.execute(() -> "probe-3"));

            releaseProbes.countDown();
            assertEquals("probe-1", p1.get(500, TimeUnit.MILLISECONDS));
            assertEquals("probe-2", p2.get(500, TimeUnit.MILLISECONDS));
            assertEquals("CLOSED", cb.getStateName());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void testRetriesHappenBeforeFailureIsRecorded() throws Exception {
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L), fakeClock);
        ExecutionWrapper wrapper = new ExecutionWrapper(cb, RetryStrategy.fixed(2));

        // Fails twice then succeeds on 3rd attempt: 0 failures recorded on the breaker.
        AtomicInteger attempts = new AtomicInteger(0);
        String result = wrapper.execute(() -> {
            if (attempts.incrementAndGet() < 3) {
                throw new RuntimeException("transient");
            }
            return "eventual-ok";
        });
        assertEquals("eventual-ok", result);
        assertEquals(3, attempts.get());
        assertEquals(0, cb.getConsecutiveFailureCount());
        assertEquals("CLOSED", cb.getStateName());

        // Exhausting all 3 attempts records exactly 1 failure (below threshold 2 -> still CLOSED).
        AtomicInteger failingAttempts = new AtomicInteger(0);
        assertThrows(RuntimeException.class, () -> wrapper.execute(() -> {
            failingAttempts.incrementAndGet();
            throw new RuntimeException("persistent");
        }));
        assertEquals(3, failingAttempts.get());
        assertEquals(1, cb.getConsecutiveFailureCount());
        assertEquals("CLOSED", cb.getStateName());
    }

    @Test
    void testConcurrentCallsFrom8ThreadsKeepCountsConsistent() throws Exception {
        int threads = 8;
        int failuresPerThread = 5;
        int totalFailures = threads * failuresPerThread;
        // Threshold higher than totalFailures so we verify zero lost updates across 8 threads.
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(totalFailures + 1, 5_000L), fakeClock);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    try {
                        startGate.await(500, TimeUnit.MILLISECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    for (int i = 0; i < failuresPerThread; i++) {
                        try {
                            cb.execute(() -> {
                                throw new RuntimeException("concurrent-fail");
                            });
                        } catch (Exception ignored) {
                            // Expected failure
                        }
                    }
                }));
            }

            startGate.countDown();
            for (Future<?> f : futures) {
                f.get(500, TimeUnit.MILLISECONDS);
            }

            assertEquals("CLOSED", cb.getStateName());
            assertEquals(totalFailures, cb.getConsecutiveFailureCount());

            // One more failure hits exact threshold and trips to OPEN.
            assertThrows(RuntimeException.class, () -> cb.execute(() -> {
                throw new RuntimeException("trip-fail");
            }));
            assertEquals("OPEN", cb.getStateName());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void testConcurrentHalfOpenAdmitsOnlyConfiguredPermits() throws Exception {
        int threads = 8;
        CircuitBreaker cb = new CircuitBreaker(new CircuitBreakerConfig(2, 5_000L, 1), fakeClock);
        tripCircuit(cb, 2);
        fakeNow.addAndGet(5_000L);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch probeInFlight = new CountDownLatch(1);
        CountDownLatch releaseProbe = new CountDownLatch(1);
        AtomicInteger admitted = new AtomicInteger(0);
        AtomicInteger rejected = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    try {
                        startGate.await(500, TimeUnit.MILLISECONDS);
                        cb.execute(() -> {
                            admitted.incrementAndGet();
                            probeInFlight.countDown();
                            releaseProbe.await(500, TimeUnit.MILLISECONDS);
                            return "ok";
                        });
                    } catch (CircuitBreakerOpenException e) {
                        rejected.incrementAndGet();
                    } catch (Exception e) {
                        fail("Unexpected exception: " + e);
                    }
                }));
            }

            startGate.countDown();
            assertTrue(probeInFlight.await(500, TimeUnit.MILLISECONDS));
            // Give the remaining 7 threads a moment to hit the breaker while probe holds the permit.
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(300);
            while (rejected.get() < threads - 1 && System.nanoTime() < deadline) {
                Thread.yield();
            }
            releaseProbe.countDown();

            for (Future<?> f : futures) {
                f.get(500, TimeUnit.MILLISECONDS);
            }

            assertEquals(1, admitted.get(), "Exactly one probe should be admitted in HALF_OPEN");
            assertEquals(threads - 1, rejected.get(), "All other concurrent threads must fail fast");
            assertEquals("CLOSED", cb.getStateName());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void testInvalidConfigRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CircuitBreakerConfig(0, 1_000L));
        assertThrows(IllegalArgumentException.class, () -> new CircuitBreakerConfig(1, 0L));
        assertThrows(IllegalArgumentException.class, () -> new CircuitBreakerConfig(1, 1_000L, 0));
        assertThrows(IllegalArgumentException.class, () -> RetryStrategy.fixed(-1));
    }

    private void tripCircuit(CircuitBreaker cb, int failures) {
        for (int i = 0; i < failures; i++) {
            assertThrows(RuntimeException.class, () -> cb.execute(() -> {
                throw new RuntimeException("trip");
            }));
        }
    }
}
