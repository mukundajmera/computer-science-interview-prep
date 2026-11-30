import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Decorator that composes a {@link CircuitBreaker}, a {@link RetryStrategy},
 * and an optional {@link FallbackStrategy} into a single resilience pipeline.
 *
 * <p>Execution order:
 * <ol>
 *   <li>CircuitBreaker checks admission (fails fast if OPEN, skipping retries).</li>
 *   <li>RetryStrategy runs the action up to {@code 1 + maxRetries} times.</li>
 *   <li>Only if all retries fail does CircuitBreaker record a single failure.</li>
 *   <li>If CircuitBreaker rejects or the action fails, FallbackStrategy runs if configured.</li>
 * </ol>
 */
public class ExecutionWrapper {

    private final CircuitBreaker circuitBreaker;
    private final RetryStrategy retryStrategy;

    /**
     * Creates a wrapper with no retries.
     *
     * @param circuitBreaker circuit breaker context
     */
    public ExecutionWrapper(CircuitBreaker circuitBreaker) {
        this(circuitBreaker, RetryStrategy.none());
    }

    /**
     * Creates a wrapper combining a circuit breaker and retry strategy.
     *
     * <p>Time Complexity: O(1)
     * <p>Space Complexity: O(1)
     *
     * @param circuitBreaker circuit breaker context
     * @param retryStrategy  retry policy executed inside the circuit breaker
     */
    public ExecutionWrapper(CircuitBreaker circuitBreaker, RetryStrategy retryStrategy) {
        this.circuitBreaker = Objects.requireNonNull(circuitBreaker, "circuitBreaker must not be null");
        this.retryStrategy = Objects.requireNonNull(retryStrategy, "retryStrategy must not be null");
    }

    /**
     * Executes {@code action} with retry and circuit-breaker protection,
     * propagating exceptions if no fallback is supplied.
     *
     * <p>Time Complexity: O(attempts) overhead outside {@code action}
     * <p>Space Complexity: O(1)
     *
     * @param action callable to protect
     * @param <T>    result type
     * @return action result
     * @throws Exception {@link CircuitBreakerOpenException} or the underlying action exception
     */
    public <T> T execute(Callable<T> action) throws Exception {
        return execute(action, null);
    }

    /**
     * Executes {@code action} with retry, circuit-breaker protection, and an
     * optional fallback strategy.
     *
     * <p>Time Complexity: O(attempts) overhead outside {@code action}
     * <p>Space Complexity: O(1)
     *
     * @param action   callable to protect
     * @param fallback optional fallback invoked on rejection or failure (may be null)
     * @param <T>      result type
     * @return action result or fallback value
     * @throws Exception propagated when {@code fallback} is null
     */
    public <T> T execute(Callable<T> action, FallbackStrategy<T> fallback) throws Exception {
        Objects.requireNonNull(action, "action must not be null");
        try {
            return circuitBreaker.execute(() -> retryStrategy.execute(action));
        } catch (Exception e) {
            if (fallback != null) {
                return fallback.execute(e);
            }
            throw e;
        }
    }

    public CircuitBreaker getCircuitBreaker() {
        return circuitBreaker;
    }

    public RetryStrategy getRetryStrategy() {
        return retryStrategy;
    }
}
