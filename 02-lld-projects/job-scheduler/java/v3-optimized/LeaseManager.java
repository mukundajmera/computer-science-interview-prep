import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Thread-safe lease manager for exclusive job execution ownership (v3-optimized).
 */
public class LeaseManager {
    public static final class Lease {
        public final String jobId;
        public final String ownerId;
        public long expiresAtMs;

        Lease(String jobId, String ownerId, long expiresAtMs) {
            this.jobId = jobId;
            this.ownerId = ownerId;
            this.expiresAtMs = expiresAtMs;
        }
    }

    private final Map<String, Lease> leases = new HashMap<>();

    public synchronized boolean acquireLease(String jobId, String ownerId, long nowMs, long ttlMs) {
        if (ttlMs <= 0) {
            throw new IllegalArgumentException("ttlMs must be positive");
        }
        Lease existing = leases.get(jobId);
        if (existing != null && existing.expiresAtMs > nowMs && !existing.ownerId.equals(ownerId)) {
            return false;
        }
        leases.put(jobId, new Lease(jobId, ownerId, nowMs + ttlMs));
        return true;
    }

    public synchronized boolean renewLease(String jobId, String ownerId, long nowMs, long ttlMs) {
        if (ttlMs <= 0) {
            throw new IllegalArgumentException("ttlMs must be positive");
        }
        Lease existing = leases.get(jobId);
        if (existing == null || !existing.ownerId.equals(ownerId) || existing.expiresAtMs <= nowMs) {
            return false;
        }
        existing.expiresAtMs = nowMs + ttlMs;
        return true;
    }

    public synchronized boolean releaseLease(String jobId, String ownerId) {
        Lease existing = leases.get(jobId);
        if (existing == null || !existing.ownerId.equals(ownerId)) {
            return false;
        }
        leases.remove(jobId);
        return true;
    }

    public synchronized String getHolder(String jobId, long nowMs) {
        Lease existing = leases.get(jobId);
        if (existing == null || existing.expiresAtMs <= nowMs) {
            return null;
        }
        return existing.ownerId;
    }

    public synchronized List<String> removeExpired(long nowMs) {
        List<String> expired = new ArrayList<>();
        Iterator<Map.Entry<String, Lease>> it = leases.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Lease> entry = it.next();
            if (entry.getValue().expiresAtMs <= nowMs) {
                expired.add(entry.getKey());
                it.remove();
            }
        }
        return expired;
    }

    public synchronized String describe() {
        return "LeaseManager:activeLeases=" + leases.size();
    }
}
