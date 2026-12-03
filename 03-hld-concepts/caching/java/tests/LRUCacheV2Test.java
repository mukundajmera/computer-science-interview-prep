package tests;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;

import v2_realistic.LRUCache;

/**
 * Tests for Caching v2 Realistic: the LRUCache track. The unmarked
 * CacheTest covers the happy paths; this marker-named suite pins re-put
 * semantics, expiry accounting, loader edge cases and stat resets.
 * Expiry tests sleep past the TTL (safe direction: overshooting can only
 * make an entry more expired).
 */
public class LRUCacheV2Test {

    @Test
    void testReputExistingKeyNeverEvicts() {
        LRUCache<String, Integer> cache = new LRUCache<>(2, 0);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("a", 10); // refresh, not an insert
        assertEquals(2, cache.size());
        assertEquals(0, cache.getEvictions());
        assertEquals(Integer.valueOf(10), cache.get("a"));
    }

    @Test
    void testReputMakesKeyMostRecent() {
        LRUCache<String, Integer> cache = new LRUCache<>(2, 0);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("a", 10);  // a is now most recently used
        cache.put("c", 3);   // must evict b, not a
        assertNull(cache.get("b"));
        assertEquals(Integer.valueOf(10), cache.get("a"));
        assertEquals(Integer.valueOf(3), cache.get("c"));
    }

    @Test
    void testGetRefreshesRecency() {
        LRUCache<String, Integer> cache = new LRUCache<>(2, 0);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");      // a is now most recently used
        cache.put("c", 3);   // must evict b
        assertNull(cache.get("b"));
        assertEquals(Integer.valueOf(1), cache.get("a"));
    }

    @Test
    void testEvictionExactlyAtCapacity() {
        LRUCache<String, Integer> cache = new LRUCache<>(2, 0);
        cache.put("a", 1);
        cache.put("b", 2);
        // size == capacity must not evict; only the next insert does
        assertEquals(0, cache.getEvictions());
        cache.put("c", 3);
        assertEquals(1, cache.getEvictions());
    }

    @Test
    void testExpiredGetCountsMissAndDropsEntry() throws InterruptedException {
        LRUCache<String, Integer> cache = new LRUCache<>(4, 0);
        cache.put("k", 1, 10); // 10 ms TTL
        Thread.sleep(60);    // safely past expiry
        assertNull(cache.get("k"));
        assertEquals(1, cache.getMisses());
        assertEquals(0, cache.getHits());
        assertEquals(0, cache.size());
    }

    @Test
    void testCleanupRemovesOnlyExpired() throws InterruptedException {
        LRUCache<String, Integer> cache = new LRUCache<>(4, 0);
        cache.put("old", 1, 10);
        cache.put("fresh", 2); // default TTL 0: never expires
        Thread.sleep(60);
        cache.cleanup();
        assertEquals(1, cache.size());
        assertEquals(Integer.valueOf(2), cache.get("fresh"));
    }

    @Test
    void testLoaderReturningNullIsNotCached() {
        LRUCache<String, Integer> cache = new LRUCache<>(2, 0);
        AtomicInteger calls = new AtomicInteger();
        assertNull(cache.getOrCompute("k", () -> { calls.incrementAndGet(); return null; }));
        assertNull(cache.getOrCompute("k", () -> { calls.incrementAndGet(); return null; }));
        assertEquals(2, calls.get());
        assertEquals(0, cache.size());
    }

    @Test
    void testHitRateIsPercentageAndClearResets() {
        LRUCache<String, Integer> cache = new LRUCache<>(2, 0);
        cache.put("a", 1);
        cache.get("a");        // hit
        cache.get("missing");  // miss
        assertEquals(50.0, cache.getHitRate(), 0.001);
        cache.clear();
        assertEquals(0, cache.size());
        assertEquals(0, cache.getHits());
        assertEquals(0, cache.getMisses());
    }
}
