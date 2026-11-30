/**
 * Strategy invoked to produce a degraded response when the circuit breaker is
 * OPEN or when the protected action fails.
 *
 * @param <T> fallback result type
 */
@FunctionalInterface
public interface FallbackStrategy<T> {

    /**
     * Computes a fallback value for the given failure cause.
     *
     * <p>Time Complexity: depends on implementation (O(1) for constant/cached values)
     *
     * @param cause the exception that triggered fallback (either {@link CircuitBreakerOpenException}
     *              or the underlying action failure)
     * @return fallback value
     */
    T execute(Throwable cause);

    /**
     * Convenience factory returning a fixed fallback value regardless of cause.
     *
     * @param value constant value to return
     * @param <T>   result type
     * @return constant fallback strategy
     */
    static <T> FallbackStrategy<T> constant(T value) {
        return cause -> value;
    }
}
