import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-production RetryWithBackoff: attempt budget, the final
 * RuntimeException, and the exponential delay schedule (with jitter disabled).
 */
public class RetryWithBackoffV3Test {

    @Test
    public void succeedsAfterTransientFailures() throws Exception {
        RetryWithBackoff retry = new RetryWithBackoff(3, 1, 2.0, 5000, 0.0);
        AtomicInteger attempts = new AtomicInteger();
        String result = retry.execute(() -> {
            if (attempts.incrementAndGet() < 3) {
                throw new RuntimeException("transient");
            }
            return "ok";
        });
        assertEquals("ok", result);
        assertEquals(3, attempts.get());
    }

    @Test
    public void exhaustsAttemptsAndRaisesRuntimeException() {
        RetryWithBackoff retry = new RetryWithBackoff(3, 1, 2.0, 5000, 0.0);
        AtomicInteger attempts = new AtomicInteger();
        Exception e = assertThrows(RuntimeException.class, () -> retry.execute(() -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("nope");
        }));
        assertTrue(e.getMessage().startsWith("All retries failed"), e.getMessage());
        assertNotNull(e.getCause());
        assertEquals("nope", e.getCause().getMessage());
        assertEquals(3, attempts.get());
    }

    @Test
    public void maxRetriesOneMeansSingleAttempt() {
        RetryWithBackoff retry = new RetryWithBackoff(1, 1, 2.0, 5000, 0.0);
        AtomicInteger attempts = new AtomicInteger();
        assertThrows(RuntimeException.class, () -> retry.execute(() -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("nope");
        }));
        assertEquals(1, attempts.get());
    }

    @Test
    public void exponentialScheduleSleepsBetweenAttemptsOnly() {
        // jitter 0 makes the schedule deterministic. The implementation
        // prints "Waiting Nms before retry" for each inter-attempt sleep;
        // capturing stdout pins the exact schedule without wall-clock
        // assertions: 10ms, then 40ms capped to 25ms, then 160ms capped to
        // 25ms, and nothing after the final attempt.
        RetryWithBackoff retry = new RetryWithBackoff(4, 10, 4.0, 25, 0.0);
        java.io.PrintStream original = System.out;
        java.io.ByteArrayOutputStream captured = new java.io.ByteArrayOutputStream();
        System.setOut(new java.io.PrintStream(captured));
        try {
            assertThrows(RuntimeException.class, () -> retry.execute(() -> {
                throw new IllegalStateException("nope");
            }));
        } finally {
            System.setOut(original);
        }
        java.util.List<Long> waits = new java.util.ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("Waiting (\\d+)ms before retry")
                .matcher(captured.toString());
        while (m.find()) {
            waits.add(Long.parseLong(m.group(1)));
        }
        assertEquals(java.util.Arrays.asList(10L, 25L, 25L), waits,
                "backoff schedule should be 10, then 40 and 160 each capped to 25");
    }

    @Test
    public void jitterStaysBetweenPlainDelayAndCap() {
        // Bounded property pin: jitter_factor 1.0 with a flat 10ms delay
        // (multiplier 1.0 keeps the delay at 10) and cap 12ms. Each wait is
        // delay + floor(delay * 1.0 * random), capped at 12, so it must land
        // in [10, 12]. A no-jitter build pins every wait to exactly 10, and
        // applying the cap before adding jitter can push a wait above 12.
        RetryWithBackoff retry = new RetryWithBackoff(8, 10, 1.0, 12, 1.0);
        java.io.PrintStream original = System.out;
        java.io.ByteArrayOutputStream captured = new java.io.ByteArrayOutputStream();
        System.setOut(new java.io.PrintStream(captured));
        try {
            assertThrows(RuntimeException.class, () -> retry.execute(() -> {
                throw new IllegalStateException("nope");
            }));
        } finally {
            System.setOut(original);
        }
        java.util.List<Long> waits = new java.util.ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("Waiting (\\d+)ms before retry")
                .matcher(captured.toString());
        while (m.find()) {
            waits.add(Long.parseLong(m.group(1)));
        }
        assertEquals(7, waits.size(), "one wait per inter-attempt gap");
        boolean sawWaitAbovePlainDelay = false;
        for (long w : waits) {
            assertTrue(w >= 10 && w <= 12, "wait " + w + "ms outside [10, 12]");
            if (w > 10) {
                sawWaitAbovePlainDelay = true;
            }
        }
        assertTrue(sawWaitAbovePlainDelay,
                "jitter should lift at least one wait above the plain 10ms delay");
    }
}
