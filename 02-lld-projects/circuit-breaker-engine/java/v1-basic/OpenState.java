/**
 * Tripped state that rejects calls immediately until {@code resetTimeoutMs}
 * elapses on the injected {@link Clock}.
 *
 * <p>Never blocks or sleeps. Once the timeout expires, a single atomic CAS
 * transitions the breaker to {@link HalfOpenState}.
 */
public class OpenState implements CircuitBreakerState {

    private final CircuitBreakerConfig config;
    private final Clock clock;
    private final long openedAtMillis;

    public OpenState(CircuitBreakerConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
        this.openedAtMillis = clock.currentTimeMillis();
    }

    /**
     * Checks whether the reset timeout has elapsed since entering OPEN.
     *
     * <p>Time Complexity: O(1)
     * <p>Space Complexity: O(1)
     *
     * @return true if elapsed time is at least {@code resetTimeoutMs}
     */
    public boolean isTimeoutExpired() {
        return clock.currentTimeMillis() - openedAtMillis >= config.getResetTimeoutMs();
    }

    public long getOpenedAtMillis() {
        return openedAtMillis;
    }

    /**
     * Fails fast before timeout expiry. Once expired, attempts an atomic
     * transition to {@link HalfOpenState} with the caller's permit pre-claimed.
     *
     * <p>Time Complexity: O(1)
     */
    @Override
    public boolean acquirePermission(CircuitBreaker context) {
        if (!isTimeoutExpired()) {
            return false;
        }
        HalfOpenState next = new HalfOpenState(config, clock, 1);
        return context.transitionTo(this, next);
    }

    @Override
    public void onSuccess(CircuitBreaker context) {
        // No-op: calls are not executed directly under OpenState.
    }

    @Override
    public void onError(Throwable error, CircuitBreaker context) {
        // No-op: calls are not executed directly under OpenState.
    }

    @Override
    public String getStateName() {
        return "OPEN";
    }
}
