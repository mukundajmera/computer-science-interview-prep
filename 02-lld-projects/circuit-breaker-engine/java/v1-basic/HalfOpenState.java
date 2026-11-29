import java.util.concurrent.atomic.AtomicInteger;

/**
 * Recovery probe state that admits at most {@code permittedCallsInHalfOpen}
 * concurrent test calls using an atomic permit counter.
 *
 * <p>Prevents thundering-herd probe storms after {@link OpenState} expires.
 * A probe success transitions back to {@link ClosedState}; a probe failure
 * immediately reopens the breaker and restarts the reset timer.
 */
public class HalfOpenState implements CircuitBreakerState {

    private final CircuitBreakerConfig config;
    private final Clock clock;
    private final AtomicInteger remainingPermits;

    /**
     * Creates a HALF-OPEN state with all configured permits available.
     *
     * @param config circuit breaker configuration
     * @param clock  injectable clock
     */
    public HalfOpenState(CircuitBreakerConfig config, Clock clock) {
        this(config, clock, 0);
    }

    /**
     * Creates a HALF-OPEN state with {@code initialPermitsConsumed} already
     * reserved (used when a thread atomically transitions from OPEN and claims
     * the first probe slot in one step).
     *
     * @param config                 circuit breaker configuration
     * @param clock                  injectable clock
     * @param initialPermitsConsumed permits already claimed (0 to permittedCallsInHalfOpen)
     */
    public HalfOpenState(CircuitBreakerConfig config, Clock clock, int initialPermitsConsumed) {
        this.config = config;
        this.clock = clock;
        int initialRemaining = Math.max(0, config.getPermittedCallsInHalfOpen() - initialPermitsConsumed);
        this.remainingPermits = new AtomicInteger(initialRemaining);
    }

    /**
     * Atomically decrements remaining permits if at least one permit is available.
     *
     * <p>Time Complexity: O(1) amortized lock-free CAS
     * <p>Space Complexity: O(1)
     */
    @Override
    public boolean acquirePermission(CircuitBreaker context) {
        while (true) {
            int current = remainingPermits.get();
            if (current <= 0) {
                return false;
            }
            if (remainingPermits.compareAndSet(current, current - 1)) {
                return true;
            }
        }
    }

    /**
     * Probe succeeded: atomically close the circuit and reset failure tracking.
     *
     * <p>Time Complexity: O(1)
     */
    @Override
    public void onSuccess(CircuitBreaker context) {
        context.transitionTo(this, new ClosedState(config, clock));
    }

    /**
     * Probe failed: atomically reopen the circuit and restart the reset timer.
     *
     * <p>Time Complexity: O(1)
     */
    @Override
    public void onError(Throwable error, CircuitBreaker context) {
        context.transitionTo(this, new OpenState(config, clock));
    }

    public int getRemainingPermits() {
        return remainingPermits.get();
    }

    @Override
    public String getStateName() {
        return "HALF_OPEN";
    }
}
