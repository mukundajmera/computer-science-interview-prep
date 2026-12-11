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
 * Unit tests for Circuit Breaker Engine v2-extended: exponential backoff with
 * capped jitter, the rule that a retry is never spent on an OPEN breaker, and the
 * ordered fallback chain.
 *
 * <p>Every wait is recorded instead of taken and the random source is a constant,
 * so the whole class runs deterministically with zero sleep.
 */
public class CircuitBreakerEngineV2Test {

    private AtomicLong fakeNow;
    private Clock fakeClock;

    @BeforeEach
    void setUp() {
        fakeNow = new AtomicLong(1_000L);
        fakeClock = fakeNow::get;
    }

    private CircuitBreaker breaker(int failureThreshold) {
        return new CircuitBreaker(new CircuitBreakerConfig(failureThreshold, 5_000L), fakeClock);
    }

    @Test
    void testBackoffDoublesUntilTheCap() {
        BackoffPolicy policy = BackoffPolicy.of(100L, 400L);

        assertEquals(100L, policy.delayMillis(1));
        assertEquals(200L, policy.delayMillis(2));
        assertEquals(400L, policy.delayMillis(3));
        assertEquals(400L, policy.delayMillis(4), "the cap holds no matter how many retries");
        assertEquals(400L, policy.delayMillis(60));
    }

    @Test
    void testJitterStaysInsideTheConfiguredBand() {
        BackoffPolicy noJitter = new BackoffPolicy(100L, 400L, 0.0d, () -> 1.0d);
        BackoffPolicy fullJitter = new BackoffPolicy(100L, 400L, 0.5d, () -> 1.0d);
        BackoffPolicy halfRandom = new BackoffPolicy(100L, 400L, 0.5d, () -> 0.5d);

        assertEquals(100L, noJitter.delayMillis(1), "a zero ratio ignores the random source");
        assertEquals(150L, fullJitter.delayMillis(1));
        assertEquals(600L, fullJitter.delayMillis(3), "400 capped plus 50% jitter");
        assertEquals(125L, halfRandom.delayMillis(1));
        assertEquals(250L, halfRandom.delayMillis(2));
    }

    @Test
    void testRetriesStopWhenTheBreakerOpens() throws Exception {
        List<Long> delays = new ArrayList<>();
        CircuitBreaker circuitBreaker = breaker(2);
        ExecutionWrapper wrapper = new ExecutionWrapper(circuitBreaker,
                BackoffPolicy.of(100L, 400L), Sleeper.recording(delays), 5);
        AtomicInteger attempts = new AtomicInteger();

        Callable<String> alwaysFails = () -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("downstream is down");
        };

        assertThrows(CircuitBreakerOpenException.class, () -> wrapper.execute(alwaysFails));

        assertEquals(2, attempts.get(), "no attempt may be made once the breaker is OPEN");
        assertEquals(1, delays.size(), "only the wait before the second attempt was taken");
        assertEquals("OPEN", circuitBreaker.getStateName());
    }

    @Test
    void testSuccessfulRetryResetsTheFailureCount() throws Exception {
        List<Long> delays = new ArrayList<>();
        CircuitBreaker circuitBreaker = breaker(5);
        ExecutionWrapper wrapper = new ExecutionWrapper(circuitBreaker,
                BackoffPolicy.of(100L, 400L), Sleeper.recording(delays), 3);
        AtomicInteger attempts = new AtomicInteger();

        Callable<String> flaky = () -> {
            if (attempts.incrementAndGet() == 1) {
                throw new IllegalStateException("transient");
            }
            return "ok";
        };

        assertEquals("ok", wrapper.execute(flaky));
        assertEquals(2, attempts.get());
        assertEquals(Arrays.asList(100L), delays);
        assertEquals(0, circuitBreaker.getConsecutiveFailureCount());
        assertEquals("CLOSED", circuitBreaker.getStateName());
    }

    @Test
    void testFallbackChainTriesStepsInOrder() throws Exception {
        List<String> calls = new ArrayList<>();
        FallbackChain<String> chain = FallbackChain.<String>builder()
                .then("cache", cause -> {
                    calls.add("cache");
                    return "cached";
                })
                .then("default", cause -> {
                    calls.add("default");
                    return "default";
                })
                .build();
        ExecutionWrapper wrapper = new ExecutionWrapper(breaker(5), BackoffPolicy.of(100L, 400L),
                Sleeper.none(), 2);

        String result = wrapper.execute(() -> {
            throw new IllegalStateException("boom");
        }, chain);

        assertEquals("cached", result);
        assertEquals(Arrays.asList("cache"), calls, "the first answer wins, the rest are not tried");
    }

    @Test
    void testFallbackChainSkipsAStepThatThrows() throws Exception {
        FallbackChain<String> chain = FallbackChain.<String>builder()
                .then("cache", cause -> {
                    throw new IllegalStateException("cache is down too");
                })
                .then("static", cause -> "static-default")
                .build();
        ExecutionWrapper wrapper = new ExecutionWrapper(breaker(5), BackoffPolicy.of(100L, 400L),
                Sleeper.none(), 1);

        assertEquals("static-default", wrapper.execute(() -> {
            throw new IllegalStateException("boom");
        }, chain));
    }

    @Test
    void testFallbackChainReportsWhatItTried() {
        FallbackChain<String> chain = FallbackChain.<String>builder()
                .then("cache", cause -> {
                    throw new IllegalStateException("cache down");
                })
                .then("static", cause -> {
                    throw new IllegalStateException("static down");
                })
                .build();

        FallbackExhaustedException error = assertThrows(FallbackExhaustedException.class,
                () -> chain.execute(new IllegalStateException("original")));

        assertEquals(Arrays.asList("cache", "static"), error.getAttempted());
        assertEquals(2, error.getFallbackFailures().size());
        assertEquals("original", error.getCause().getMessage());
    }

    @Test
    void testEmptyFallbackChainIsExhaustedImmediately() {
        assertThrows(FallbackExhaustedException.class,
                () -> FallbackChain.<String>empty().execute(new IllegalStateException("x")));
    }

    @Test
    void testBackoffAndWrapperRejectBadArguments() {
        assertThrows(IllegalArgumentException.class, () -> new BackoffPolicy(0L, 100L, 0.0d, () -> 0.0d));
        assertThrows(IllegalArgumentException.class, () -> new BackoffPolicy(200L, 100L, 0.0d, () -> 0.0d));
        assertThrows(IllegalArgumentException.class, () -> new BackoffPolicy(100L, 200L, 1.5d, () -> 0.0d));
        assertThrows(IllegalArgumentException.class, () -> new BackoffPolicy(100L, 200L, 0.0d, null));
        assertThrows(IllegalArgumentException.class, () -> BackoffPolicy.of(100L, 200L).delayMillis(0));
        assertThrows(IllegalArgumentException.class, () -> new ExecutionWrapper(breaker(1),
                BackoffPolicy.of(100L, 200L), Sleeper.none(), 0));
        assertThrows(IllegalArgumentException.class,
                () -> FallbackChain.<String>builder().then(" ", cause -> "x"));
    }
}
