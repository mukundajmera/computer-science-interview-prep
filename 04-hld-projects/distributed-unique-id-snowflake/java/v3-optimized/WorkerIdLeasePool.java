package v3_optimized;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Worker-ID lease pool with TTL, heartbeat and fencing (v3 item 3).
 *
 * Extends v2's lease-pool design (FOLLOW-UPS.md #3, ZooKeeper ephemeral
 * nodes) with the part the follow-up leaves as an exercise: the SESSION
 * EXPIRY. v2's pool reclaims an ID only on an explicit release, so a node
 * that dies without releasing holds its ID forever. v3 leases expire
 * after leaseTtlMillis unless the holder heartbeats; an expired ID is
 * reclaimed for a replacement node; and a monotonically increasing
 * fencing token per ID rejects any stale holder that acts ON THE POOL
 * after losing its lease - the split brain where two nodes believe they
 * own the same worker ID and emit colliding IDs (PITFALLS.md #2). Note
 * the boundary: fencing is enforced at pool operations
 * (acquire/heartbeat/release); the ID generator itself does not re-check
 * the lease on every nextId, so a holder is expected to stop generating
 * when its heartbeat raises StaleLeaseException.
 */
public class WorkerIdLeasePool {

    /** A held worker ID. The fencing token increases with every (re)issue
     * of the same ID: a holder can detect it lost the lease, and the pool
     * rejects stale tokens. */
    public static final class Lease {
        public final long workerId;
        public final long fencingToken;

        Lease(long workerId, long fencingToken) {
            this.workerId = workerId;
            this.fencingToken = fencingToken;
        }
    }

    private static final class LiveLease {
        long fencingToken;
        long expiryMs;

        LiveLease(long fencingToken, long expiryMs) {
            this.fencingToken = fencingToken;
            this.expiryMs = expiryMs;
        }
    }

    private final long maxWorkerId;
    private final long leaseTtlMillis;
    private final LongSupplier clock;
    // workerId -> live lease
    private final Map<Long, LiveLease> leases = new HashMap<>();
    private long nextToken = 0;

    public WorkerIdLeasePool(long maxWorkerId, long leaseTtlMillis, LongSupplier clock) {
        if (maxWorkerId < 0) {
            throw new IllegalArgumentException("maxWorkerId can't be less than 0");
        }
        if (leaseTtlMillis <= 0) {
            throw new IllegalArgumentException("leaseTtlMillis must be positive");
        }
        this.maxWorkerId = maxWorkerId;
        this.leaseTtlMillis = leaseTtlMillis;
        this.clock = clock;
    }

    public WorkerIdLeasePool() {
        this(1023, 10_000L, System::currentTimeMillis);
    }

    private void reclaimExpired(long now) {
        // Session expired (the node died without releasing): the ID
        // returns to the pool for a replacement node.
        leases.values().removeIf(live -> now >= live.expiryMs);
    }

    /** Claims the lowest worker ID with no live lease. Raises
     * WorkerIdPoolExhaustedException when every ID is leased. */
    public synchronized Lease acquire() {
        long now = clock.getAsLong();
        reclaimExpired(now);
        for (long workerId = 0; workerId <= maxWorkerId; workerId++) {
            if (!leases.containsKey(workerId)) {
                nextToken++;
                leases.put(workerId, new LiveLease(nextToken, now + leaseTtlMillis));
                return new Lease(workerId, nextToken);
            }
        }
        throw new WorkerIdPoolExhaustedException(
                "All " + (maxWorkerId + 1) + " worker IDs are leased");
    }

    private LiveLease checkHolder(Lease lease) {
        LiveLease current = leases.get(lease.workerId);
        if (current == null || current.fencingToken != lease.fencingToken) {
            // The lease expired (or was never ours): another node may hold
            // this ID now. Acting anyway risks duplicate IDs, so refuse.
            throw new StaleLeaseException(
                    "Lease for worker ID " + lease.workerId + " with fencing token "
                            + lease.fencingToken + " is no longer current");
        }
        return current;
    }

    /** Renews a live lease. A stale token raises StaleLeaseException - the
     * caller must stop generating IDs and re-acquire. */
    public synchronized void heartbeat(Lease lease) {
        reclaimExpired(clock.getAsLong());
        LiveLease current = checkHolder(lease);
        current.expiryMs = clock.getAsLong() + leaseTtlMillis;
    }

    /** Returns the ID to the pool. Only the current holder may release (a
     * stale holder must not free a replacement's lease). */
    public synchronized void release(Lease lease) {
        reclaimExpired(clock.getAsLong());
        checkHolder(lease);
        leases.remove(lease.workerId);
    }

    public synchronized boolean isLeased(long workerId) {
        reclaimExpired(clock.getAsLong());
        return leases.containsKey(workerId);
    }

    public synchronized int leasedCount() {
        reclaimExpired(clock.getAsLong());
        return leases.size();
    }
}
