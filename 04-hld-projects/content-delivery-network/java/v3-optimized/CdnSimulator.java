package v3_optimized;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.LongSupplier;

/**
 * v3-optimized CDN simulator.
 *
 * Optimizations over v2-extended, each named by the project docs:
 * 1. Chunked large-object caching (PITFALLS #5): large media is cached as
 *    fixed-size chunks keyed per chunk, and fetchRange pulls only the
 *    missing byte ranges from the origin instead of a monolithic object -
 *    a 1 MB view no longer fetches a 10 GB file. When another request is
 *    already fetching a chunk (the shield returns its COALESCED marker),
 *    fetchRange falls back to a direct origin range fetch for that
 *    chunk, so the marker never leaks into object data. A chunk that
 *    comes back empty is past the end of the object: it is never cached,
 *    and a range that begins past EOF returns null like a missing object.
 * 2. Tombstone purge with async reclaim (PITFALLS #8): purge stamps an
 *    in-RAM tombstone that immediately blocks reads (the <150 ms purge
 *    SLA path), while the cached payload stays resident until the caller
 *    drains the reclaim queue - no synchronous delete in the purge
 *    fan-out. A tombstoned entry is never served, not even as stale.
 *    Tombstones are stamped only for payloads actually resident at the
 *    edge, and drainReclaims drops every tombstone it processes, so a
 *    purge storm against uncached paths cannot grow memory without
 *    bound. Purge also invalidates the shields' cached copies of the
 *    object, or a stale shield copy would refill the edge with pre-purge
 *    bytes on the next fetch.
 * 3. Origin Shield failover (FOLLOW-UPS baseline #2): the edge keeps an
 *    ordered chain of shields; when the primary errors it fails over to
 *    the next shield in line, and only when every shield errors does the
 *    v2 stale-on-error policy apply. fetch, fetchRange and fetchBatch
 *    all route through the same chain.
 *
 * v2 behavior is carried over unchanged: cache-key normalization, TTL
 * expiry with stale-on-error, bounded LRU eviction, and request
 * coalescing at the shield all keep their v2 semantics so the v1/v2
 * scenarios pass against this module.
 */
public class CdnSimulator {

    /** The customer origin is unreachable or erroring (injectable in tests). */
    public static class OriginError extends RuntimeException {
        public OriginError(String message) {
            super(message);
        }
    }

    /**
     * Build the cache key: customerId + path + whitelisted, sorted params.
     * Parameters not in allowedParams are dropped, so /a?cb=123 and /a?cb=456
     * share one cache entry. With an empty whitelist, all parameters are stripped.
     */
    public static String normalizeKey(String path, String customerId,
                                      List<String> allowedParams) {
        List<String> allowed = allowedParams == null ? new ArrayList<>() : allowedParams;
        String base = path;
        String query = null;
        int q = path.indexOf('?');
        if (q >= 0) {
            base = path.substring(0, q);
            query = path.substring(q + 1);
        }
        TreeSet<String> kept = new TreeSet<>();
        if (query != null && !query.isEmpty()) {
            for (String pair : query.split("&")) {
                String name = pair;
                int eq = pair.indexOf('=');
                if (eq >= 0) {
                    name = pair.substring(0, eq);
                }
                if (!name.isEmpty() && allowed.contains(name)) {
                    kept.add(pair);
                }
            }
        }
        String normalized = kept.isEmpty() ? base : base + "?" + String.join("&", kept);
        return customerId + ":" + normalized;
    }

    private static class CacheEntry {
        final String value;
        final long storedAt;

        CacheEntry(String value, long storedAt) {
            this.value = value;
            this.storedAt = storedAt;
        }
    }

    public static class CustomerOrigin {
        private final Map<String, String> dataStore = new LinkedHashMap<>();
        public int fetchCount = 0;
        public int rangeFetchCount = 0;
        public boolean fail = false;

        public void put(String path, String data) {
            dataStore.put(path, data);
        }

        public String fetch(String path) {
            fetchCount++;
            if (fail) {
                throw new OriginError("origin unreachable");
            }
            return dataStore.get(path);
        }

        /** PITFALLS #5: serve one byte range, not the whole object. */
        public String fetchRange(String path, int start, int end) {
            rangeFetchCount++;
            if (fail) {
                throw new OriginError("origin unreachable");
            }
            String data = dataStore.get(path);
            if (data == null) {
                return null;
            }
            if (start >= data.length()) {
                return ""; // range beyond the object: an empty chunk
            }
            return data.substring(start, Math.min(end + 1, data.length()));
        }
    }

    /** Same coalescing semantics as v1/v2, plus per-chunk coalescing so
     *  concurrent range requests for the same chunk collapse into one
     *  origin range fetch (PITFALLS #1 applied to PITFALLS #5's chunks). */
    public static class OriginShield {
        private final CustomerOrigin origin;
        private final Map<String, String> cache = new LinkedHashMap<>();
        private final Map<String, List<Object>> inFlightRequests = new LinkedHashMap<>();
        public int cacheHitCount = 0;
        public int fetchCount = 0;

        public OriginShield(CustomerOrigin origin) {
            this.origin = origin;
        }

        public String fetch(String path) {
            fetchCount++;
            if (cache.containsKey(path)) {
                cacheHitCount++;
                return cache.get(path);
            }

            if (inFlightRequests.containsKey(path)) {
                return "COALESCED";
            }

            inFlightRequests.put(path, new ArrayList<>());
            String data;
            try {
                data = origin.fetch(path);
            } finally {
                // Always release the in-flight marker, even when the origin
                // errors, or later fetches would be coalesced forever.
                inFlightRequests.remove(path);
            }
            if (data != null) {
                cache.put(path, data);
            }
            return data;
        }

        /** Coalescing range fetch keyed per chunk. */
        public String fetchChunk(String path, int chunkIndex, int start, int end) {
            String key = path + "#chunk-" + chunkIndex;
            fetchCount++;
            if (cache.containsKey(key)) {
                cacheHitCount++;
                return cache.get(key);
            }

            if (inFlightRequests.containsKey(key)) {
                return "COALESCED";
            }

            inFlightRequests.put(key, new ArrayList<>());
            String data;
            try {
                data = origin.fetchRange(path, start, end);
            } finally {
                inFlightRequests.remove(key);
            }
            if (data != null && !data.isEmpty()) {
                // An empty string is a past-EOF chunk, not content, and
                // must never be cached or served.
                cache.put(key, data);
            }
            return data;
        }

        /** Direct origin range fetch with no coalescing: the fallback for
         *  a chunk another request is already fetching, so the COALESCED
         *  marker never leaks into object data. */
        public String fetchChunkUncoalesced(String path, int start, int end) {
            return origin.fetchRange(path, start, end);
        }

        /** Test hook: pretend another request is mid-fetch on this chunk,
         *  so fetchChunk answers with the COALESCED marker. */
        public void markChunkInFlight(String path, int chunkIndex) {
            inFlightRequests.put(path + "#chunk-" + chunkIndex, new ArrayList<>());
        }

        /** Drop every cached copy of an object (base key and chunk keys). */
        public void invalidate(String path) {
            cache.remove(path);
            String chunkPrefix = path + "#chunk-";
            for (String k : new ArrayList<>(cache.keySet())) {
                if (k.startsWith(chunkPrefix)) {
                    cache.remove(k);
                }
            }
        }

        public void simulateConcurrentFetches(String path, int numRequests, List<String> results) {
            fetchCount += numRequests;
            if (cache.containsKey(path)) {
                cacheHitCount += numRequests;
                for (int i = 0; i < numRequests; i++) {
                    results.add(cache.get(path));
                }
                return;
            }

            String data = origin.fetch(path);
            if (data != null) {
                cache.put(path, data);
            }
            for (int i = 0; i < numRequests; i++) {
                results.add(data);
            }
        }

        public void clearCache() {
            cache.clear();
        }
    }

    public static class EdgeNode {
        /** Functional interface so the failover chain can run a fetch
         *  against each shield in turn. */
        private interface ShieldFetch {
            String run(OriginShield shield);
        }

        private final List<OriginShield> shields;
        private final long ttlMillis;
        private final long staleWindowMillis;
        private final int maxEntries;
        private final LongSupplier clock;
        private final int chunkSize;
        private final Map<String, CacheEntry> cache;
        private final Map<String, Long> tombstones = new LinkedHashMap<>();
        public int cacheHitCount = 0;
        public int staleServedCount = 0;
        public int failoverCount = 0;

        public EdgeNode(List<OriginShield> shields, long ttlMillis, long staleWindowMillis,
                        int maxEntries, LongSupplier clock, int chunkSize) {
            if (shields == null || shields.isEmpty()) {
                throw new IllegalArgumentException("shield chain must not be empty");
            }
            if (ttlMillis < 0) {
                throw new IllegalArgumentException("ttlMillis must be >= 0");
            }
            if (staleWindowMillis < 0) {
                throw new IllegalArgumentException("staleWindowMillis must be >= 0");
            }
            if (maxEntries < 1) {
                throw new IllegalArgumentException("maxEntries must be >= 1");
            }
            if (chunkSize < 1) {
                throw new IllegalArgumentException("chunkSize must be >= 1");
            }
            this.shields = new ArrayList<>(shields);
            this.ttlMillis = ttlMillis;
            this.staleWindowMillis = staleWindowMillis;
            this.maxEntries = maxEntries;
            this.clock = clock;
            this.chunkSize = chunkSize;
            this.cache = new LinkedHashMap<String, CacheEntry>(16, 0.75f, true);
        }

        /** v2 calling convention: a single shield is a chain of one. */
        public EdgeNode(OriginShield shield, long ttlMillis, long staleWindowMillis,
                        int maxEntries, LongSupplier clock) {
            this(singletonChain(shield), ttlMillis, staleWindowMillis, maxEntries, clock,
                    2 * 1024 * 1024);
        }

        public EdgeNode(OriginShield shield) {
            this(shield, 60000L, 300000L, 10000, System::currentTimeMillis);
        }

        private static List<OriginShield> singletonChain(OriginShield shield) {
            List<OriginShield> chain = new ArrayList<>();
            chain.add(shield);
            return chain;
        }

        public int cacheSize() {
            return cache.size();
        }

        public boolean containsKey(String key) {
            return cache.containsKey(key);
        }

        public boolean isTombstoned(String key) {
            return tombstones.containsKey(key);
        }

        private String lookupFresh(String key) {
            if (tombstones.containsKey(key)) {
                return null; // purged: reads are blocked until revalidation
            }
            CacheEntry entry = cache.get(key); // access-order LinkedHashMap: a get refreshes recency
            if (entry == null) {
                return null;
            }
            if (clock.getAsLong() - entry.storedAt <= ttlMillis) {
                cacheHitCount++;
                return entry.value;
            }
            return null;
        }

        private void store(String key, String data) {
            tombstones.remove(key); // fresh content replaces the tombstone
            cache.put(key, new CacheEntry(data, clock.getAsLong()));
            while (cache.size() > maxEntries) {
                String eldest = cache.keySet().iterator().next();
                cache.remove(eldest); // evict least-recently-used
            }
        }

        /** v2 stale-on-error, narrowed by PITFALLS #8: a tombstoned entry
         *  is never served, because a purge means the content must go away. */
        private String serveStaleIfAllowed(String key) {
            if (tombstones.containsKey(key)) {
                return null;
            }
            CacheEntry entry = cache.get(key);
            if (entry != null
                    && clock.getAsLong() - entry.storedAt <= ttlMillis + staleWindowMillis) {
                staleServedCount++;
                return entry.value;
            }
            return null;
        }

        /** Try each shield in order; throw the last error when all fail. */
        private String fetchViaChain(ShieldFetch fetchOne) {
            OriginError lastError = null;
            for (int index = 0; index < shields.size(); index++) {
                try {
                    String data = fetchOne.run(shields.get(index));
                    if (index > 0) {
                        failoverCount++;
                    }
                    return data;
                } catch (OriginError error) {
                    lastError = error;
                }
            }
            throw lastError;
        }

        public String fetch(String path, String customerId, List<String> allowedParams) {
            String key = normalizeKey(path, customerId, allowedParams);

            String fresh = lookupFresh(key);
            if (fresh != null) {
                return fresh;
            }

            String normalizedPath = key.split(":", 2)[1];
            String data;
            try {
                data = fetchViaChain(shield -> shield.fetch(normalizedPath));
            } catch (OriginError error) {
                String stale = serveStaleIfAllowed(key);
                if (stale != null) {
                    return stale;
                }
                throw error;
            }
            if (data != null && !data.equals("COALESCED")) {
                store(key, data);
            }
            return data;
        }

        public String fetch(String path) {
            return fetch(path, "default", new ArrayList<>());
        }

        public void fetchBatch(String path, int count, List<String> results,
                               String customerId, List<String> allowedParams) {
            String key = normalizeKey(path, customerId, allowedParams);
            String fresh = lookupFresh(key);
            if (fresh != null) {
                for (int i = 0; i < count; i++) {
                    results.add(fresh);
                }
                return;
            }

            String normalizedPath = key.split(":", 2)[1];
            try {
                // The batch path fails over through the same shield chain
                // as fetch and fetchRange.
                fetchViaChain(shield -> {
                    shield.simulateConcurrentFetches(normalizedPath, count, results);
                    return null;
                });
            } catch (OriginError error) {
                String stale = serveStaleIfAllowed(key);
                if (stale != null) {
                    for (int i = 0; i < count; i++) {
                        results.add(stale);
                    }
                    return;
                }
                throw error;
            }
            if (!results.isEmpty() && results.get(0) != null) {
                store(key, results.get(0));
            }
        }

        /** PITFALLS #5: fetch only the chunks covering [start, end]. */
        public String fetchRange(String path, int start, int end,
                                 String customerId, List<String> allowedParams) {
            if (start < 0) {
                throw new IllegalArgumentException("start must be >= 0");
            }
            if (end < start) {
                throw new IllegalArgumentException("end must be >= start");
            }
            String baseKey = normalizeKey(path, customerId, allowedParams);
            String normalizedPath = baseKey.split(":", 2)[1];
            int firstChunk = start / chunkSize;
            int lastChunk = end / chunkSize;

            StringBuilder body = new StringBuilder();
            for (int index = firstChunk; index <= lastChunk; index++) {
                String chunkKey = baseKey + "#chunk-" + index;
                int chunkStart = index * chunkSize;
                int chunkEnd = chunkStart + chunkSize - 1;

                String fresh = lookupFresh(chunkKey);
                if (fresh != null) {
                    body.append(fresh);
                    continue;
                }

                final int cs = chunkStart;
                final int ce = chunkEnd;
                final int ci = index;
                String data;
                try {
                    data = fetchViaChain(shield -> {
                        String chunk = shield.fetchChunk(normalizedPath, ci, cs, ce);
                        if ("COALESCED".equals(chunk)) {
                            // Another request is mid-fetch on this chunk: take
                            // the bytes straight from the origin so the
                            // coalescing marker never leaks into the object.
                            return shield.fetchChunkUncoalesced(normalizedPath, cs, ce);
                        }
                        return chunk;
                    });
                } catch (OriginError error) {
                    String stale = serveStaleIfAllowed(chunkKey);
                    if (stale != null) {
                        body.append(stale);
                        continue;
                    }
                    throw error;
                }
                if (data == null) {
                    return null; // the object does not exist
                }
                if (data.isEmpty()) {
                    // Past the end of the object: never cache an empty chunk.
                    if (body.length() == 0) {
                        return null; // the range itself starts past EOF
                    }
                    break; // assemble only the chunks that exist
                }
                store(chunkKey, data);
                body.append(data);
            }

            int offset = start - firstChunk * chunkSize;
            if (offset >= body.length()) {
                return null; // the range begins past the end of the object
            }
            int length = end - start + 1;
            return body.substring(offset, Math.min(offset + length, body.length()));
        }

        public String fetchRange(String path, int start, int end) {
            return fetchRange(path, start, end, "default", new ArrayList<>());
        }

        /** PITFALLS #8: stamp an in-RAM tombstone that blocks reads
         *  immediately; the payload is reclaimed by drainReclaims().
         *  Chunk entries for the same object are tombstoned with it.
         *  Tombstones are stamped only for payloads resident at the edge,
         *  so purging a path that was never cached costs no memory. The
         *  shields' cached copies are invalidated too, or the next fetch
         *  would refill the edge with pre-purge bytes. */
        public void purge(String path, String customerId, List<String> allowedParams) {
            String key = normalizeKey(path, customerId, allowedParams);
            long now = clock.getAsLong();
            String chunkPrefix = key + "#chunk-";
            for (String cachedKey : new ArrayList<>(cache.keySet())) {
                if (cachedKey.equals(key) || cachedKey.startsWith(chunkPrefix)) {
                    tombstones.put(cachedKey, now);
                }
            }
            String normalizedPath = key.split(":", 2)[1];
            for (OriginShield shield : shields) {
                shield.invalidate(normalizedPath);
            }
        }

        /** Physically drop tombstoned payloads (the async reclaim step).
         *  Every processed tombstone is dropped - including one whose
         *  payload was already LRU-evicted - so the tombstone map stays
         *  bounded. Returns the reclaimed keys. */
        public List<String> drainReclaims() {
            List<String> reclaimed = new ArrayList<>();
            for (String key : new ArrayList<>(tombstones.keySet())) {
                if (cache.containsKey(key)) {
                    cache.remove(key);
                    reclaimed.add(key);
                }
                tombstones.remove(key);
            }
            return reclaimed;
        }
    }
}
