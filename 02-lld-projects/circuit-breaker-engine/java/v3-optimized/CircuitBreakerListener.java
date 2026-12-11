/**
 * Receives state changes from one or more named breakers.
 *
 * <p>A breaker that only exposes {@code getStateName()} makes every observer
 * poll, and a poll can miss a state that opened and closed again between two
 * reads. A listener is told about the transition itself, which is what a metrics
 * counter, a log line or an alert needs.
 *
 * <p>Callbacks run on the thread that caused the transition, inside the breaker's
 * transition path. An implementation must therefore be quick and must not call
 * back into the same breaker; a listener that blocks slows every caller that
 * trips the breaker.
 */
@FunctionalInterface
public interface CircuitBreakerListener {

    /**
     * Called after a breaker moves from one state to another.
     *
     * @param breakerName the registry name of the breaker
     * @param fromState   state name before the transition
     * @param toState     state name after the transition
     */
    void onStateChange(String breakerName, String fromState, String toState);

    /** @return a listener that ignores every event */
    static CircuitBreakerListener noop() {
        return (name, from, to) -> {
        };
    }
}
