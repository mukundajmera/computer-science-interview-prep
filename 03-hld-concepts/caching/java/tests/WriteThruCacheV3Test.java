package tests;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import v3_production.WriteThruCache;

/**
 * Tests for Caching v3 Production: the WriteThruCache track. The
 * unmarked CacheTest covers the happy paths; this marker-named suite
 * pins failure and ordering edges: source exceptions (which propagate,
 * unlike python v3 which swallows them), null loads, eviction order and
 * accounting, remove vs invalidate, expiry reloads and warm-up. Expiry
 * tests sleep past the TTL (safe direction). Every cache is shut down.
 */
public class WriteThruCacheV3Test {

    /** Counting in-memory source whose methods can be made to throw. */
    private static final class FakeSource implements WriteThruCache.DataSource<String, Integer> {
        final Map<String, Integer> store = new HashMap<>();
        final AtomicInteger getCalls = new AtomicInteger();
        boolean failGet = false;
        boolean failPut = false;

        public Integer get(String key) {
            getCalls.incrementAndGet();
            if (failGet) throw new RuntimeException("source down");
            return store.get(key);
        }

        public void put(String key, Integer value) {
            if (failPut) throw new RuntimeException("source down");
            store.put(key, value);
        }

        public void delete(String key) {
            store.remove(key);
        }
    }

    private final java.util.List<WriteThruCache<String, Integer>> caches = new java.util.ArrayList<>();

    private WriteThruCache<String, Integer> makeCache(FakeSource source, int capacity, int ttlSeconds) {
        WriteThruCache<String, Integer> cache = new WriteThruCache<>(capacity, ttlSeconds, source);
        caches.add(cache);
        return cache;
    }

    @AfterEach
    void shutdownAll() {
        for (WriteThruCache<String, Integer> c : caches) c.shutdown();
        caches.clear();
    }

    @Test
    void testSourceExceptionPropagatesOnGet() {
        FakeSource source = new FakeSource();
        source.failGet = true;
        WriteThruCache<String, Integer> cache = makeCache(source, 4, 60);
        // java v3 does not catch source failures on load (python v3 does)
        assertThrows(RuntimeException.class, () -> cache.get("k"));
        assertEquals(1, cache.stats().misses());
        assertEquals(0, cache.stats().loads());
    }

    @Test
    void testNullFromSourceIsNotCached() {
        FakeSource source = new FakeSource();
        WriteThruCache<String, Integer> cache = makeCache(source, 4, 60);
        assertNull(cache.get("absent"));
        assertNull(cache.get("absent"));
        assertEquals(2, source.getCalls.get());
        assertEquals(0, cache.stats().loads());
    }

    @Test
    void testPutWritesThroughAndCounts() {
        FakeSource source = new FakeSource();
        WriteThruCache<String, Integer> cache = makeCache(source, 4, 60);
        cache.put("k", 42);
        assertEquals(Integer.valueOf(42), source.store.get("k"));
        assertEquals(1, cache.stats().writeThrus());
    }

    @Test
    void testPutSurvivesWriteThroughFailure() {
        FakeSource source = new FakeSource();
        source.failPut = true;
        WriteThruCache<String, Integer> cache = makeCache(source, 4, 60);
        cache.put("k", 42);
        assertEquals(0, cache.stats().writeThrus());
        assertEquals(Integer.valueOf(42), cache.get("k")); // served from cache
        assertEquals(0, source.getCalls.get());
    }

    @Test
    void testEvictionPicksLeastRecentlyUsed() throws InterruptedException {
        // order pin: with distinct access times the LRU entry (b) is
        // the one evicted, not the recently read a
        FakeSource source = new FakeSource();
        WriteThruCache<String, Integer> cache = makeCache(source, 2, 60);
        cache.put("a", 1);
        Thread.sleep(20);
        cache.put("b", 2);
        Thread.sleep(20);
        cache.get("a");      // a is now most recently used
        Thread.sleep(20);
        cache.put("c", 3);   // must evict b
        assertEquals(1, cache.stats().evictions());
        source.getCalls.set(0);
        assertEquals(Integer.valueOf(2), cache.get("b")); // reloaded from source
        assertEquals(1, source.getCalls.get());
        // same re-put quirk as F449: the reload runs putInternal on a
        // full cache, so it evicts the then-LRU entry (a) before
        // caching b; pinned as current behavior
        assertEquals(2, cache.stats().evictions());
        assertEquals(Integer.valueOf(1), cache.get("a")); // reloaded too
        assertEquals(2, source.getCalls.get());
    }

    @Test
    void testEvictionDropsCacheButNotSource() {
        FakeSource source = new FakeSource();
        WriteThruCache<String, Integer> cache = makeCache(source, 1, 60);
        cache.put("a", 1);
        cache.put("b", 2); // evicts a (only entry)
        assertEquals(1, cache.stats().evictions());
        assertEquals(Integer.valueOf(1), source.store.get("a"));
        // a get for a reloads it from the source
        source.getCalls.set(0);
        assertEquals(Integer.valueOf(1), cache.get("a"));
        assertEquals(1, source.getCalls.get());
    }

    @Test
    void testRemoveDeletesSourceInvalidateDoesNot() {
        FakeSource source = new FakeSource();
        WriteThruCache<String, Integer> cache = makeCache(source, 4, 60);
        cache.put("r", 1);
        cache.put("i", 2);
        cache.remove("r");
        assertNull(source.store.get("r"));
        cache.invalidate("i");
        assertEquals(Integer.valueOf(2), source.store.get("i"));
        assertEquals(0, cache.size());
    }

    @Test
    void testExpiredEntryReloadsFromSource() throws InterruptedException {
        FakeSource source = new FakeSource();
        WriteThruCache<String, Integer> cache = makeCache(source, 4, 60);
        cache.put("k", 7, 10); // 10 ms TTL
        Thread.sleep(60);      // safely past expiry
        source.getCalls.set(0);
        assertEquals(Integer.valueOf(7), cache.get("k")); // source still holds the value
        assertEquals(1, source.getCalls.get());
        assertEquals(1, cache.stats().loads());
        // the reload must not write back through the source: writeThrus
        // is still only the 1 recorded by the put at the top of this test
        assertEquals(1, cache.stats().writeThrus());
    }

    @Test
    void testReputAtCapacityEvictsFirst() {
        // current behavior quirk: putInternal enforces capacity BEFORE
        // writing, so refreshing an existing key on a full cache evicts
        // the LRU entry (possibly the key being refreshed) and counts
        // an eviction. Pinned as observed; python v3 matches.
        FakeSource source = new FakeSource();
        WriteThruCache<String, Integer> cache = makeCache(source, 1, 60);
        cache.put("a", 1);
        cache.put("a", 2); // pure refresh, but evictions increments
        assertEquals(1, cache.stats().evictions());
        assertEquals(1, cache.size());
        assertEquals(Integer.valueOf(2), cache.get("a"));
    }

    @Test
    void testWarmUpLoadsEachKeyOnce() {
        FakeSource source = new FakeSource();
        source.store.put("x", 1);
        source.store.put("y", 2);
        WriteThruCache<String, Integer> cache = makeCache(source, 4, 60);
        cache.warmUp(List.of("x", "y", "absent"));
        assertEquals(2, cache.size());
        assertEquals(3, source.getCalls.get());
        assertEquals(2, cache.stats().loads());
    }
}
