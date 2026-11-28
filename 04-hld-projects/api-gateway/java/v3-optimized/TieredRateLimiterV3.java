package v3_optimized;

import java.util.HashMap;
import java.util.Map;

/**
 * v3 item 1 (PITFALLS): per-client token buckets refilled from a central
 * quota store in capped batches. One fetch dispenses up to the tier's cap,
 * which the gateway then consumes locally - no per-request central
 * round-trips, and a crashing node wastes at most one capped batch.
 */
public class TieredRateLimiterV3 {

    /** Central quota store: dispenses up to maxTokens for the client. */
    public interface CentralQuota {
        /** Returns tokens dispensed, or 0 when the client is out of quota. */
        int fetch(String clientId, int maxTokens);
    }

    private final CentralQuota central;
    private final Map<String, Integer> tierCaps;
    private final Map<String, Integer> localBatches = new HashMap<>();

    public TieredRateLimiterV3(CentralQuota central, Map<String, Integer> tierCaps) {
        for (Map.Entry<String, Integer> entry : tierCaps.entrySet()) {
            if (entry.getValue() < 1) {
                throw new IllegalArgumentException("tier caps must be >= 1");
            }
        }
        this.central = central;
        this.tierCaps = new HashMap<>(tierCaps);
    }

    public boolean allow(String clientId, String tier) {
        Integer cap = tierCaps.get(tier);
        if (cap == null) {
            throw new IllegalArgumentException("unknown tier: " + tier);
        }
        int remaining = localBatches.getOrDefault(clientId, 0);
        if (remaining == 0) {
            remaining = central.fetch(clientId, cap);
            if (remaining < 0) {
                throw new IllegalStateException("central store returned a negative batch");
            }
        }
        if (remaining == 0) {
            return false;
        }
        localBatches.put(clientId, remaining - 1);
        return true;
    }

    public int localRemaining(String clientId) {
        return localBatches.getOrDefault(clientId, 0);
    }
}
