/**
 * Immutable configuration for a {@link CircuitBreaker}.
 *
 * <p>Validates all thresholds and timeouts at construction time so states can
 * rely on positive bounds without repeated defensive checks on the hot path.
 */
public final class CircuitBreakerConfig {

    private final int failureThreshold;
    private final long resetTimeoutMs;
    private final int permittedCallsInHalfOpen;

    /**
     * Creates a configuration allowing one probe call in HALF-OPEN state.
     *
     * @param failureThreshold consecutive failures required to open the circuit (&gt;= 1)
     * @param resetTimeoutMs   milliseconds to wait in OPEN before moving to HALF-OPEN (&gt;= 1)
     * @throws IllegalArgumentException if any parameter is non-positive
     */
    public CircuitBreakerConfig(int failureThreshold, long resetTimeoutMs) {
        this(failureThreshold, resetTimeoutMs, 1);
    }

    /**
     * Creates a configuration with explicit HALF-OPEN call permit limit.
     *
     * <p>Time Complexity: O(1)
     * <p>Space Complexity: O(1)
     *
     * @param failureThreshold         consecutive failures required to open the circuit (&gt;= 1)
     * @param resetTimeoutMs           milliseconds to wait in OPEN before moving to HALF-OPEN (&gt;= 1)
     * @param permittedCallsInHalfOpen maximum concurrent probe calls allowed in HALF-OPEN (&gt;= 1)
     * @throws IllegalArgumentException if any parameter is non-positive
     */
    public CircuitBreakerConfig(int failureThreshold, long resetTimeoutMs, int permittedCallsInHalfOpen) {
        if (failureThreshold < 1) {
            throw new IllegalArgumentException("failureThreshold must be >= 1");
        }
        if (resetTimeoutMs < 1) {
            throw new IllegalArgumentException("resetTimeoutMs must be >= 1");
        }
        if (permittedCallsInHalfOpen < 1) {
            throw new IllegalArgumentException("permittedCallsInHalfOpen must be >= 1");
        }
        this.failureThreshold = failureThreshold;
        this.resetTimeoutMs = resetTimeoutMs;
        this.permittedCallsInHalfOpen = permittedCallsInHalfOpen;
    }

    public int getFailureThreshold() {
        return failureThreshold;
    }

    public long getResetTimeoutMs() {
        return resetTimeoutMs;
    }

    public int getPermittedCallsInHalfOpen() {
        return permittedCallsInHalfOpen;
    }
}
