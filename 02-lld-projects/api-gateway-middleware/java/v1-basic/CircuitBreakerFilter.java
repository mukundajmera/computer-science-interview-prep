import java.util.function.LongSupplier;

/**
 * Stateful middleware filter implementing a circuit breaker around downstream
 * filter and backend execution.
 *
 * <p>Counts consecutive backend failures (HTTP 5xx responses or thrown
 * exceptions). Once failures reach {@code failureThreshold}, the circuit
 * transitions to {@link State#OPEN} and short-circuits requests with HTTP 503
 * Service Unavailable until {@code openDurationMs} elapses on the injected
 * clock, at which point a probe request transitions the circuit to
 * {@link State#HALF_OPEN}.
 *
 * <p>Thread Safety: State transitions and failure counters are guarded by an
 * intrinsic monitor lock; downstream execution runs outside the lock so
 * concurrent requests are not serialized.
 *
 * <p>Time Complexity: O(1) per request.
 * Space Complexity: O(1).
 */
public class CircuitBreakerFilter implements Filter {

    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    private static final long DEFAULT_OPEN_DURATION_MS = 30_000L;

    private final int failureThreshold;
    private final long openDurationMs;
    private final LongSupplier clock;
    private final Object lock = new Object();

    private State state = State.CLOSED;
    private int consecutiveFailures = 0;
    private long openedAtMs = 0L;

    public CircuitBreakerFilter(int failureThreshold) {
        this(failureThreshold, DEFAULT_OPEN_DURATION_MS, System::currentTimeMillis);
    }

    public CircuitBreakerFilter(int failureThreshold, long openDurationMs, LongSupplier clock) {
        if (failureThreshold <= 0) {
            throw new IllegalArgumentException("failureThreshold must be positive");
        }
        if (openDurationMs <= 0) {
            throw new IllegalArgumentException("openDurationMs must be positive");
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        this.failureThreshold = failureThreshold;
        this.openDurationMs = openDurationMs;
        this.clock = clock;
    }

    @Override
    public void doFilter(HttpContext context, FilterChain chain) throws Exception {
        synchronized (lock) {
            if (state == State.OPEN) {
                long now = clock.getAsLong();
                if (now - openedAtMs >= openDurationMs) {
                    state = State.HALF_OPEN;
                } else {
                    ResponseContext response = context.getResponse();
                    response.setStatusCode(503);
                    response.setHeader("Content-Type", "application/json");
                    response.setBody("{\"error\":\"Service Unavailable\",\"status\":503,\"message\":\"Circuit breaker is OPEN\"}");
                    return;
                }
            }
        }

        try {
            chain.doFilter(context);
            if (context.getResponse().getStatusCode() >= 500) {
                recordFailure();
            } else {
                recordSuccess();
            }
        } catch (Exception e) {
            recordFailure();
            throw e;
        }
    }

    private void recordFailure() {
        synchronized (lock) {
            consecutiveFailures++;
            if (state == State.HALF_OPEN || consecutiveFailures >= failureThreshold) {
                state = State.OPEN;
                openedAtMs = clock.getAsLong();
            }
        }
    }

    private void recordSuccess() {
        synchronized (lock) {
            consecutiveFailures = 0;
            state = State.CLOSED;
        }
    }

    public State getState() {
        synchronized (lock) {
            return state;
        }
    }

    public int getConsecutiveFailures() {
        synchronized (lock) {
            return consecutiveFailures;
        }
    }
}
