package metrics.v1;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/** Tests the REAL v1 core in java/v1-basic (no local fakes). */
class MetricsLeaderboardServiceTest {

    private InMemoryMetricsLeaderboardService newService() {
        AtomicLong clock = new AtomicLong(1_000_000L);
        return new InMemoryMetricsLeaderboardService(60_000L, clock::incrementAndGet);
    }

    @Test
    void testIngestAggregatesRepeatedPointsPerActor() {
        InMemoryMetricsLeaderboardService svc = newService();
        svc.ingestPoint("views", "actor1", 10.0, 1_000L);
        svc.ingestPoint("views", "actor1", 5.0, 2_000L);
        LeaderboardSnapshot snap = svc.getSnapshot("views", 10);
        assertEquals(1, snap.entries().size());
        assertEquals(15.0, snap.entries().get(0).score());   // summed, not last-write
        assertEquals(2_000L, snap.entries().get(0).updatedAtMs());
        assertEquals("views", snap.leaderboardId());
    }

    @Test
    void testRankingOrderAndTieBreak() {
        InMemoryMetricsLeaderboardService svc = newService();
        svc.ingestPoint("views", "bob", 20.0, 1_000L);
        svc.ingestPoint("views", "amy", 20.0, 1_001L);
        svc.ingestPoint("views", "zoe", 5.0, 1_002L);
        List<LeaderboardEntry> top = svc.getSnapshot("views", 10).entries();
        assertEquals(List.of("amy", "bob", "zoe"),
                top.stream().map(LeaderboardEntry::actorId).collect(Collectors.toList()));  // score desc, id asc
    }

    @Test
    void testSnapshotRespectsLimit() {
        InMemoryMetricsLeaderboardService svc = newService();
        svc.ingestPoint("views", "a", 1.0, 1_000L);
        svc.ingestPoint("views", "b", 2.0, 1_001L);
        assertEquals(1, svc.getSnapshot("views", 1).entries().size());
        assertTrue(svc.getSnapshot("views", 0).entries().isEmpty());
    }

    @Test
    void testTumblingWindowsSplitPoints() {
        InMemoryMetricsLeaderboardService svc = newService();
        svc.ingestPoint("views", "a", 10.0, 59_999L);   // window [0, 60000)
        svc.ingestPoint("views", "a", 20.0, 60_000L);   // window [60000, 120000)
        svc.ingestPoint("views", "b", 5.0, 60_001L);    // same second window

        List<WindowRollup> rollups = svc.queryRollups("views", 0L, 120_000L);
        assertEquals(2, rollups.size());
        assertEquals(0L, rollups.get(0).windowStartMs());
        assertEquals(10.0, rollups.get(0).totalValue());
        assertEquals(1, rollups.get(0).pointCount());
        assertEquals(60_000L, rollups.get(1).windowStartMs());
        assertEquals(25.0, rollups.get(1).totalValue());  // both actors summed
        assertEquals(2, rollups.get(1).pointCount());
        // leaderboard still aggregates across windows
        assertEquals(30.0, svc.getSnapshot("views", 10).entries().get(0).score());
    }

    @Test
    void testQueryRollupsRangeFilter() {
        InMemoryMetricsLeaderboardService svc = newService();
        svc.ingestPoint("views", "a", 1.0, 0L);
        svc.ingestPoint("views", "a", 2.0, 60_000L);
        svc.ingestPoint("views", "a", 3.0, 120_000L);
        List<WindowRollup> rollups = svc.queryRollups("views", 60_000L, 120_000L);
        assertEquals(1, rollups.size());
        assertEquals(60_000L, rollups.get(0).windowStartMs());
        assertTrue(svc.queryRollups("views", 500_000L, 600_000L).isEmpty());
    }

    @Test
    void testNegativeTimestampLandsInFloorWindow() {
        InMemoryMetricsLeaderboardService svc = newService();
        svc.ingestPoint("views", "a", 7.0, -1L);  // floorMod -> window [-60000, 0)
        List<WindowRollup> rollups = svc.queryRollups("views", -60_000L, 0L);
        assertEquals(1, rollups.size());
        assertEquals(-60_000L, rollups.get(0).windowStartMs());
    }

    @Test
    void testProjectionContract() {
        InMemoryMetricsLeaderboardService svc = newService();
        svc.recordResult("lb", "actor1", 3.0, 1_000L);
        svc.recordResult("lb", "actor2", 9.0, 1_001L);
        assertEquals("actor2", svc.topK("lb", 1).get(0).actorId());
        assertEquals(2, svc.snapshot("lb", 10).entries().size());
    }

    @Test
    void testEmptySnapshot() {
        InMemoryMetricsLeaderboardService svc = newService();
        LeaderboardSnapshot snap = svc.getSnapshot("nope", 10);
        assertEquals("nope", snap.leaderboardId());
        assertTrue(snap.entries().isEmpty());
    }
}
