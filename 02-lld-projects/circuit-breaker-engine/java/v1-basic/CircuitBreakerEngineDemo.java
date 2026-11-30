import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runnable demonstration of the Circuit Breaker Engine v1-basic lifecycle:
 * CLOSED -&gt; OPEN (with fast-fail &amp; fallback) -&gt; HALF_OPEN -&gt; CLOSED,
 * plus retry-before-failure-recording using a deterministic fake clock.
 */
public class CircuitBreakerEngineDemo {

    public static void main(String[] args) throws Exception {
        AtomicLong nowMillis = new AtomicLong(1000L);
        Clock fakeClock = nowMillis::get;

        CircuitBreakerConfig config = new CircuitBreakerConfig(3, 5000L, 1);
        CircuitBreaker breaker = new CircuitBreaker(config, fakeClock);
        ExecutionWrapper wrapper = new ExecutionWrapper(breaker, RetryStrategy.fixed(1));
        FallbackStrategy<String> fallback = cause -> "FALLBACK:" + cause.getClass().getSimpleName();

        System.out.println("=== Circuit Breaker Engine v1-basic Demo ===");
        System.out.println("Initial state: " + breaker.getStateName());

        // 1. Transient failure recovered by retry counts as success (0 failures recorded).
        AtomicInteger flakyAttempts = new AtomicInteger(0);
        String retryResult = wrapper.execute(() -> {
            if (flakyAttempts.incrementAndGet() == 1) {
                throw new RuntimeException("transient glitch");
            }
            return "OK_AFTER_RETRY";
        });
        System.out.println("Retry call result: " + retryResult
                + " | state=" + breaker.getStateName()
                + " | failures=" + breaker.getConsecutiveFailureCount());

        // 2. Three consecutive failures trip the circuit to OPEN.
        for (int i = 1; i <= 3; i++) {
            try {
                breaker.execute(() -> {
                    throw new RuntimeException("downstream 503");
                });
            } catch (RuntimeException e) {
                System.out.println("Failure " + i + ": state=" + breaker.getStateName()
                        + " | failures=" + breaker.getConsecutiveFailureCount());
            }
        }

        // 3. OPEN state fails fast without invoking downstream, and fallback handles rejection.
        String degraded = wrapper.execute(() -> "SHOULD_NOT_RUN", fallback);
        System.out.println("OPEN with fallback: " + degraded + " | state=" + breaker.getStateName());

        // 4. Advance clock past resetTimeoutMs -> HALF_OPEN -> probe succeeds -> CLOSED.
        nowMillis.addAndGet(5000L);
        System.out.println("After 5000ms timeout: state=" + breaker.getStateName());

        String recovered = breaker.execute(() -> "RECOVERED");
        System.out.println("HALF_OPEN probe result: " + recovered + " | state=" + breaker.getStateName());
    }
}
