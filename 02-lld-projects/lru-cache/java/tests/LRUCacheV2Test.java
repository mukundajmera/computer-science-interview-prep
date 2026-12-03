package v2_extended;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;


/**
 * Tests for the v2-extended track: the LRU core (CacheEntry as node), CacheEntry, CacheStatistics and EvictionListener.
 */
class LRUCacheV2Test {

    private LRUCache<String, Integer> cache(int capacity) {
        return new LRUCache<>(capacity);
    }

    @Test
    void getMissReturnsNull() {
        LRUCache<String, Integer> c = cache(2);
        assertNull(c.get("nope"));
        assertEquals(0, c.size());
    }

    @Test
    void putThenGet() {
        LRUCache<String, Integer> c = cache(3);
        c.put("a", 1);
        c.put("b", 2);
        assertEquals(Integer.valueOf(1), c.get("a"));
        assertEquals(Integer.valueOf(2), c.get("b"));
        assertEquals(2, c.size());
        assertEquals(3, c.getCapacity());
    }

    @Test
    void evictsLeastRecentlyUsed() {
        LRUCache<String, Integer> c = cache(2);
        c.put("a", 1);
        c.put("b", 2);
        c.put("c", 3);
        assertFalse(c.containsKey("a"));
        assertTrue(c.containsKey("b"));
        assertTrue(c.containsKey("c"));
        assertEquals(2, c.size());
    }

    @Test
    void getRefreshesRecency() {
        LRUCache<String, Integer> c = cache(2);
        c.put("a", 1);
        c.put("b", 2);
        assertEquals(Integer.valueOf(1), c.get("a"));
        c.put("c", 3);
        assertTrue(c.containsKey("a"));
        assertFalse(c.containsKey("b"));
    }

    @Test
    void putOnExistingKeyUpdatesValueAndRefreshes() {
        LRUCache<String, Integer> c = cache(2);
        c.put("a", 1);
        c.put("b", 2);
        c.put("a", 9);
        assertEquals(2, c.size());
        c.put("c", 3);
        assertEquals(Integer.valueOf(9), c.get("a"));
        assertFalse(c.containsKey("b"));
    }

    @Test
    void containsKeyDoesNotRefresh() {
        LRUCache<String, Integer> c = cache(2);
        c.put("a", 1);
        c.put("b", 2);
        assertTrue(c.containsKey("a"));
        c.put("c", 3);
        assertFalse(c.containsKey("a"));
        assertTrue(c.containsKey("b"));
    }

    @Test
    void removeReturnsValueAndFreesASlot() {
        LRUCache<String, Integer> c = cache(2);
        c.put("a", 1);
        c.put("b", 2);
        assertEquals(Integer.valueOf(1), c.remove("a"));
        assertNull(c.remove("a"));
        assertEquals(1, c.size());
        c.put("c", 3);
        assertTrue(c.containsKey("b"));
        assertTrue(c.containsKey("c"));
        c.put("d", 4);
        assertEquals(2, c.size());
        assertFalse(c.containsKey("b"));
        assertTrue(c.containsKey("c"));
        assertTrue(c.containsKey("d"));
    }

    @Test
    void removeOfMissingKeyReturnsNull() {
        LRUCache<String, Integer> c = cache(2);
        assertNull(c.remove("x"));
        assertEquals(0, c.size());
    }

    @Test
    void clearEmptiesAndCacheIsReusable() {
        LRUCache<String, Integer> c = cache(2);
        c.put("a", 1);
        c.put("b", 2);
        c.clear();
        assertEquals(0, c.size());
        assertNull(c.get("a"));
        c.put("x", 7);
        c.put("y", 8);
        c.put("z", 9);
        assertEquals(2, c.size());
        assertFalse(c.containsKey("x"));
    }

    @Test
    void capacityBelowOneIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new LRUCache<String, Integer>(0));
        assertEquals("Capacity must be at least 1", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new LRUCache<String, Integer>(-5));
    }

    @Test
    void capacityOneKeepsOnlyTheNewest() {
        LRUCache<String, Integer> c = cache(1);
        c.put("a", 1);
        c.put("b", 2);
        assertEquals(1, c.size());
        assertNull(c.get("a"));
        assertEquals(Integer.valueOf(2), c.get("b"));
    }

    @Test
    void sizeNeverExceedsCapacityAndKeepsTheNewestKeys() {
        LRUCache<String, Integer> c = cache(3);
        for (int i = 1; i <= 8; i++) {
            c.put("k" + i, i);
            assertTrue(c.size() <= 3);
        }
        assertFalse(c.containsKey("k5"));
        assertTrue(c.containsKey("k6"));
        assertTrue(c.containsKey("k7"));
        assertTrue(c.containsKey("k8"));
    }

    @Test
    void nullKeyHandling() {
        LRUCache<String, Integer> c = cache(2);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> c.put(null, 1));
        assertEquals("Key cannot be null", e.getMessage());
        // Pinned as current behavior: get and containsKey accept null and just miss.
        assertNull(c.get(null));
        assertFalse(c.containsKey(null));
        assertEquals(0, c.size());
    }

    @Test
    void storedNullValueLooksLikeAMiss() {
        LRUCache<String, Integer> c = cache(2);
        // Pinned as current behavior: put accepts a null value, and get cannot tell it from a miss.
        c.put("k", null);
        assertTrue(c.containsKey("k"));
        assertNull(c.get("k"));
        assertEquals(1, c.size());
    }

    @Test
    void toStringListsMostRecentFirst() {
        LRUCache<String, Integer> c = cache(3);
        c.put("a", 1);
        c.put("b", 2);
        c.put("c", 3);
        c.get("a");
        assertEquals("LRUCache{capacity=3, size=3, order=[(a=1) -> (c=3) -> (b=2)]}", c.toString());
        assertEquals("LRUCache{capacity=3, size=0, order=[]}", new LRUCache<String, Integer>(3).toString());
    }

    // The package-private list used by the cache.
    @Test
    void listKeepsFrontToBackOrder() {
        DoublyLinkedList<String, Integer> l = new DoublyLinkedList<>();
        assertTrue(l.isEmpty());
        assertNull(l.removeLast());
        CacheEntry<String, Integer> a = new CacheEntry<>("a", 1);
        CacheEntry<String, Integer> b = new CacheEntry<>("b", 2);
        CacheEntry<String, Integer> c = new CacheEntry<>("c", 3);
        l.addToFront(a);
        l.addToFront(b);
        l.addToFront(c);
        assertEquals(3, l.size());
        assertEquals("[(c=3) -> (b=2) -> (a=1)]", l.toString());
        l.moveToFront(a);
        assertEquals("[(a=1) -> (c=3) -> (b=2)]", l.toString());
        assertSame(b, l.removeLast());
        l.remove(c);
        assertEquals("[(a=1)]", l.toString());
        assertEquals(1, l.size());
        assertSame(a, l.removeLast());
        assertTrue(l.isEmpty());
        assertNull(l.removeLast());
    }

    // ---- CacheEntry ----

    @Test
    void entryWithoutTtlNeverExpires() {
        CacheEntry<String, Integer> e = new CacheEntry<>("k", 1);
        assertEquals(-1, e.getExpiresAt());
        assertFalse(e.isExpired());
        assertEquals(-1, e.getRemainingTtlMs());
        assertEquals("k", e.getKey());
        assertEquals(Integer.valueOf(1), e.getValue());
        assertEquals(0, e.getAccessCount());
    }

    @Test
    void entryWithTtlReportsExpiryAndRemainingTime() {
        CacheEntry<String, Integer> e = new CacheEntry<>("k", 1, 60000);
        assertEquals(e.getCreatedAt() + 60000, e.getExpiresAt());
        assertFalse(e.isExpired());
        long left = e.getRemainingTtlMs();
        assertTrue(left > 0 && left <= 60000);
    }

    @Test
    void entryExpiresOnceTheDeadlineIsInThePast() {
        CacheEntry<String, Integer> e = new CacheEntry<>("k", 1, 60000);
        e.setExpiresAt(System.currentTimeMillis() - 1000);
        assertTrue(e.isExpired());
        assertEquals(0, e.getRemainingTtlMs());
        e.setExpiresAt(-1);
        assertFalse(e.isExpired());
        assertEquals(-1, e.getRemainingTtlMs());
        // Pinned as current behavior: an expiry of exactly 0 counts as "no expiry".
        e.setExpiresAt(0);
        assertFalse(e.isExpired());
        assertEquals(-1, e.getRemainingTtlMs());
    }

    @Test
    void zeroOrNegativeTtlMeansNoExpiry() {
        // Pinned as current behavior: ttl 0 or below is stored as "no expiry", not "already expired".
        assertEquals(-1, new CacheEntry<>("k", 1, 0).getExpiresAt());
        assertEquals(-1, new CacheEntry<>("k", 1, -50).getExpiresAt());
        assertFalse(new CacheEntry<>("k", 1, 0).isExpired());
    }

    @Test
    void touchCountsAccessesAndSetValueReplaces() {
        CacheEntry<String, Integer> e = new CacheEntry<>("k", 1);
        e.touch();
        e.touch();
        assertEquals(2, e.getAccessCount());
        e.setValue(4);
        assertEquals(Integer.valueOf(4), e.getValue());
        assertTrue(e.toString().contains("k"));
    }

    // ---- CacheStatistics ----

    @Test
    void statisticsStartAtZero() {
        CacheStatistics s = new CacheStatistics();
        assertEquals(0, s.getHits());
        assertEquals(0, s.getMisses());
        assertEquals(0, s.getEvictions());
        assertEquals(0, s.getExpirations());
        assertEquals(0, s.getPuts());
        assertEquals(0, s.getRemoves());
        assertEquals(0, s.getTotalRequests());
        assertEquals(0.0, s.getHitRatio(), 0.0);
    }

    @Test
    void statisticsCountEachEventSeparately() {
        CacheStatistics s = new CacheStatistics();
        s.recordHit();
        s.recordHit();
        s.recordHit();
        s.recordMiss();
        s.recordEviction();
        s.recordEviction();
        s.recordExpiration();
        s.recordPut();
        s.recordPut();
        s.recordPut();
        s.recordPut();
        s.recordRemove();
        assertEquals(3, s.getHits());
        assertEquals(1, s.getMisses());
        assertEquals(2, s.getEvictions());
        assertEquals(1, s.getExpirations());
        assertEquals(4, s.getPuts());
        assertEquals(1, s.getRemoves());
        assertEquals(4, s.getTotalRequests());
        assertEquals(0.75, s.getHitRatio(), 1e-9);
        assertEquals(0.25, s.getMissRatio(), 1e-9);
    }

    @Test
    void missRatioIsOneWithNoRequests() {
        // Pinned as current behavior: no requests gives hit ratio 0.0 and miss ratio 1.0.
        CacheStatistics s = new CacheStatistics();
        assertEquals(1.0, s.getMissRatio(), 0.0);
    }

    @Test
    void statisticsResetClearsEveryCounter() {
        CacheStatistics s = new CacheStatistics();
        s.recordHit();
        s.recordMiss();
        s.recordEviction();
        s.recordExpiration();
        s.recordPut();
        s.recordRemove();
        s.reset();
        assertEquals(0, s.getHits() + s.getMisses() + s.getEvictions()
                + s.getExpirations() + s.getPuts() + s.getRemoves());
        assertTrue(s.toString().contains("hits=0"));
    }

    @Test
    void statisticsToStringShowsPercent() {
        CacheStatistics s = new CacheStatistics();
        s.recordHit();
        s.recordMiss();
        assertTrue(s.toString().contains("hitRatio=50.00%"));
    }

    // ---- what v2 does not wire up ----

    @Test
    void cacheDoesNotUseEntriesStatisticsOrListener() throws Exception {
        // Pinned as current behavior: v2 LRUCache is the v1 logic with CacheEntry as the node.
        // It has no listener, statistics or TTL, so those classes stand alone.
        for (java.lang.reflect.Field f : LRUCache.class.getDeclaredFields()) {
            assertNotEquals(CacheStatistics.class, f.getType());
            assertNotEquals(EvictionListener.class, f.getType());
        }
        assertEquals(1, LRUCache.class.getConstructors().length);
        assertEquals(int.class, LRUCache.class.getConstructors()[0].getParameterTypes()[0]);
        for (java.lang.reflect.Method m : LRUCache.class.getDeclaredMethods()) {
            if (m.getName().toLowerCase().contains("listener")) {
                fail(m.getName());
            }
            if (m.getName().toLowerCase().contains("statistic")) {
                fail(m.getName());
            }
            if (m.getName().toLowerCase().contains("ttl")) {
                fail(m.getName());
            }
        }
    }

    @Test
    void evictionCauseHasFourValues() {
        assertEquals(4, EvictionListener.EvictionCause.values().length);
        assertNotNull(EvictionListener.EvictionCause.valueOf("CAPACITY"));
        assertNotNull(EvictionListener.EvictionCause.valueOf("EXPIRED"));
        assertNotNull(EvictionListener.EvictionCause.valueOf("EXPLICIT"));
        assertNotNull(EvictionListener.EvictionCause.valueOf("REPLACED"));
    }

    @Test
    void anEntryNeverExpiresInsideTheCache() {
        // Pinned as current behavior: the cache never reads isExpired, so a TTL-style entry is not honored.
        LRUCache<String, Integer> c = cache(2);
        c.put("a", 1);
        assertEquals(Integer.valueOf(1), c.get("a"));
    }
}
