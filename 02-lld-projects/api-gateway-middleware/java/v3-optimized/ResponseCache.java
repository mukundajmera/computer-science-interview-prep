import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Bounded response cache with a per-entry time-to-live and least-recently-used
 * eviction.
 *
 * <p>Two limits act together:
 * <ul>
 *   <li><b>TTL</b>: an entry older than {@code ttlMillis} is a miss and is
 *       dropped on the read that found it stale, so a burst of traffic to one
 *       path cannot keep a stale body alive.</li>
 *   <li><b>Size cap</b>: at most {@code maxEntries} entries are kept. When a
 *       new entry would exceed the cap, the entry whose last read or write is
 *       oldest is evicted. A write counts as a use, which is why a hot key
 *       survives a stream of one-off keys.</li>
 * </ul>
 *
 * <p>The clock is injectable so tests can advance time instead of sleeping.
 * Reads and writes are serialized on one monitor: a cache hit is a map lookup
 * plus a response copy, so the critical section is short, and correctness is
 * easier to see than with a striped lock. A production cache that measured
 * contention here would move to per-segment caches next.
 *
 * <p>Time Complexity: O(1) average for get and put, plus O(E) for a sweep of
 * expired entries where E is the number of entries.
 * Space Complexity: O(maxEntries).
 */
public final class ResponseCache {

    private final int maxEntries;
    private final long ttlMillis;
    private final LongSupplier clock;
    private final LinkedHashMap<CacheKey, CachedResponse> entries;
    private long hits;
    private long misses;
    private long evictions;
    private long expirations;

    public ResponseCache(int maxEntries, long ttlMillis) {
        this(maxEntries, ttlMillis, System::currentTimeMillis);
    }

    public ResponseCache(int maxEntries, long ttlMillis, LongSupplier clock) {
        if (maxEntries <= 0) {
            throw new IllegalArgumentException("maxEntries must be positive");
        }
        if (ttlMillis <= 0) {
            throw new IllegalArgumentException("ttlMillis must be positive");
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        this.maxEntries = maxEntries;
        this.ttlMillis = ttlMillis;
        this.clock = clock;
        this.entries = new LinkedHashMap<>(16, 0.75f, true);
    }

    /**
     * Returns the cached response for {@code key}, or {@code null} on a miss.
     * An expired entry counts as a miss and is removed.
     */
    public synchronized CachedResponse get(CacheKey key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
        CachedResponse cached = entries.get(key);
        if (cached == null) {
            misses++;
            return null;
        }
        if (isExpired(cached, clock.getAsLong())) {
            entries.remove(key);
            expirations++;
            misses++;
            return null;
        }
        hits++;
        return cached;
    }

    /**
     * Stores a live response under {@code key}, stamped with this cache's own
     * clock reading so a test clock controls entry age as well as reads.
     */
    public synchronized void put(CacheKey key, ResponseContext response) {
        if (response == null) {
            throw new IllegalArgumentException("response must not be null");
        }
        put(key, CachedResponse.from(response, clock.getAsLong()));
    }

    /** Stores {@code response} under {@code key}, evicting the LRU entry if full. */
    public synchronized void put(CacheKey key, CachedResponse response) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
        if (response == null) {
            throw new IllegalArgumentException("response must not be null");
        }
        if (entries.containsKey(key)) {
            entries.put(key, response);
            return;
        }
        if (entries.size() >= maxEntries) {
            Iterator<CacheKey> eldest = entries.keySet().iterator();
            if (eldest.hasNext()) {
                eldest.next();
                eldest.remove();
                evictions++;
            }
        }
        entries.put(key, response);
    }

    /** Drops every entry, expired or not. */
    public synchronized void clear() {
        entries.clear();
    }

    /** Drops entries whose TTL has passed, and reports how many went. */
    public synchronized int evictExpired() {
        long now = clock.getAsLong();
        int removed = 0;
        Iterator<Map.Entry<CacheKey, CachedResponse>> it = entries.entrySet().iterator();
        while (it.hasNext()) {
            if (isExpired(it.next().getValue(), now)) {
                it.remove();
                removed++;
            }
        }
        expirations += removed;
        return removed;
    }

    private boolean isExpired(CachedResponse cached, long now) {
        return now - cached.getStoredAtMillis() >= ttlMillis;
    }

    public synchronized int size() {
        return entries.size();
    }

    public synchronized long getHits() {
        return hits;
    }

    public synchronized long getMisses() {
        return misses;
    }

    public synchronized long getEvictions() {
        return evictions;
    }

    public synchronized long getExpirations() {
        return expirations;
    }

    /** @return {@code hits / (hits + misses)}, or 0 when nothing was read yet */
    public synchronized double hitRate() {
        long total = hits + misses;
        return total == 0 ? 0.0d : (double) hits / (double) total;
    }

    public int getMaxEntries() {
        return maxEntries;
    }

    public long getTtlMillis() {
        return ttlMillis;
    }
}
