import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Resilience pipeline that adds exponential backoff between attempts and a
 * fallback chain for the case where every attempt fails.
 *
 * <p>Execution order for one call:
 * <ol>
 *   <li>The first attempt goes through {@link CircuitBreaker#execute(Callable)},
 *       so an OPEN breaker rejects it immediately and nothing is retried.</li>
 *   <li>After a failed attempt the wrapper checks the breaker before waiting: if
 *       the failure opened it, the loop stops instead of sleeping into another
 *       rejection. A retry must never be spent on an OPEN breaker.</li>
 *   <li>Otherwise it waits {@link BackoffPolicy#delayMillis(int)} through the
 *       injected {@link Sleeper} and tries again, up to {@code maxAttempts}.</li>
 *   <li>When a bulkhead is configured, a slot is taken before each attempt and
 *       released afterwards. A call that finds no slot fails fast with
 *       {@link BulkheadFullException}: it never reached the dependency, so it is
 *       not a breaker failure and it is not retried into a full bulkhead.</li>
 *   <li>If every attempt fails, or the breaker opens mid-run, the
 *       {@link FallbackChain} runs and its first answer is returned. With no
 *       chain, the last failure is thrown, which is the
 *       {@link CircuitBreakerOpenException} when the breaker was the reason the
 *       loop stopped.</li>
 * </ol>
 *
 * <p>Difference from v1 worth knowing before you use it: v1 recorded one
 * breaker failure for the whole retry run, because the retries happened inside
 * a single {@code breaker.execute} call. v2 records every attempt, because each
 * attempt is a real call to the downstream service. That means retries count
 * toward the breaker's threshold, and a retry storm can trip the breaker, which
 * is the behaviour you want: it is the breaker's job to stop a storm.
 *
 * <p>Thread Safety: Stateless apart from the injected collaborators; the
 * breaker, backoff policy, sleeper and chain are all safe to share.
 * Time Complexity: O(attempts) wrapper overhead plus the delays it takes.
 * Space Complexity: O(1).
 */
public class ExecutionWrapper {

    private final CircuitBreaker circuitBreaker;
    private final BackoffPolicy backoffPolicy;
    private final Sleeper sleeper;
    private final int maxAttempts;
    private final Bulkhead bulkhead;

    /** A wrapper with a single attempt and no backoff. */
    public ExecutionWrapper(CircuitBreaker circuitBreaker) {
        this(circuitBreaker, BackoffPolicy.of(1, 1), Sleeper.none(), 1);
    }

    /** A wrapper with retries and a bulkhead in front of the breaker. */
    public ExecutionWrapper(CircuitBreaker circuitBreaker, BackoffPolicy backoffPolicy,
                            Sleeper sleeper, int maxAttempts, Bulkhead bulkhead) {
        this.circuitBreaker = Objects.requireNonNull(circuitBreaker, "circuitBreaker must not be null");
        this.backoffPolicy = Objects.requireNonNull(backoffPolicy, "backoffPolicy must not be null");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper must not be null");
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        this.maxAttempts = maxAttempts;
        this.bulkhead = bulkhead;
    }

    /**
     * Creates a retrying wrapper.
     *
     * @param circuitBreaker breaker that admits and records each attempt
     * @param backoffPolicy  delay policy between attempts
     * @param sleeper        how the delay is taken (real wait or recorded)
     * @param maxAttempts    total attempts including the first, at least 1
     */
    public ExecutionWrapper(CircuitBreaker circuitBreaker, BackoffPolicy backoffPolicy,
                            Sleeper sleeper, int maxAttempts) {
        this(circuitBreaker, backoffPolicy, sleeper, maxAttempts, null);
    }

    /**
     * Runs {@code action} with retries, propagating the last failure.
     *
     * @param action callable to protect
     * @param <T>    result type
     * @return action result
     * @throws Exception the last action failure or a {@link CircuitBreakerOpenException}
     */
    public <T> T execute(Callable<T> action) throws Exception {
        return execute(action, FallbackChain.<T>empty());
    }

    /**
     * Runs {@code action} with retries and a fallback chain.
     *
     * @param action callable to protect
     * @param chain  fallbacks tried in order after the last attempt fails
     * @param <T>    result type
     * @return action result, or the first fallback value
     * @throws Exception the last action failure when the chain is empty
     * @throws FallbackExhaustedException when every fallback fails
     */
    public <T> T execute(Callable<T> action, FallbackChain<T> chain) throws Exception {
        Objects.requireNonNull(action, "action must not be null");
        FallbackChain<T> fallbacks = chain != null ? chain : FallbackChain.<T>empty();

        Exception lastFailure = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (attempt > 1) {
                if (circuitBreaker.getState() instanceof OpenState) {
                    lastFailure = new CircuitBreakerOpenException(
                            "Circuit breaker is OPEN after attempt " + (attempt - 1)
                                    + "; not retrying");
                    break;
                }
                sleeper.sleep(backoffPolicy.delayMillis(attempt - 1));
            }
            boolean slotHeld = false;
            if (bulkhead != null) {
                if (!bulkhead.tryAcquire()) {
                    // Rejected without reaching the dependency: fail fast rather
                    // than retry into a bulkhead that is still full.
                    lastFailure = new BulkheadFullException(
                            "bulkhead full for " + circuitBreaker.getName()
                                    + " (" + bulkhead.getMaxConcurrent() + " concurrent calls)", bulkhead.getMaxConcurrent());
                    break;
                }
                slotHeld = true;
            }
            try {
                return circuitBreaker.execute(action);
            } catch (CircuitBreakerOpenException openException) {
                lastFailure = openException;
                break;
            } catch (Exception failure) {
                lastFailure = failure;
            } finally {
                if (slotHeld) {
                    bulkhead.release();
                }
            }
        }

        if (fallbacks.isEmpty()) {
            throw lastFailure;
        }
        return fallbacks.execute(lastFailure);
    }

    public CircuitBreaker getCircuitBreaker() {
        return circuitBreaker;
    }

    public BackoffPolicy getBackoffPolicy() {
        return backoffPolicy;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    /** @return the bulkhead in front of the breaker, or null when there is none */
    public Bulkhead getBulkhead() {
        return bulkhead;
    }
}
