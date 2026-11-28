import java.util.HashMap;
import java.util.Map;

/**
 * Bounded heavy-hitter counter (Space-Saving), improvement #1's core.
 *
 * Keeps at most `capacity` entries. A tracked query's count is an
 * estimate: the true count lies in [count - error, count]. Beyond the
 * cap the least-frequent entry (ties broken lexicographically, so the
 * behavior is deterministic) is evicted and the new key inherits its
 * count as the error bound. Under the cap every count is exact.
 *
 * Methods are synchronized: this is the batch/analytics write path, so
 * simplicity and correctness beat lock-free cleverness here.
 */
public class SpaceSavingSummaryV3 {
    private final int capacity;
    /** key -> long[2] {count, error}. */
    private final Map<String, long[]> counts = new HashMap<>();
    private long evictions = 0;

    public SpaceSavingSummaryV3(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1");
        }
        this.capacity = capacity;
    }

    private long evictMin() {
        String minKey = null;
        long minCount = 0;
        for (Map.Entry<String, long[]> entry : counts.entrySet()) {
            long count = entry.getValue()[0];
            if (minKey == null || count < minCount
                    || (count == minCount && entry.getKey().compareTo(minKey) < 0)) {
                minKey = entry.getKey();
                minCount = count;
            }
        }
        counts.remove(minKey);
        evictions++;
        return minCount;
    }

    public synchronized void add(String key) {
        absorb(key, 1, 0);
    }

    /** Add `count` occurrences of `key` (with an inherited error). */
    public synchronized void absorb(String key, long count, long error) {
        long[] entry = counts.get(key);
        if (entry != null) {
            entry[0] += count;
            entry[1] += error;
            return;
        }
        if (counts.size() < capacity) {
            counts.put(key, new long[]{count, error});
            return;
        }
        long minCount = evictMin();
        counts.put(key, new long[]{minCount + count, minCount + error});
    }

    public synchronized long estimate(String key) {
        long[] entry = counts.get(key);
        return entry != null ? entry[0] : 0;
    }

    /** Estimated counts (count component only). */
    public synchronized Map<String, Long> estimatedItems() {
        Map<String, Long> result = new HashMap<>();
        for (Map.Entry<String, long[]> entry : counts.entrySet()) {
            result.put(entry.getKey(), entry.getValue()[0]);
        }
        return result;
    }

    /** Snapshot of (key, count, error) triples for redistribution. */
    public synchronized Map<String, long[]> entriesSnapshot() {
        Map<String, long[]> result = new HashMap<>();
        for (Map.Entry<String, long[]> entry : counts.entrySet()) {
            result.put(entry.getKey(), new long[]{entry.getValue()[0], entry.getValue()[1]});
        }
        return result;
    }

    public synchronized int size() {
        return counts.size();
    }

    public synchronized long getEvictions() {
        return evictions;
    }
}
