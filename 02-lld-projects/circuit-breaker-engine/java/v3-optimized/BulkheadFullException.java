/**
 * Thrown when a call is rejected because every bulkhead slot is taken.
 *
 * <p>Deliberately not a {@link CircuitBreakerOpenException}: the breaker did not
 * decide this, the call never reached the dependency, and the caller should
 * retry later rather than treat the dependency as unhealthy. Keeping the two
 * types apart is what lets a caller tell "we are shedding load" from "the
 * dependency is failing".
 */
public class BulkheadFullException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int maxConcurrent;

    public BulkheadFullException(String message, int maxConcurrent) {
        super(message);
        this.maxConcurrent = maxConcurrent;
    }

    /** @return the concurrency limit that was reached */
    public int getMaxConcurrent() {
        return maxConcurrent;
    }
}
