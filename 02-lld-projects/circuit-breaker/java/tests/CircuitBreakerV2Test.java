import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

// Tests for the circuit-breaker v2-extended track (sliding window, half-open permits, generations).
public class CircuitBreakerV2Test {

    private static CircuitBreaker make(AtomicLong clock, int window, int threshold, int permits) {
        return new CircuitBreaker(new CircuitBreakerConfig(threshold, window, 1000, permits, 50, 1000), clock::get);
    }

    private static void failTimes(CircuitBreaker cb, int n) {
        for (int i = 0; i < n; i++) {
            try { cb.execute(() -> { throw new RuntimeException("Fail"); }); } catch (Exception e) { }
        }
    }


    @Test
    public void testMonotonicStateTransitionsAndHalfOpenProbes() throws Exception {
        AtomicLong virtualTime = new AtomicLong(1000000L);
        CircuitBreakerConfig config = new CircuitBreakerConfig(50, 4, 1000, 2, 50, 1000);
        CircuitBreaker cb = new CircuitBreaker(config, virtualTime::get);
        
        Callable<String> failCall = () -> { throw new RuntimeException("Fail"); };
        
        try { cb.execute(failCall); } catch (Exception e) {}
        try { cb.execute(failCall); } catch (Exception e) {}
        try { cb.execute(failCall); } catch (Exception e) {}
        try { cb.execute(failCall); } catch (Exception e) {}
        
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
        
        // Elapse enough time for OPEN -> HALF_OPEN
        virtualTime.addAndGet(1100);
        
        AtomicInteger executedInHalfOpen = new AtomicInteger(0);
        AtomicInteger rejectedByHalfOpen = new AtomicInteger(0);
        
        Callable<String> slowFailCall = () -> { 
            executedInHalfOpen.incrementAndGet();
            Thread.sleep(500); 
            throw new RuntimeException("Fail"); 
        };
        
        ExecutorService executor = Executors.newFixedThreadPool(8);
        CountDownLatch latch = new CountDownLatch(8);
        
        for (int i = 0; i < 8; i++) {
            executor.submit(() -> {
                try {
                    cb.execute(slowFailCall);
                } catch (CircuitBreakerOpenException e) {
                    rejectedByHalfOpen.incrementAndGet();
                } catch (Exception e) {
                    // Ignore expected exception from the call itself
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        executor.shutdown();
        
        // Exact half_open calls enforcement
        assertEquals(2, executedInHalfOpen.get());
        assertEquals(6, rejectedByHalfOpen.get());
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
    }

    @Test
    public void testStaleClosedCallbackDoesNotAffectOpenState() throws Exception {
        AtomicLong virtualTime = new AtomicLong(1000000L);
        CircuitBreakerConfig config = new CircuitBreakerConfig(50, 4, 1000, 2, 50, 1000);
        CircuitBreaker cb = new CircuitBreaker(config, virtualTime::get);
        
        CountDownLatch slowCallStarted = new CountDownLatch(1);
        CountDownLatch slowCallFinished = new CountDownLatch(1);
        CountDownLatch fastFailuresFinished = new CountDownLatch(1);
        
        Thread slowThread = new Thread(() -> {
            try {
                cb.execute(() -> {
                    slowCallStarted.countDown();
                    fastFailuresFinished.await(); // wait for state to turn OPEN
                    return "Slow Success";
                });
            } catch (Exception e) { }
            slowCallFinished.countDown();
        });
        
        slowThread.start();
        slowCallStarted.await(); // Call has read gen 0 and is executing
        
        Callable<String> failCall = () -> { throw new RuntimeException("Fail"); };
        // Breach threshold to OPEN state
        try { cb.execute(failCall); } catch (Exception e) {}
        try { cb.execute(failCall); } catch (Exception e) {}
        try { cb.execute(failCall); } catch (Exception e) {}
        try { cb.execute(failCall); } catch (Exception e) {}
        
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
        
        fastFailuresFinished.countDown(); // Let the slow success finish
        slowCallFinished.await();
        
        // The slow success shouldn't transition us to CLOSED or evaluate state for Gen 1,
        // because its call generation was 0.
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
    }

    @Test
    public void testSuccessesKeepBreakerClosed() throws Exception {
        CircuitBreaker cb = make(new AtomicLong(1000000L), 4, 50, 2);
        for (int i = 0; i < 10; i++) {
            assertEquals("ok", cb.execute(() -> "ok"));
        }
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
    }

    @Test
    public void testOpenBreakerRejectsWithoutCallingTheFunction() {
        CircuitBreaker cb = make(new AtomicLong(1000000L), 4, 50, 2);
        failTimes(cb, 4);
        AtomicInteger called = new AtomicInteger();
        assertThrows(CircuitBreakerOpenException.class, () -> cb.execute(() -> { called.incrementAndGet(); return "x"; }));
        assertEquals(0, called.get());
    }

    @Test
    public void testFallbackRunsForFailureAndForOpenRejection() throws Exception {
        CircuitBreaker cb = make(new AtomicLong(1000000L), 4, 50, 2);
        Fallback<String> fb = e -> e.getClass().getSimpleName();
        assertEquals("RuntimeException", cb.execute(() -> { throw new RuntimeException("Fail"); }, fb));
        failTimes(cb, 3);
        assertEquals("CircuitBreakerOpenException", cb.execute(() -> "never", fb));
    }

    @Test
    public void testWaitBoundaryIsInclusive() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 4, 50, 2);
        failTimes(cb, 4);
        t.addAndGet(999);
        assertThrows(CircuitBreakerOpenException.class, () -> cb.execute(() -> "x"));
        t.addAndGet(1);
        assertEquals("x", cb.execute(() -> "x"));
    }

    @Test
    public void testHalfOpenSuccessClosesAndFailureReopens() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 4, 50, 2);
        failTimes(cb, 4);
        t.addAndGet(1000);
        assertEquals("probe", cb.execute(() -> "probe"));
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
        failTimes(cb, 4);
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
        t.addAndGet(1000);
        failTimes(cb, 1);
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
        assertThrows(CircuitBreakerOpenException.class, () -> cb.execute(() -> "x"));
    }

    @Test
    public void testHalfOpenPermitLimitIsSequentialToo() throws Exception {
        // With one permit, a probe that fails flips the breaker straight back to OPEN.
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 4, 50, 1);
        failTimes(cb, 4);
        t.addAndGet(1000);
        failTimes(cb, 1);
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
    }

    @Test
    public void testFirstFailureOpensWithNoMinimumCalls() {
        // Pinned as current behavior: one failure is a 100 percent failure rate.
        CircuitBreaker cb = make(new AtomicLong(1000000L), 4, 50, 2);
        failTimes(cb, 1);
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
    }

    @Test
    public void testSlowCallDurationIsIgnoredInV2() throws Exception {
        // Pinned as current behavior: v2 accepts the slow-call arguments but never uses them.
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 4, 100, 2);
        for (int i = 0; i < 5; i++) {
            cb.execute(() -> { t.addAndGet(5000); return "slow"; });
        }
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
    }

    @Test
    public void testFailuresOutsideTheWindowAreForgotten() throws Exception {
        AtomicLong t = new AtomicLong(1000000L);
        CircuitBreaker cb = make(t, 4, 60, 2);
        cb.execute(() -> "ok");
        cb.execute(() -> "ok");
        failTimes(cb, 1);
        // 1 of 3 = 33 percent, still closed
        assertEquals(CircuitBreakerState.CLOSED, cb.getState());
        t.addAndGet(10000);
        failTimes(cb, 1);
        // old buckets have expired, so this failure is 1 of 1
        assertEquals(CircuitBreakerState.OPEN, cb.getState());
    }
}
