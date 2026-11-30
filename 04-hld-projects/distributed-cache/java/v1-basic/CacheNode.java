package dcache.v1;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * A single cache node: bounded in-memory store with LRU eviction and
 * per-entry TTL. ttlSeconds <= 0 means the entry never expires.
 */
public final class CacheNode implements CacheService {
    private static final class Entry {
        final String value;
        final long expiresAtMillis;  // Long.MAX_VALUE = never expires

        Entry(String value, long expiresAtMillis) {
            this.value = value;
            this.expiresAtMillis = expiresAtMillis;
        }

        boolean expired(long nowMillis) {
            return nowMillis >= expiresAtMillis;
        }
    }

    private final int capacity;
    private final LongSupplier clockMillis;
    // LinkedHashMap in access order gives O(1) LRU: eldest = first key.
    private final LinkedHashMap<String, Entry> store;

    public CacheNode(int capacity) {
        this(capacity, System::currentTimeMillis);
    }

    public CacheNode(int capacity, LongSupplier clockMillis) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
        this.clockMillis = clockMillis;
        this.store = new LinkedHashMap<>(16, 0.75f, true);
    }

    @Override
    public synchronized void set(String key, String value, long ttlSeconds) {
        long expiresAt = ttlSeconds <= 0
                ? Long.MAX_VALUE
                : clockMillis.getAsLong() + ttlSeconds * 1000L;
        store.put(key, new Entry(value, expiresAt));
        while (store.size() > capacity) {
            String eldest = store.keySet().iterator().next();
            store.remove(eldest);
        }
    }

    @Override
    public synchronized Optional<String> get(String key) {
        Entry entry = store.get(key);
        if (entry == null) {
            return Optional.empty();
        }
        if (entry.expired(clockMillis.getAsLong())) {
            store.remove(key);
            return Optional.empty();
        }
        return Optional.of(entry.value);
    }

    @Override
    public synchronized boolean delete(String key) {
        return store.remove(key) != null;
    }

    public synchronized int size() {
        return store.size();
    }
}
