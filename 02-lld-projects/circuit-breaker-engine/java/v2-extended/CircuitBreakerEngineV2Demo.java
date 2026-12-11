import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs the v2 pipeline end to end: retries with exponential backoff and capped
 * jitter inside the execution wrapper, an ordered fallback chain, and the rule
 * that a retry is never spent on an OPEN breaker.
 *
 * <p>Every wait is recorded instead of taken and the random source is fixed, so
 * the output is the same on every machine.
 */
public class CircuitBreakerEngineV2Demo {

    public static void main(String[] args) throws Exception {
        Clock clock = new FakeClock();
        // A retry counts as a call, so the flaky scenario needs a threshold above
        // its two transient failures or the breaker opens before the third attempt.
        CircuitBreakerConfig flakyConfig = new CircuitBreakerConfig(5, 1_000L);
        CircuitBreakerConfig openConfig = new CircuitBreakerConfig(2, 1_000L);
        BackoffPolicy backoff = new BackoffPolicy(100L, 400L, 0.5d, () -> 0.5d);

        List<Long> delays = new ArrayList<>();
        CircuitBreaker breaker = new CircuitBreaker(flakyConfig, clock);
        ExecutionWrapper wrapper = new ExecutionWrapper(breaker, backoff,
                Sleeper.recording(delays), 5);

        AtomicInteger calls = new AtomicInteger();
        Callable<String> flaky = () -> {
            int call = calls.incrementAndGet();
            if (call <= 2) {
                throw new IllegalStateException("transient failure " + call);
            }
            return "ok after " + call + " calls";
        };

        System.out.println("1. flaky action: " + wrapper.execute(flaky));
        System.out.println("   attempts=" + calls.get() + " delays=" + delays
                + " state=" + breaker.getStateName()
                + " consecutiveFailures=" + breaker.getConsecutiveFailureCount());

        delays.clear();
        AtomicInteger alwaysFails = new AtomicInteger();
        CircuitBreaker breaker2 = new CircuitBreaker(openConfig, clock);
        ExecutionWrapper wrapper2 = new ExecutionWrapper(breaker2, backoff,
                Sleeper.recording(delays), 5);
        Callable<String> down = () -> {
            alwaysFails.incrementAndGet();
            throw new IllegalStateException("downstream is down");
        };

        FallbackChain<String> chain = FallbackChain.<String>builder()
                .then("cache", cause -> "cached-value")
                .then("default", cause -> "static-default")
                .build();

        System.out.println("2. failing action with fallbacks: " + wrapper2.execute(down, chain));
        System.out.println("   attempts=" + alwaysFails.get() + " delays=" + delays
                + " state=" + breaker2.getStateName());
        System.out.println("3. retry rule: attempt 3 was never made because the breaker opened");

        FallbackChain<String> brokenChain = FallbackChain.<String>builder()
                .then("cache", cause -> {
                    throw new IllegalStateException("cache is down too");
                })
                .then("static", cause -> "static-default")
                .build();
        System.out.println("4. first fallback throws, second answers: "
                + wrapper2.execute(() -> "never runs", brokenChain));
        System.out.println("   chain names=" + brokenChain.getNames());
    }

    private static final class FakeClock implements Clock {
        private final AtomicLong now = new AtomicLong(0L);

        @Override
        public long currentTimeMillis() {
            return now.get();
        }
    }
}
