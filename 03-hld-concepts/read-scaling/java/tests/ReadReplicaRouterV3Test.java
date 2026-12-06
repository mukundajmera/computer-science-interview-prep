package v3_optimized;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ReadReplicaRouterV3Test {

    private ReadReplicaRouter router;

    @BeforeEach
    public void setUp() {
        router = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2"), 5000);
    }

    @Test
    public void testWritesAlwaysGoToPrimary() {
        assertEquals("primary-db", router.routeWrite("user1"));
        assertEquals("primary-db", router.routeWrite("user2"));
    }

    @Test
    public void testReadsLoadBalanceAcrossHealthyReplicas() {
        Set<String> routed = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            routed.add(router.routeRead("user-read-only"));
        }
        assertTrue(routed.contains("replica-1"));
        assertTrue(routed.contains("replica-2"));
        assertFalse(routed.contains("primary-db"));
    }

    @Test
    public void testEvictionOnUnhealthyReplica() {
        router.updateReplicaHealth("replica-1", false);
        Set<String> routed = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            routed.add(router.routeRead("user-read-only"));
        }
        assertTrue(routed.contains("replica-2"));
        assertFalse(routed.contains("replica-1"));
        assertFalse(routed.contains("primary-db"));

        // If all replicas unhealthy, fallback to primary
        router.updateReplicaHealth("replica-2", false);
        assertEquals("primary-db", router.routeRead("user-read-only"));
    }

    @Test
    public void testEvictionOnHighLag() {
        router.updateReplicaLag("replica-1", 6000); // Exceeds maxLagMs of 5000
        Set<String> routed = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            routed.add(router.routeRead("user-read-only"));
        }
        assertTrue(routed.contains("replica-2"));
        assertFalse(routed.contains("replica-1"));

        // Exceed on both, fallback to primary
        router.updateReplicaLag("replica-2", 7000);
        assertEquals("primary-db", router.routeRead("user-read-only"));
    }

    @Test
    public void testReadYourOwnWrites() {
        router.setMockTime(1000);
        router.routeWrite("user1"); // user1 writes at t=1000
        // v3: both replicas have replayed user1's write, so only the time-based check applies here
        router.updateReplayPosition("replica-1", 1);
        router.updateReplayPosition("replica-2", 1);

        router.setMockTime(1500); // Time elapsed = 500ms

        // replica-1 lag is 600ms (> elapsed 500ms). It's too stale for user1!
        router.updateReplicaLag("replica-1", 600);
        // replica-2 lag is 200ms (< elapsed 500ms). It's fresh enough for user1!
        router.updateReplicaLag("replica-2", 200);

        // routeRead for user1 should strictly route to replica-2
        Set<String> routed = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            routed.add(router.routeRead("user1"));
        }
        assertTrue(routed.contains("replica-2"));
        assertFalse(routed.contains("replica-1"));
        assertFalse(routed.contains("primary-db"));

        // user2 hasn't written, can read from both
        Set<String> routedUser2 = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            routedUser2.add(router.routeRead("user2"));
        }
        assertTrue(routedUser2.contains("replica-1"));
        assertTrue(routedUser2.contains("replica-2"));
    }

    @Test
    public void testLeastLagPicksTheSmallestLagReplica() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2", "replica-3"), 5000, ReadReplicaRouter.LEAST_LAG);
        r.updateReplicaLag("replica-1", 100);
        r.updateReplicaLag("replica-2", 50);
        r.updateReplicaLag("replica-3", 200);
        for (int i = 0; i < 3; i++) {
            assertEquals("replica-2", r.routeRead("user"));
        }
    }

    @Test
    public void testLeastLagSkipsAnUnhealthyReplica() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2"), 5000, ReadReplicaRouter.LEAST_LAG);
        r.updateReplicaLag("replica-1", 10);
        r.updateReplicaLag("replica-2", 900);
        r.updateReplicaHealth("replica-1", false);
        assertEquals("replica-2", r.routeRead("user"));
    }

    @Test
    public void testLeastLagTieKeepsListOrder() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2"), 5000, ReadReplicaRouter.LEAST_LAG);
        r.updateReplicaLag("replica-1", 100);
        r.updateReplicaLag("replica-2", 100);
        assertEquals("replica-1", r.routeRead("user"));
    }

    @Test
    public void testLeastLagRespectsMaxLag() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2"), 100, ReadReplicaRouter.LEAST_LAG);
        r.updateReplicaLag("replica-1", 5000); // over the threshold: not eligible
        r.updateReplicaLag("replica-2", 90);
        assertEquals("replica-2", r.routeRead("user"));
        r.updateReplicaLag("replica-2", 5000);
        assertEquals("primary-db", r.routeRead("user"));
    }

    @Test
    public void testUnknownStrategyThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000, "bogus"));
    }

    @Test
    public void testRoundRobinIsTheDefault() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2"), 5000);
        Set<String> routed = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            routed.add(r.routeRead("user"));
        }
        assertTrue(routed.contains("replica-1"));
        assertTrue(routed.contains("replica-2"));
    }

    @Test
    public void testReplicaDefaultsToZeroLag() {
        assertEquals(0, router.getReplicas().get(0).getLagMs());
    }

    @Test
    public void testGetReplicasReturnsAnUnmodifiableList() {
        assertEquals(2, router.getReplicas().size());
        assertEquals("replica-1", router.getReplicas().get(0).getId());
        assertThrows(UnsupportedOperationException.class,
            () -> router.getReplicas().add(new ReadReplicaRouter.Replica("replica-3")));
    }

    @Test
    public void testRoundRobinStartsWithTheFirstReplica() {
        assertEquals("replica-1", router.routeRead("user"));
        assertEquals("replica-2", router.routeRead("user"));
        assertEquals("replica-1", router.routeRead("user"));
    }

    @Test
    public void testRealClockWhenNoMockTimeSet() {
        assertTrue(router.now() > 1000000000000L);
    }

    @Test
    public void testReplicaAtExactlyMaxLagStaysEligible() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 100);
        r.updateReplicaLag("replica-1", 100);
        assertEquals("replica-1", r.routeRead("user"));
        r.updateReplicaLag("replica-1", 101);
        assertEquals("primary-db", r.routeRead("user"));
    }

    @Test
    public void testRyowSkipsAReplicaWhoseLagEqualsTheElapsedTime() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000);
        r.setMockTime(1000);
        r.routeWrite("user");
        r.updateReplayPosition("replica-1", 1); // v3: caught up, so only the time-based check applies here
        r.setMockTime(1600); // elapsed = 600
        r.updateReplicaLag("replica-1", 600);
        assertEquals("primary-db", r.routeRead("user"));
        r.updateReplicaLag("replica-1", 599);
        assertEquals("replica-1", r.routeRead("user"));
    }

    @Test
    public void testWriteTokenIncrementsPerWrite() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000);
        r.routeWrite("user1");
        assertEquals(1, r.writeToken("user1"));
        r.routeWrite("user1");
        assertEquals(2, r.writeToken("user1"));
        r.routeWrite("user2");
        assertEquals(3, r.writeToken("user2"));
        assertEquals(0, r.writeToken("user3"));
    }

    @Test
    public void testReadAfterWriteWaitsForAReplicaToCatchUp() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000);
        r.setMockTime(1000);
        r.routeWrite("user");
        r.setMockTime(9000); // past the time-based freshness check
        assertEquals("primary-db", r.routeRead("user"));
        r.updateReplayPosition("replica-1", 1);
        assertEquals("replica-1", r.routeRead("user"));
    }

    @Test
    public void testReplicaAtExactlyTheTokenIsEligible() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2"), 5000);
        r.setMockTime(1000);
        r.routeWrite("user");
        r.routeWrite("user");
        r.setMockTime(9000);
        r.updateReplayPosition("replica-1", 1); // behind token 2
        r.updateReplayPosition("replica-2", 2); // exactly at token 2
        assertEquals("replica-2", r.routeRead("user"));
    }

    @Test
    public void testASecondWriteRequiresCatchingUpAgain() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000);
        r.setMockTime(1000);
        r.routeWrite("user");
        r.setMockTime(9000);
        r.updateReplayPosition("replica-1", 1);
        assertEquals("replica-1", r.routeRead("user"));
        r.routeWrite("user");
        r.setMockTime(20000);
        assertEquals("primary-db", r.routeRead("user"));
        r.updateReplayPosition("replica-1", 2);
        assertEquals("replica-1", r.routeRead("user"));
    }

    @Test
    public void testUsersWithoutWritesAreUnaffectedByTokens() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000);
        r.setMockTime(1000);
        r.routeWrite("writer");
        r.setMockTime(9000);
        assertEquals("replica-1", r.routeRead("reader"));
        assertEquals("primary-db", r.routeRead("writer"));
    }

    @Test
    public void testTokenCheckComposesWithLeastLag() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1", "replica-2"), 5000, ReadReplicaRouter.LEAST_LAG);
        r.setMockTime(1000);
        r.routeWrite("user");
        r.setMockTime(9000);
        r.updateReplicaLag("replica-1", 5);
        r.updateReplicaLag("replica-2", 50);
        r.updateReplayPosition("replica-2", 1); // only replica-2 caught up
        assertEquals("replica-2", r.routeRead("user"));
        r.updateReplayPosition("replica-1", 1);
        assertEquals("replica-1", r.routeRead("user")); // now the lower-lag replica wins
    }

    @Test
    public void testUpdateReplayPositionIgnoresAnUnknownReplica() {
        ReadReplicaRouter r = new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000);
        r.setMockTime(1000);
        r.routeWrite("user");
        r.setMockTime(9000);
        r.updateReplayPosition("ghost", 99);
        assertEquals("primary-db", r.routeRead("user"));
    }

    @Test
    public void testStrategyNamesAreExact() {
        new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000, "round_robin");
        new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000, "least_lag");
        assertThrows(IllegalArgumentException.class,
            () -> new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000, "round-robin"));
        assertThrows(IllegalArgumentException.class,
            () -> new ReadReplicaRouter("primary-db", Arrays.asList("replica-1"), 5000, "least-lag"));
    }

    @Test
    public void testMockTimeMinusOneMeansTheRealClock() {
        router.setMockTime(-1);
        assertTrue(router.now() > 1000000000000L);
    }

    private static void setRoundRobinCounter(ReadReplicaRouter router, int value) throws Exception {
        java.lang.reflect.Field field = ReadReplicaRouter.class.getDeclaredField("rrIndex");
        field.setAccessible(true);
        ((java.util.concurrent.atomic.AtomicInteger) field.get(router)).set(value);
    }

    @Test
    public void testRoundRobinCounterAtIntegerMinValueStillRoutes() throws Exception {
        ReadReplicaRouter three = new ReadReplicaRouter(
                "primary-db", Arrays.asList("replica-1", "replica-2", "replica-3"), 5000);
        setRoundRobinCounter(three, Integer.MIN_VALUE);
        // floorMod(MIN_VALUE, 3) = 1, then 2, then 0 (hand worked: 2^31 = 3 * 715827882 + 2).
        assertEquals("replica-2", three.routeRead("user1"));
        assertEquals("replica-3", three.routeRead("user1"));
        assertEquals("replica-1", three.routeRead("user1"));
    }

    @Test
    public void testRoundRobinCounterWrapsPastIntegerMaxValueWithoutFailing() throws Exception {
        ReadReplicaRouter three = new ReadReplicaRouter(
                "primary-db", Arrays.asList("replica-1", "replica-2", "replica-3"), 5000);
        setRoundRobinCounter(three, Integer.MAX_VALUE);
        // MAX_VALUE mod 3 = 1, and the wrapped counter MIN_VALUE also maps to 1.
        assertEquals("replica-2", three.routeRead("user1"));
        assertEquals("replica-2", three.routeRead("user1"));
        assertEquals("replica-3", three.routeRead("user1"));
    }
}
