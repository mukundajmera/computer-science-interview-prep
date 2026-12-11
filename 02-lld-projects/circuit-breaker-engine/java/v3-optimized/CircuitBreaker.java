import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

/**
 * State-pattern context and lock-free proxy that protects downstream calls.
 *
 * <p>Uses {@link AtomicReference} compare-and-set transitions so state changes
 * happen at most once under contention without serializing downstream I/O.
 *
 * <p>v3 adds a name and a {@link CircuitBreakerListener}: every transition the
 * breaker performs, including the lazy OPEN to HALF-OPEN promotion, is reported
 * to the listener once, on the thread that caused it.
 */
public class CircuitBreaker {

    private final CircuitBreakerConfig config;
    private final Clock clock;
    private final AtomicReference<CircuitBreakerState> stateRef;
    private final String name;
    private final CircuitBreakerListener listener;

    /**
     * Creates a circuit breaker using the system wall clock.
     *
     * @param config immutable circuit breaker configuration
     */
    public CircuitBreaker(CircuitBreakerConfig config) {
        this(config, Clock.system());
    }

    /** Creates a named breaker that reports transitions to {@code listener}. */
    public CircuitBreaker(CircuitBreakerConfig config, Clock clock, String name,
                          CircuitBreakerListener listener) {
        this.config = Objects.requireNonNull(config, "config must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.stateRef = new AtomicReference<>(new ClosedState(config, clock));
        this.name = name != null ? name : "default";
        this.listener = listener != null ? listener : CircuitBreakerListener.noop();
    }

    /**
     * Creates a circuit breaker with an injectable {@link Clock}.
     *
     * <p>Time Complexity: O(1)
     * <p>Space Complexity: O(1)
     *
     * @param config immutable circuit breaker configuration
     * @param clock  time source for reset timeout evaluation
     */
    public CircuitBreaker(CircuitBreakerConfig config, Clock clock) {
        this(config, clock, "default", CircuitBreakerListener.noop());
    }

    /**
     * Executes {@code action} if the current state permits it, recording the
     * outcome on the exact state instance that admitted the call.
     *
     * <p>Time Complexity: O(1) overhead outside {@code action}
     * <p>Space Complexity: O(1)
     *
     * @param action protected callable
     * @param <T>    result type
     * @return action result
     * @throws CircuitBreakerOpenException if the breaker is OPEN or HALF-OPEN permits are exhausted
     * @throws Exception                   the original exception thrown by {@code action}
     */
    public <T> T execute(Callable<T> action) throws Exception {
        Objects.requireNonNull(action, "action must not be null");
        CircuitBreakerState acquiredState = acquireStateForExecution();
        if (acquiredState == null) {
            throw new CircuitBreakerOpenException(
                    "Circuit breaker is " + getStateName() + " and rejecting calls");
        }

        try {
            T result = action.call();
            acquiredState.onSuccess(this);
            return result;
        } catch (Exception e) {
            acquiredState.onError(e, this);
            throw e;
        }
    }

    /**
     * Atomically transitions from {@code expectedCurrentState} to {@code newState}.
     *
     * <p>Time Complexity: O(1)
     *
     * @param expectedCurrentState state instance expected to be active
     * @param newState             replacement state instance
     * @return true if this call performed the transition
     */
    public boolean transitionTo(CircuitBreakerState expectedCurrentState, CircuitBreakerState newState) {
        boolean moved = stateRef.compareAndSet(expectedCurrentState, newState);
        if (moved) {
            notifyTransition(expectedCurrentState.getStateName(), newState.getStateName());
        }
        return moved;
    }

    private void notifyTransition(String fromState, String toState) {
        try {
            listener.onStateChange(name, fromState, toState);
        } catch (RuntimeException listenerFailure) {
            // A broken observer must not break the call path it is observing.
        }
    }

    /** @return the registry name of this breaker */
    public String getName() {
        return name;
    }

    /**
     * Returns the active state, lazily promoting an expired {@link OpenState}
     * to {@link HalfOpenState} via atomic CAS without consuming a probe permit.
     *
     * <p>Time Complexity: O(1)
     *
     * @return current state object
     */
    public CircuitBreakerState getState() {
        CircuitBreakerState current = stateRef.get();
        if (current instanceof OpenState && ((OpenState) current).isTimeoutExpired()) {
            HalfOpenState halfOpen = new HalfOpenState(config, clock, 0);
            if (stateRef.compareAndSet(current, halfOpen)) {
                notifyTransition(current.getStateName(), halfOpen.getStateName());
                return halfOpen;
            }
            return stateRef.get();
        }
        return current;
    }

    public String getStateName() {
        return getState().getStateName();
    }

    /**
     * Returns the current consecutive failure count when CLOSED, or 0 otherwise.
     *
     * @return consecutive failure count
     */
    public int getConsecutiveFailureCount() {
        CircuitBreakerState current = getState();
        if (current instanceof ClosedState) {
            return ((ClosedState) current).getConsecutiveFailureCount();
        }
        return 0;
    }

    public CircuitBreakerConfig getConfig() {
        return config;
    }

    public Clock getClock() {
        return clock;
    }

    private CircuitBreakerState acquireStateForExecution() {
        while (true) {
            CircuitBreakerState current = stateRef.get();
            if (current instanceof OpenState) {
                OpenState openState = (OpenState) current;
                if (!openState.isTimeoutExpired()) {
                    return null;
                }
                HalfOpenState nextHalfOpen = new HalfOpenState(config, clock, 1);
                if (stateRef.compareAndSet(current, nextHalfOpen)) {
                    notifyTransition(current.getStateName(), nextHalfOpen.getStateName());
                    return nextHalfOpen;
                }
                continue;
            }
            if (current.acquirePermission(this)) {
                return current;
            }
            if (stateRef.get() == current) {
                return null;
            }
        }
    }
}
