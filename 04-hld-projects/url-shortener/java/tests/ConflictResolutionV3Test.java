import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Tests for the v3-distributed VectorClock, ConflictResolver, VersionedUrlEntity,
 * SyncManager and AntiEntropyService (ConflictResolution.java). Compile against the
 * v3-distributed folder. The existing multi-version UrlShortenerTest.java is left as is.
 */
class ConflictResolutionV3Test {

    private static VectorClock clock(Object... pairs) {
        VectorClock c = new VectorClock();
        for (int i = 0; i < pairs.length; i += 2) {
            int n = (Integer) pairs[i + 1];
            for (int j = 0; j < n; j++) {
                c.increment((String) pairs[i]);
            }
        }
        return c;
    }

    private static void pause() {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static VersionedUrlEntity entity(String url, VectorClock clk) {
        VersionedUrlEntity e = new VersionedUrlEntity("code", url, "us", 1);
        for (Map.Entry<String, Long> en : clk.getClocks().entrySet()) {
            for (long i = 0; i < en.getValue(); i++) {
                e.getVectorClock().increment(en.getKey());
            }
        }
        return e;
    }

    @Test
    void testVectorClockIncrementAndMerge() {
        VectorClock a = clock("n1", 2, "n2", 1);
        VectorClock b = clock("n2", 3, "n3", 1);

        VectorClock merged = a.merge(b);

        Map<String, Long> m = merged.getClocks();
        assertEquals(3, m.size());
        assertEquals(Long.valueOf(2), m.get("n1"));
        assertEquals(Long.valueOf(3), m.get("n2"));
        assertEquals(Long.valueOf(1), m.get("n3"));
        // inputs are not changed
        assertEquals(Long.valueOf(1), a.getClocks().get("n2"));
        assertNull(a.getClocks().get("n3"));
    }

    @Test
    void testVectorClockGetClocksReturnsACopy() {
        VectorClock a = clock("n1", 1);
        a.getClocks().put("n1", 99L);
        assertEquals(Long.valueOf(1), a.getClocks().get("n1"));

        Map<String, Long> seed = new HashMap<>();
        seed.put("x", 4L);
        VectorClock fromMap = new VectorClock(seed);
        seed.put("x", 5L);
        assertEquals(Long.valueOf(4), fromMap.getClocks().get("x"));
    }

    @Test
    void testHappenedBeforeOrdering() {
        VectorClock empty = new VectorClock();
        VectorClock a1 = clock("a", 1);
        VectorClock a2 = clock("a", 2);
        VectorClock a1b1 = clock("a", 1, "b", 1);

        assertTrue(a1.happenedBefore(a2));
        assertFalse(a2.happenedBefore(a1));
        assertTrue(a1.happenedBefore(a1b1));
        assertFalse(a1b1.happenedBefore(a1));
        assertTrue(empty.happenedBefore(a1));
        assertFalse(a1.happenedBefore(empty));
        // equal clocks are not ordered either way
        assertFalse(a1.happenedBefore(clock("a", 1)));
        assertFalse(empty.happenedBefore(new VectorClock()));
    }

    @Test
    void testZeroEntriesDoNotCountAsHappenedAfter() {
        Map<String, Long> zero = new HashMap<>();
        zero.put("a", 0L);
        VectorClock zeroClock = new VectorClock(zero);
        VectorClock empty = new VectorClock();

        // a node at 0 is the same as a missing node: neither clock is before the other
        assertFalse(empty.happenedBefore(zeroClock));
        assertFalse(zeroClock.happenedBefore(empty));
        assertTrue(empty.isConcurrent(zeroClock));
    }

    @Test
    void testIsConcurrentOnlyWhenNeitherOrders() {
        VectorClock a = clock("a", 1);
        VectorClock b = clock("b", 1);

        assertTrue(a.isConcurrent(b));
        assertTrue(b.isConcurrent(a));
        assertTrue(a.isConcurrent(clock("a", 1)));
        assertFalse(a.isConcurrent(clock("a", 2)));
        assertFalse(clock("a", 2).isConcurrent(a));
    }

    @Test
    void testCausalOrderBeatsEveryStrategy() {
        for (ConflictResolutionStrategy strategy : ConflictResolutionStrategy.values()) {
            ConflictResolver resolver = new ConflictResolver(strategy);
            // the causally newer entity is created first, so it has the older timestamps
            VersionedUrlEntity newer = entity("https://new.example.com", clock("a", 2));
            pause();
            VersionedUrlEntity older = entity("https://old.example.com", clock("a", 1));

            assertSame(newer, resolver.resolve(older, newer));
            assertSame(newer, resolver.resolve(newer, older));
        }
    }

    @Test
    void testNullSidesReturnTheOther() {
        ConflictResolver resolver = new ConflictResolver(ConflictResolutionStrategy.LAST_WRITE_WINS);
        VersionedUrlEntity e = entity("https://a.example.com", clock("a", 1));

        assertSame(e, resolver.resolve(null, e));
        assertSame(e, resolver.resolve(e, null));
        assertNull(resolver.resolve(null, null));
    }

    @Test
    void testConcurrentWritesFollowTheStrategy() {
        VersionedUrlEntity first = entity("https://first.example.com", clock("a", 1));
        pause();
        VersionedUrlEntity second = entity("https://second.example.com", clock("b", 1));

        assertSame(second, new ConflictResolver(ConflictResolutionStrategy.LAST_WRITE_WINS).resolve(first, second));
        assertSame(second, new ConflictResolver(ConflictResolutionStrategy.LAST_WRITE_WINS).resolve(second, first));
        assertSame(first, new ConflictResolver(ConflictResolutionStrategy.FIRST_WRITE_WINS).resolve(first, second));
        assertSame(first, new ConflictResolver(ConflictResolutionStrategy.FIRST_WRITE_WINS).resolve(second, first));
        // current behavior: MERGE does not merge anything, it also keeps the later updatedAt
        assertSame(second, new ConflictResolver(ConflictResolutionStrategy.MERGE).resolve(first, second));
    }

    @Test
    void testWithUpdateKeepsFieldsAndIgnoresTheTimestampArgument() {
        VersionedUrlEntity e = entity("https://a.example.com", clock("a", 3));
        Instant ignored = Instant.parse("2001-01-01T00:00:00Z");

        VersionedUrlEntity updated = e.withUpdate(ignored, 7);

        assertNotSame(e, updated);
        assertEquals(7L, updated.getVersion());
        assertEquals(1L, e.getVersion());
        assertEquals("code", updated.getShortCode());
        assertEquals("https://a.example.com", updated.getLongUrl());
        assertEquals("us", updated.getOriginRegion());
        // current behavior: the passed timestamp is dropped and the vector clock starts empty
        assertTrue(updated.getUpdatedAt().isAfter(ignored));
        assertTrue(updated.getVectorClock().getClocks().isEmpty());
    }

    @Test
    void testSyncManagerIsAStubThatReturnsZero() {
        Map<String, RegionalService> services = new HashMap<>();
        SyncManager manager = new SyncManager("us", services,
                new ConflictResolver(ConflictResolutionStrategy.LAST_WRITE_WINS));

        assertEquals(0, manager.syncWithRegion("eu"));
        assertEquals(0, manager.fullSync());
    }

    @Test
    void testAntiEntropyServiceStopsWhenAsked() throws Exception {
        SyncManager manager = new SyncManager("us", new HashMap<String, RegionalService>(),
                new ConflictResolver(ConflictResolutionStrategy.FIRST_WRITE_WINS));
        AntiEntropyService service = new AntiEntropyService(manager, 5);
        Thread t = new Thread(service);
        t.start();
        Thread.sleep(30);
        service.stop();
        t.join(2000);
        assertFalse(t.isAlive());

        Thread interrupted = new Thread(new AntiEntropyService(manager, 60000));
        interrupted.start();
        Thread.sleep(30);
        interrupted.interrupt();
        interrupted.join(2000);
        assertFalse(interrupted.isAlive());
    }

    @Test
    void testStrategyEnumOrder() {
        ConflictResolutionStrategy[] values = ConflictResolutionStrategy.values();
        assertEquals(3, values.length);
        assertEquals(ConflictResolutionStrategy.LAST_WRITE_WINS, values[0]);
        assertEquals(ConflictResolutionStrategy.FIRST_WRITE_WINS, values[1]);
        assertEquals(ConflictResolutionStrategy.MERGE, values[2]);
    }
}
