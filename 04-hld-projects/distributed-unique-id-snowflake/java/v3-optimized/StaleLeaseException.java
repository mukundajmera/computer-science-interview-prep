package v3_optimized;

/** Raised when a worker-ID lease action presents a fencing token that is
 * no longer the pool's current token for that ID (v3: the lease expired
 * or was reclaimed, and a different node may now hold the ID - the stale
 * holder must stop generating IDs). */
public class StaleLeaseException extends RuntimeException {
    public StaleLeaseException(String message) {
        super(message);
    }
}
