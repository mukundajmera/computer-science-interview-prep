import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-production RetryWithBackoff: attempt budget, final
 * RuntimeError, and the exponential delay schedule (with jitter disabled).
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
    public void exhaustsAttemptsAndRaisesRuntimeError() {
        RetryWithBackoff retry = new RetryWithBackoff(3, 1, 2.0, 5000, 0.0);
        AtomicInteger attempts = new AtomicInteger();
        Exception e = assertThrows(RuntimeException.class, () -> retry.execute(() -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("nope");
        }));
        assertTrue(e.getMessage().startsWith("All retries failed"), e.getMessage());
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
}
