import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

// Tests for the circuit-breaker v3-optimized track (slow-call rate, immutable state snapshots).
public class CircuitBreakerV3Test {

    private static CircuitBreaker make(AtomicLong clock, int failRate, int slowRate, long slowMs, int permits) {
        return new CircuitBreaker(new CircuitBreakerConfig(failRate, 4, 1000, permits, slowRate, slowMs), clock::get);
    }

    private static void failTimes(CircuitBreaker cb, int n) {
        for (int i = 0; i < n; i++) {
            try { cb.execute(() -> { throw new RuntimeException("Fail"); }); } catch (Exception e) { }
        }
    }

    @Test
    public void testSlowCallOpensBreakerWithoutFailures() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 100, 50, 500, 2);
        assertEquals("slow", cb.execute(() -> { t.addAndGet(600); return "slow"; }));
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
    }

    @Test
    public void testFastCallsStayClosed() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 100, 50, 500, 2);
        for (int i = 0; i < 5; i++) {
            cb.execute(() -> { t.addAndGet(100); return "fast"; });
        }
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
    }

    @Test
    public void testCallExactlyAtThresholdIsNotSlow() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 100, 50, 500, 2);
        cb.execute(() -> { t.addAndGet(500); return "edge"; });
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
    }

    @Test
    public void testSlowRateIsMeasuredOverAllCalls() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 100, 50, 500, 2);
        for (int i = 0; i < 3; i++) {
            cb.execute(() -> "fast");
        }
        cb.execute(() -> { t.addAndGet(600); return "slow"; });
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
        cb.execute(() -> { t.addAndGet(600); return "slow"; });
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
        cb.execute(() -> { t.addAndGet(600); return "slow"; });
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
    }

    @Test
    public void testFailuresOpenAndRejectWithoutCalling() {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 50, 100, 1000, 2);
        failTimes(cb, 4);
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
        AtomicInteger called = new AtomicInteger();
        assertThrows(CircuitBreakerOpenException.class, () -> cb.execute(() -> { called.incrementAndGet(); return "x"; }));
        assertEquals(0, called.get());
    }

    @Test
    public void testFallbackRunsWhenOpen() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 50, 100, 1000, 2);
        failTimes(cb, 4);
        assertEquals("fb", cb.execute(() -> "x", e -> "fb"));
    }

    @Test
    public void testHalfOpenSuccessCloses() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 50, 100, 1000, 2);
        failTimes(cb, 4);
        t.addAndGet(1000);
        assertEquals("probe", cb.execute(() -> "probe"));
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
    }

    @Test
    public void testHalfOpenFailureReopensAndWaitRestarts() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 50, 100, 1000, 2);
        failTimes(cb, 4);
        t.addAndGet(1000);
        failTimes(cb, 1);
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
        t.addAndGet(999);
        assertThrows(CircuitBreakerOpenException.class, () -> cb.execute(() -> "x"));
        t.addAndGet(1);
        assertEquals("x", cb.execute(() -> "x"));
    }

    @Test
    public void testHalfOpenPermitsAreLimited() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 50, 100, 1000, 2);
        failTimes(cb, 4);
        t.addAndGet(1000);
        // The first probe is a nested call, so the breaker is still HALF_OPEN while it runs.
        AtomicInteger rejected = new AtomicInteger();
        cb.execute(() -> {
            try {
                cb.execute(() -> {
                    try { cb.execute(() -> "third"); } catch (CircuitBreakerOpenException e) { rejected.incrementAndGet(); } catch (Exception e) { }
                    return "second";
                });
            } catch (Exception e) { }
            return "first";
        });
        assertEquals(1, rejected.get());
    }

    @Test
    public void testSlowCallDuringHalfOpenStillClosesOnSuccess() throws Exception {
        // Pinned as current behavior: slow calls are only counted while CLOSED, so a slow half-open probe closes the breaker.
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 50, 50, 500, 2);
        failTimes(cb, 4);
        t.addAndGet(1000);
        cb.execute(() -> { t.addAndGet(5000); return "slow probe"; });
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
    }
}
