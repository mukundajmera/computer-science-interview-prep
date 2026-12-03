package v3_optimized;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Tests for the v3-optimized ConcurrentLRUCache (segmented, one lock per segment). Integer keys land in segment key % segments.
 */
class LRUCacheV3Test {

    private ConcurrentLRUCache<Integer, String> cc(int capacity, int segments) {
        return new ConcurrentLRUCache<>(capacity, segments);
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertEquals("Capacity must be at least 1",
                assertThrows(IllegalArgumentException.class, () -> new ConcurrentLRUCache<Integer, String>(0, 2)).getMessage());
        assertEquals("Number of segments must be at least 1",
                assertThrows(IllegalArgumentException.class, () -> new ConcurrentLRUCache<Integer, String>(4, 0)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> new ConcurrentLRUCache<Integer, String>(-1));
    }

    @Test
    void defaultConstructorUsesSixteenSegments() throws Exception {
        ConcurrentLRUCache<Integer, String> c = new ConcurrentLRUCache<>(32);
        assertEquals(32, c.getCapacity());
        assertEquals(16, Array.getLength(segmentsOf(c)));
    }

    @Test
    void nullKeysAreRejectedByEveryKeyedOperation() {
        ConcurrentLRUCache<Integer, String> c = cc(4, 2);
        assertThrows(IllegalArgumentException.class, () -> c.get(null));
        assertThrows(IllegalArgumentException.class, () -> c.put(null, "x"));
        assertThrows(IllegalArgumentException.class, () -> c.remove(null));
        assertThrows(IllegalArgumentException.class, () -> c.containsKey(null));
        assertEquals(0, c.size());
    }

    @Test
    void oneSegmentBehavesLikeAPlainLru() {
        ConcurrentLRUCache<Integer, String> c = cc(2, 1);
        c.put(1, "a");
        c.put(2, "b");
        assertEquals("a", c.get(1));
        c.put(3, "c");
        assertTrue(c.containsKey(1));
        assertFalse(c.containsKey(2));
        assertEquals(2, c.size());
        assertEquals(1, c.getEvictions());
    }

    @Test
    void removedKeyFreesItsSlotForGood() {
        ConcurrentLRUCache<Integer, String> c = cc(2, 1);
        c.put(1, "a");
        c.put(2, "b");
        assertEquals("a", c.remove(1));
        c.put(3, "c");
        c.put(4, "d");
        assertEquals(2, c.size());
        assertFalse(c.containsKey(2));
        assertTrue(c.containsKey(3));
        assertTrue(c.containsKey(4));
        assertEquals(1, c.getEvictions());
    }

    @Test
    void putOnExistingKeyUpdatesWithoutEviction() {
        ConcurrentLRUCache<Integer, String> c = cc(2, 1);
        c.put(1, "a");
        c.put(2, "b");
        c.put(1, "z");
        assertEquals(2, c.size());
        assertEquals(0, c.getEvictions());
        c.put(3, "c");
        assertEquals("z", c.get(1));
        assertNull(c.get(2));
    }

    @Test
    void removeAndClear() {
        ConcurrentLRUCache<Integer, String> c = cc(6, 2);
        for (int i = 0; i < 4; i++) {
            c.put(i, "v" + i);
        }
        assertEquals("v1", c.remove(1));
        assertNull(c.remove(1));
        assertEquals(3, c.size());
        c.clear();
        assertEquals(0, c.size());
        assertNull(c.get(0));
        c.put(0, "again");
        assertEquals("again", c.get(0));
    }

    @Test
    void aCrowdedSegmentEvictsBeforeTheCacheIsFull() {
        // Pinned as current behavior: capacity 4 over 2 segments gives each segment 2 slots.
        // Keys 0, 2 and 4 all hash to segment 0, so key 0 is evicted at size 2 of 4.
        ConcurrentLRUCache<Integer, String> c = cc(4, 2);
        c.put(0, "a");
        c.put(2, "b");
        c.put(4, "c");
        assertEquals(2, c.size());
        assertFalse(c.containsKey(0));
        assertEquals(1, c.getEvictions());
    }

    @Test
    void segmentCapacityRoundsUpSoTotalCanExceedCapacity() {
        // Pinned as current behavior: capacity 10 over 4 segments gives 3 slots per segment (12 in all).
        ConcurrentLRUCache<Integer, String> c = cc(10, 4);
        for (int i = 0; i < 12; i++) {
            c.put(i, "v" + i);
        }
        assertEquals(10, c.getCapacity());
        assertEquals(12, c.size());
        assertEquals(0, c.getEvictions());
    }

    @Test
    void negativeAndMinValueKeysStillMapToASegment() {
        ConcurrentLRUCache<Integer, String> c = cc(8, 4);
        c.put(-1, "neg");
        c.put(Integer.MIN_VALUE, "min");
        assertEquals("neg", c.get(-1));
        assertEquals("min", c.get(Integer.MIN_VALUE));
        assertEquals(2, c.size());
    }

    @Test
    void statisticsCountHitsMissesAndEvictions() {
        ConcurrentLRUCache<Integer, String> c = cc(2, 1);
        assertEquals(0.0, c.getHitRatio(), 0.0);
        c.put(1, "a");
        c.get(1);
        c.get(1);
        c.get(9);
        c.put(2, "b");
        c.put(3, "c");
        assertEquals(2, c.getHits());
        assertEquals(1, c.getMisses());
        assertEquals(1, c.getEvictions());
        assertEquals(2.0 / 3.0, c.getHitRatio(), 1e-9);
        assertTrue(c.toString().contains("hits=2, misses=1, hitRatio=66.67%"));
    }

    @Test
    void containsKeyAndPutDoNotCountAsRequests() {
        ConcurrentLRUCache<Integer, String> c = cc(4, 2);
        c.put(1, "a");
        c.containsKey(1);
        c.containsKey(2);
        c.remove(1);
        assertEquals(0, c.getHits());
        assertEquals(0, c.getMisses());
    }

    @Test
    void resetStatisticsKeepsTheEntriesAndClearKeepsTheStatistics() {
        ConcurrentLRUCache<Integer, String> c = cc(2, 1);
        c.put(1, "a");
        c.get(1);
        c.get(5);
        c.put(2, "b");
        c.put(3, "c");
        c.clear();
        // Pinned as current behavior: clear empties the entries but leaves the counters alone.
        assertEquals(1, c.getHits());
        assertEquals(1, c.getMisses());
        assertEquals(1, c.getEvictions());
        c.put(7, "x");
        c.resetStatistics();
        assertEquals(0, c.getHits() + c.getMisses() + c.getEvictions());
        assertEquals("x", c.get(7));
    }

    @Test
    void concurrentWritersOfDistinctKeysAreAllKept() throws Exception {
        final int threads = 8;
        final int per = 200;
        ConcurrentLRUCache<Integer, String> c = cc(threads * per * 2, 4);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        Thread[] ts = new Thread[threads];
        for (int t = 0; t < threads; t++) {
            final int base = t * per;
            ts[t] = new Thread(() -> {
                ready.countDown();
                try {
                    go.await();
                } catch (InterruptedException e) {
                    return;
                }
                for (int i = 0; i < per; i++) {
                    c.put(base + i, "v");
                }
            });
            ts[t].start();
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        go.countDown();
        for (Thread t : ts) {
            t.join(10000);
        }
        assertEquals(threads * per, c.size());
    }

    @Test
    void concurrentReadersCountEveryRequest() throws Exception {
        final int threads = 6;
        final int per = 300;
        ConcurrentLRUCache<Integer, String> c = cc(64, 4);
        c.put(1, "hit");
        CountDownLatch go = new CountDownLatch(1);
        Thread[] ts = new Thread[threads];
        for (int t = 0; t < threads; t++) {
            ts[t] = new Thread(() -> {
                try {
                    go.await();
                } catch (InterruptedException e) {
                    return;
                }
                for (int i = 0; i < per; i++) {
                    c.get(1);
                    c.get(2);
                }
            });
            ts[t].start();
        }
        go.countDown();
        for (Thread t : ts) {
            t.join(10000);
        }
        assertEquals(threads * per, c.getHits());
        assertEquals(threads * per, c.getMisses());
    }

    @Test
    void everyOperationWaitsForItsSegmentLock() throws Exception {
        String[] names = {"get", "put", "remove", "containsKey", "size", "clear",
                "getHits", "getMisses", "getEvictions", "resetStatistics"};
        for (String name : names) {
            ConcurrentLRUCache<Integer, String> c = cc(8, 2);
            c.put(0, "even");
            ReentrantLock lock = segmentLock(c, 0);
            CountDownLatch done = new CountDownLatch(1);
            Thread t = new Thread(() -> {
                run(c, name);
                done.countDown();
            });
            lock.lock();
            try {
                t.start();
                if (done.await(200, TimeUnit.MILLISECONDS)) {
                    fail(name + " ran without the segment lock");
                }
            } finally {
                lock.unlock();
            }
            if (!done.await(5, TimeUnit.SECONDS)) {
                fail(name + " never finished");
            }
            t.join(5000);
        }
    }

    @Test
    void anOperationOnAnotherSegmentIsNotBlocked() throws Exception {
        ConcurrentLRUCache<Integer, String> c = cc(8, 2);
        ReentrantLock lock = segmentLock(c, 0);
        AtomicInteger result = new AtomicInteger();
        CountDownLatch done = new CountDownLatch(1);
        Thread t = new Thread(() -> {
            c.put(1, "odd");
            result.set(c.get(1).length());
            done.countDown();
        });
        lock.lock();
        try {
            t.start();
            if (!done.await(5, TimeUnit.SECONDS)) {
                fail("segment 1 should not wait for segment 0");
            }
        } finally {
            lock.unlock();
        }
        t.join(5000);
        assertEquals(3, result.get());
    }

    private static void run(ConcurrentLRUCache<Integer, String> c, String name) {
        switch (name) {
            case "get": c.get(0); break;
            case "put": c.put(0, "x"); break;
            case "remove": c.remove(0); break;
            case "containsKey": c.containsKey(0); break;
            case "size": c.size(); break;
            case "clear": c.clear(); break;
            case "getHits": c.getHits(); break;
            case "getMisses": c.getMisses(); break;
            case "getEvictions": c.getEvictions(); break;
            default: c.resetStatistics(); break;
        }
    }

    private static Object segmentsOf(ConcurrentLRUCache<?, ?> c) throws Exception {
        Field f = ConcurrentLRUCache.class.getDeclaredField("segments");
        f.setAccessible(true);
        return f.get(c);
    }

    private static ReentrantLock segmentLock(ConcurrentLRUCache<?, ?> c, int index) throws Exception {
        Object seg = Array.get(segmentsOf(c), index);
        Field f = seg.getClass().getDeclaredField("lock");
        f.setAccessible(true);
        return (ReentrantLock) f.get(seg);
    }

    @Test
    void v3ListsAreSeparateCopiesOfTheV1Shape() {
        DoublyLinkedListV3<String, Integer> l = new DoublyLinkedListV3<>();
        assertTrue(l.isEmpty());
        assertNull(l.removeLast());
        CacheNodeV3<String, Integer> a = new CacheNodeV3<>("a", 1);
        CacheNodeV3<String, Integer> b = new CacheNodeV3<>("b", 2);
        l.addToFront(a);
        l.addToFront(b);
        l.moveToFront(a);
        assertEquals(2, l.size());
        assertSame(b, l.removeLast());
        l.remove(a);
        assertTrue(l.isEmpty());
        assertEquals("(a=1)", a.toString());
        a.setValue(5);
        assertEquals(Integer.valueOf(5), a.getValue());
    }
}
