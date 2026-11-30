import java.util.concurrent.atomic.AtomicInteger;

/**
 * Normal operating state where all calls are permitted and consecutive
 * failures are counted atomically.
 *
 * <p>A single success resets the consecutive failure counter to zero. Reaching
 * {@code failureThreshold} triggers a single atomic CAS transition to
 * {@link OpenState}.
 */
public class ClosedState implements CircuitBreakerState {

    private final CircuitBreakerConfig config;
    private final Clock clock;
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);

    public ClosedState(CircuitBreakerConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    /**
     * Always admits calls while CLOSED.
     *
     * <p>Time Complexity: O(1)
     * <p>Space Complexity: O(1)
     */
    @Override
    public boolean acquirePermission(CircuitBreaker context) {
        return true;
    }

    /**
     * Resets the consecutive failure streak to zero.
     *
     * <p>Time Complexity: O(1)
     */
    @Override
    public void onSuccess(CircuitBreaker context) {
        consecutiveFailures.set(0);
    }

    /**
     * Atomically increments consecutive failures and trips the breaker once
     * the threshold is reached.
     *
     * <p>Time Complexity: O(1)
     */
    @Override
    public void onError(Throwable error, CircuitBreaker context) {
        int current = consecutiveFailures.incrementAndGet();
        if (current >= config.getFailureThreshold()) {
            context.transitionTo(this, new OpenState(config, clock));
        }
    }

    public int getConsecutiveFailureCount() {
        return consecutiveFailures.get();
    }

    @Override
    public String getStateName() {
        return "CLOSED";
    }
}
