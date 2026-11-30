/**
 * State pattern contract for {@link CircuitBreaker}.
 *
 * <p>Each concrete state encapsulates its own admission policy and result
 * handling so the context never branches on state enums.
 */
public interface CircuitBreakerState {

    /**
     * Attempts to acquire permission to execute a call in this state.
     *
     * <p>Time Complexity: O(1)
     * <p>Space Complexity: O(1)
     *
     * @param context the owning circuit breaker
     * @return true if the call is permitted to proceed, false to fail fast
     */
    boolean acquirePermission(CircuitBreaker context);

    /**
     * Records a successful execution that was admitted by this state.
     *
     * @param context the owning circuit breaker
     */
    void onSuccess(CircuitBreaker context);

    /**
     * Records a failed execution that was admitted by this state.
     *
     * @param error   the exception thrown by the protected action
     * @param context the owning circuit breaker
     */
    void onError(Throwable error, CircuitBreaker context);

    /**
     * Returns the canonical state label: {@code CLOSED}, {@code OPEN}, or {@code HALF_OPEN}.
     *
     * @return state name
     */
    String getStateName();
}
