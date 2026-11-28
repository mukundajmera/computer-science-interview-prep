import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * v3 aggregator: v2's all-time counts plus sliding trending window, but
 * every map is a bounded Space-Saving summary (improvement #1). v2 kept
 * an exact entry per DISTINCT query - in the all-time map and in every
 * window bucket - so a spray of unique queries grew memory without
 * bound. Here memory is flat in the number of distinct queries, heavy
 * hitters survive, and evictions are counted. Inside the cap every
 * count is exact (v2 behavior).
 */
public class QueryAggregatorV3 {
    private final long bucketSeconds;
    private final int windowBuckets;
    private final int maxTrackedQueries;
    private final SpaceSavingSummaryV3 totals;
    private final Map<Long, SpaceSavingSummaryV3> buckets;
    /** Bumped per accepted query; the edge cache tags entries with it. */
    private final AtomicLong writeVersion = new AtomicLong();

    public QueryAggregatorV3(long bucketSeconds, int windowBuckets) {
        this(bucketSeconds, windowBuckets, 10000);
    }

    public QueryAggregatorV3(long bucketSeconds, int windowBuckets, int maxTrackedQueries) {
        this.bucketSeconds = bucketSeconds;
        this.windowBuckets = windowBuckets;
        this.maxTrackedQueries = maxTrackedQueries;
        this.totals = new SpaceSavingSummaryV3(maxTrackedQueries);
        this.buckets = new HashMap<>();
    }

    public int getMaxTrackedQueries() {
        return maxTrackedQueries;
    }

    public long getBucketSeconds() {
        return bucketSeconds;
    }

    public long getWriteVersion() {
        return writeVersion.get();
    }

    /** Test/redistribution hook: the all-time summary. */
    public SpaceSavingSummaryV3 getTotals() {
        return totals;
    }

    /** Test/redistribution hook: live window-bucket map. */
    public synchronized Map<Long, SpaceSavingSummaryV3> getBuckets() {
        return buckets;
    }

    public void addQuery(String query, long epochSeconds) {
        if (query == null || query.trim().isEmpty()) {
            return;
        }
        String clean = query.toLowerCase();
        long bucket = epochSeconds / bucketSeconds;
        synchronized (this) {
            totals.add(clean);
            buckets.computeIfAbsent(bucket, k -> new SpaceSavingSummaryV3(maxTrackedQueries))
                    .add(clean);
            writeVersion.incrementAndGet();
            // Evict buckets that fell out of the sliding window.
            long oldest = bucket - windowBuckets + 1;
            buckets.keySet().removeIf(b -> b < oldest);
        }
    }

    public Map<String, Long> getAggregatedFrequencies() {
        return totals.estimatedItems();
    }

    /** Per-query estimated counts inside the current sliding window. */
    public synchronized Map<String, Long> getTrendingCounts(long epochSeconds) {
        long current = epochSeconds / bucketSeconds;
        long oldest = current - windowBuckets + 1;
        Map<String, Long> trending = new HashMap<>();
        for (Map.Entry<Long, SpaceSavingSummaryV3> bucket : buckets.entrySet()) {
            long index = bucket.getKey();
            if (index < oldest || index > current) {
                continue;
            }
            for (Map.Entry<String, Long> entry : bucket.getValue().estimatedItems().entrySet()) {
                trending.merge(entry.getKey(), entry.getValue(), Long::sum);
            }
        }
        return trending;
    }

    public long getTotalEvictions() {
        return totals.getEvictions();
    }

    public synchronized long getBucketEvictions() {
        long total = 0;
        for (SpaceSavingSummaryV3 summary : buckets.values()) {
            total += summary.getEvictions();
        }
        return total;
    }
}
