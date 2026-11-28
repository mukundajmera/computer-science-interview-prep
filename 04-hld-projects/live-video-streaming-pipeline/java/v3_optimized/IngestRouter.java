package v3_optimized;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * v3 optimization 1 (FOLLOW-UPS.md #3): latency-aware global ingest
 * routing.
 *
 * Routes each creator to the lowest-latency ingest region that is healthy
 * AND has a free session slot; ties break on the region id, so every
 * ingest gateway makes the same deterministic choice for the same
 * creator. A full or unhealthy region fails over to the next-nearest
 * one, which is what keeps a creator far from the primary region off a
 * congested front door. Regions marked unhealthy keep their EXISTING
 * sessions (an established SRT/RTMP connection is not dropped); only new
 * routes avoid them.
 */
public class IngestRouter {

    private final Map<String, Integer> capacity;
    private final BiFunction<String, String, Double> latencyProvider;
    private final Map<String, String> assignments = new HashMap<>(); // streamId -> region
    private final Map<String, Integer> regionLoad = new HashMap<>();
    private final Set<String> unhealthy = new HashSet<>();

    public IngestRouter(Map<String, Integer> regions,
                        BiFunction<String, String, Double> latencyProvider) {
        this.capacity = new HashMap<>(regions);
        this.latencyProvider = latencyProvider;
        for (String region : regions.keySet()) {
            this.regionLoad.put(region, 0);
        }
    }

    /** Pick and reserve a region for this stream; returns the region. */
    public synchronized String route(String creatorId, String streamId) {
        if (assignments.containsKey(streamId)) {
            throw new IllegalArgumentException("stream " + streamId + " already routed");
        }
        String best = null;
        double bestLatency = Double.MAX_VALUE;
        for (String region : capacity.keySet()) {
            if (unhealthy.contains(region) || regionLoad.get(region) >= capacity.get(region)) {
                continue;
            }
            double latency = latencyProvider.apply(creatorId, region);
            if (best == null || latency < bestLatency
                    || (latency == bestLatency && region.compareTo(best) < 0)) {
                best = region;
                bestLatency = latency;
            }
        }
        if (best == null) {
            throw new IllegalStateException(
                    "NoIngestRegionAvailable: every region is full or unhealthy");
        }
        assignments.put(streamId, best);
        regionLoad.put(best, regionLoad.get(best) + 1);
        return best;
    }

    /** Free the stream's slot when the broadcast ends. */
    public synchronized boolean release(String streamId) {
        String region = assignments.remove(streamId);
        if (region == null) {
            return false;
        }
        regionLoad.put(region, regionLoad.get(region) - 1);
        return true;
    }

    public synchronized void markUnhealthy(String region) {
        unhealthy.add(region);
    }

    public synchronized void markHealthy(String region) {
        unhealthy.remove(region);
    }

    public synchronized int regionLoad(String region) {
        return regionLoad.get(region);
    }
}
