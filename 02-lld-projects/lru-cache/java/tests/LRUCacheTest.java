package v1_basic;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;


/**
 * Tests for the v1-basic LRU cache (LRUCache and CacheNode). The old file in this folder only asserted local variables.
 */
class LRUCacheTest {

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
        CacheNode<String, Integer> a = new CacheNode<>("a", 1);
        CacheNode<String, Integer> b = new CacheNode<>("b", 2);
        CacheNode<String, Integer> c = new CacheNode<>("c", 3);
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

    @Test
    void nodeHoldsKeyAndValue() {
        CacheNode<String, Integer> n = new CacheNode<>("k", 5);
        assertEquals("k", n.getKey());
        assertEquals(Integer.valueOf(5), n.getValue());
        n.setValue(6);
        assertEquals(Integer.valueOf(6), n.getValue());
        assertEquals("(k=6)", n.toString());
    }
}
