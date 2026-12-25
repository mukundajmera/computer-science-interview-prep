import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Recovers jobs whose worker leases expired, routing excess failures to DLQ (v3-optimized).
 */
public class RecoveryManager {
    private final LeaseManager leaseManager;
    private final DeadLetterQueue dlq;
    private final int maxRecoveries;
    private final Map<String, Integer> recoveryCounts = new HashMap<>();

    public RecoveryManager(LeaseManager leaseManager, DeadLetterQueue dlq, int maxRecoveries) {
        if (maxRecoveries < 0) {
            throw new IllegalArgumentException("maxRecoveries must be non-negative");
        }
        this.leaseManager = leaseManager;
        this.dlq = dlq != null ? dlq : new DeadLetterQueue();
        this.maxRecoveries = maxRecoveries;
    }

    public synchronized List<String> recoverExpired(long nowMs) {
        List<String> expiredIds = leaseManager.removeExpired(nowMs);
        List<String> requeued = new ArrayList<>();
        for (String jobId : expiredIds) {
            int count = recoveryCounts.getOrDefault(jobId, 0) + 1;
            recoveryCounts.put(jobId, count);
            if (count <= maxRecoveries) {
                requeued.add(jobId);
            } else {
                dlq.enqueue(jobId, "lease_expired_max_recoveries", nowMs, count, null);
            }
        }
        return requeued;
    }

    public synchronized int getRecoveryCount(String jobId) {
        return recoveryCounts.getOrDefault(jobId, 0);
    }

    public String describe() {
        return "RecoveryManager:maxRecoveries=" + maxRecoveries + ",dlqSize=" + dlq.size();
    }
}
