package v3_optimized;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * v3 optimization 3 (DESIGN.md rate limiting, FOLLOW-UPS.md #2 flash
 * crowds): per-stream token bucket on viewer joins.
 *
 * Each stream gets burstCapacity tokens refilling at refillPerSecond; a
 * join consumes one token and is rejected (counted) when the bucket is
 * empty. A raid is therefore absorbed as a bounded burst at the edge
 * while the steady join rate is capped, which is what keeps 500,000
 * arriving viewers from stampeding the origin before caches are warm.
 * The clock is injectable so tests are deterministic. The bucket map
 * NEVER exceeds maxTrackedStreams: eviction first drops buckets whose
 * PROJECTED tokens (stored + elapsed * rate) have refilled to full - a
 * full bucket is equivalent to no bucket - and when none qualify (a
 * spray raid with slow refill keeps every bucket partially drained) it
 * evicts the least-recently-used bucket instead. The LRU fallback resets
 * one active stream's burst allowance: that is the documented trade-off
 * for a hard memory bound, and the limiter still throttles every stream
 * that matters (the ones joining right now).
 */
public class ViewerJoinRateLimiter {

    private final int burstCapacity;
    private final double refillPerSecond;
    private final Supplier<Double> clock;
    private final int maxTrackedStreams;
    // streamId -> [tokens, lastRefillTime]
    private final Map<String, double[]> buckets = new HashMap<>();
    private int rejectedJoins = 0;

    public ViewerJoinRateLimiter(int burstCapacity, double refillPerSecond,
                                 Supplier<Double> clock, int maxTrackedStreams) {
        if (burstCapacity < 1) {
            throw new IllegalArgumentException("burstCapacity must be >= 1");
        }
        if (refillPerSecond <= 0) {
            throw new IllegalArgumentException("refillPerSecond must be > 0");
        }
        this.burstCapacity = burstCapacity;
        this.refillPerSecond = refillPerSecond;
        this.clock = clock;
        this.maxTrackedStreams = maxTrackedStreams;
    }

    public ViewerJoinRateLimiter(int burstCapacity, double refillPerSecond,
                                 Supplier<Double> clock) {
        this(burstCapacity, refillPerSecond, clock, 100000);
    }

    public synchronized boolean tryJoin(String streamId) {
        double now = clock.get();
        double[] bucket = buckets.get(streamId);
        if (bucket == null) {
            if (buckets.size() >= maxTrackedStreams) {
                evictOne(now);
            }
            bucket = new double[]{burstCapacity, now};
            buckets.put(streamId, bucket);
        }
        double elapsed = Math.max(0.0, now - bucket[1]);
        bucket[0] = Math.min(burstCapacity, bucket[0] + elapsed * refillPerSecond);
        bucket[1] = now;
        if (bucket[0] >= 1.0) {
            bucket[0] -= 1.0;
            return true;
        }
        rejectedJoins++;
        return false;
    }

    /**
     * Make room for one bucket; the map never exceeds the bound.
     * Projected-full buckets (stored + elapsed * rate >= capacity) are
     * equivalent to no bucket, so they go first - an idle bucket refills
     * with time, so the projection must include elapsed time, not just
     * the stored level. When every bucket is still partially drained (a
     * spray raid with a slow refill), the least-recently-used bucket is
     * evicted instead; its burst allowance resets, the documented
     * trade-off for a hard bound.
     */
    private void evictOne(double now) {
        for (Map.Entry<String, double[]> entry : buckets.entrySet()) {
            double[] bucket = entry.getValue();
            double projected = bucket[0] + Math.max(0.0, now - bucket[1]) * refillPerSecond;
            if (projected >= burstCapacity) {
                buckets.remove(entry.getKey());
                return;
            }
        }
        String lru = null;
        for (Map.Entry<String, double[]> entry : buckets.entrySet()) {
            if (lru == null || entry.getValue()[1] < buckets.get(lru)[1]) {
                lru = entry.getKey();
            }
        }
        buckets.remove(lru);
    }

    /** Buckets currently held (test/observability hook for the bound). */
    public synchronized int trackedStreams() {
        return buckets.size();
    }

    /** Current token level for a stream (test/observability hook). */
    public synchronized double tokens(String streamId) {
        double[] bucket = buckets.get(streamId);
        if (bucket == null) {
            return burstCapacity;
        }
        double elapsed = Math.max(0.0, clock.get() - bucket[1]);
        return Math.min(burstCapacity, bucket[0] + elapsed * refillPerSecond);
    }

    public synchronized int rejectedJoins() {
        return rejectedJoins;
    }
}
