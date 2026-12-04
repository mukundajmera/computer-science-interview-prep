import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v2-realistic CircuitBreaker: failure threshold, OPEN
 * short-circuiting, half-open probing, and recovery.
 */
public class CircuitBreakerV2Test {

    @Test
    public void failuresBelowThresholdStayClosed() {
        CircuitBreaker cb = new CircuitBreaker("svc", 3, 30000);
        AtomicInteger calls = new AtomicInteger();
        assertEquals("fb", cb.call(() -> { calls.incrementAndGet(); throw new RuntimeException("x"); }, () -> "fb"));
        assertEquals("fb", cb.call(() -> { calls.incrementAndGet(); throw new RuntimeException("x"); }, () -> "fb"));
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        assertEquals(2, calls.get()); // every call still reaches the action
    }

    @Test
    public void opensAtThresholdAndShortCircuits() {
        CircuitBreaker cb = new CircuitBreaker("svc", 3, 30000);
        AtomicInteger calls = new AtomicInteger();
        for (int i = 0; i < 3; i++) {
            assertEquals("fb", cb.call(() -> { calls.incrementAndGet(); throw new RuntimeException("x"); }, () -> "fb"));
        }
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        // OPEN: the action is never invoked, fallback is returned immediately.
        assertEquals("fb", cb.call(() -> { calls.incrementAndGet(); throw new RuntimeException("x"); }, () -> "fb"));
        assertEquals(3, calls.get());
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
    }

    @Test
    public void closedSuccessDoesNotResetFailureCount() {
        // Pinned as current behavior: the failure count is CUMULATIVE across
        // successes while CLOSED (only a HALF_OPEN success resets it). With
        // threshold 3: fail, succeed, fail, fail -> OPEN.
        CircuitBreaker cb = new CircuitBreaker("svc", 3, 30000);
        AtomicInteger calls = new AtomicInteger();
        assertEquals("fb", cb.call(() -> { calls.incrementAndGet(); throw new RuntimeException("x"); }, () -> "fb"));
        assertEquals("ok", cb.call(() -> "ok", () -> "fb"));
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        assertEquals("fb", cb.call(() -> { calls.incrementAndGet(); throw new RuntimeException("x"); }, () -> "fb"));
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        assertEquals("fb", cb.call(() -> { calls.incrementAndGet(); throw new RuntimeException("x"); }, () -> "fb"));
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        assertEquals(3, calls.get()); // every failing call still reached the action
    }

    @Test
    public void halfOpenAfterDurationThenRecoversOnSuccess() throws Exception {
        CircuitBreaker cb = new CircuitBreaker("svc", 2, 100);
        cb.call(() -> { throw new RuntimeException("x"); }, () -> "fb");
        cb.call(() -> { throw new RuntimeException("x"); }, () -> "fb");
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        Thread.sleep(150);
        // Next call goes through as HALF_OPEN and a success closes the circuit.
        assertEquals("live", cb.call(() -> "live", () -> "fb"));
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        // Failure count was reset: one new failure does not reopen.
        cb.call(() -> { throw new RuntimeException("x"); }, () -> "fb");
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
    }

    @Test
    public void halfOpenFailureReopens() throws Exception {
        CircuitBreaker cb = new CircuitBreaker("svc", 2, 100);
        cb.call(() -> { throw new RuntimeException("x"); }, () -> "fb");
        cb.call(() -> { throw new RuntimeException("x"); }, () -> "fb");
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        Thread.sleep(150);
        assertEquals("fb", cb.call(() -> { throw new RuntimeException("x"); }, () -> "fb"));
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        // And it short-circuits again until the next window.
        assertEquals("fb", cb.call(() -> "live", () -> "fb"));
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
    }
}
