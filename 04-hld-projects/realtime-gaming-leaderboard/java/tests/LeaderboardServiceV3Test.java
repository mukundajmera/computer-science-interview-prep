import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class LeaderboardServiceV3Test {

    // ------------------------------------------------------------------
    // v1/v2 parity tests: same scenarios as LeaderboardServiceV2Test,
    // run against v3.
    // ------------------------------------------------------------------

    @Test
    public void testZincrbyScoreUpdate() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        service.incrementScore("user1", 50, 1000);
        service.incrementScore("user2", 30, 1001);

        assertEquals(50, service.getScore("user1"));
        service.incrementScore("user1", 20, 1002);
        assertEquals(70, service.getScore("user1"));
        assertEquals(30, service.getScore("user2"));
    }

    @Test
    public void testTop10PlayersOrder() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        for (int i = 0; i < 15; i++) {
            service.incrementScore("user" + i, (i + 1) * 10, 1000 + i);
        }

        List<SkipListSortedSetV3.Entry> top10 = service.getTopK(10);
        assertEquals(10, top10.size());
        assertEquals("user14", top10.get(0).userId);
        assertEquals(150, top10.get(0).score);
        assertEquals("user5", top10.get(9).userId);
        assertEquals(60, top10.get(9).score);
    }

    @Test
    public void testUserRankAndSurroundingPlayers() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        for (int i = 0; i < 10; i++) {
            service.incrementScore("user" + i, (i + 1) * 100, 1000 + i);
        }

        assertEquals(1, service.getRank("user9"));
        assertEquals(5, service.getRank("user5"));
        assertEquals(10, service.getRank("user0"));
        assertEquals(-1, service.getRank("ghost"));

        List<SkipListSortedSetV3.Entry> window = service.getRelativeWindow("user5", 2);
        List<String> ids = new ArrayList<>();
        for (SkipListSortedSetV3.Entry e : window) {
            ids.add(e.userId);
        }
        assertEquals(Arrays.asList("user7", "user6", "user5", "user4", "user3"), ids);
    }

    @Test
    public void testScoreRangeSharding() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        service.incrementScore("low", 50, 1000);      // bucket 0
        service.incrementScore("mid", 150, 1001);     // bucket 100
        service.incrementScore("high", 2500, 1002);   // bucket 2000

        assertEquals(1, service.getRank("high"));
        assertEquals(2, service.getRank("mid"));
        assertEquals(3, service.getRank("low"));

        List<SkipListSortedSetV3.Entry> top2 = service.getTopK(2);
        assertEquals("high", top2.get(0).userId);
        assertEquals("mid", top2.get(1).userId);
    }

    @Test
    public void testTieBreakingByTimestamp() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        service.incrementScore("alice", 100, 1000);  // scored first
        service.incrementScore("bob", 100, 2000);    // same score, later

        List<SkipListSortedSetV3.Entry> top2 = service.getTopK(2);
        assertEquals("alice", top2.get(0).userId, "earlier timestamp wins the tie");
        assertEquals("bob", top2.get(1).userId);
        assertEquals(1, service.getRank("alice"));
        assertEquals(2, service.getRank("bob"));
    }

    @Test
    public void testMaxIncrementRejectsCheat() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, 500, 1, null, null);
        assertTrue(service.incrementScore("user1", 100, 1000));
        assertFalse(service.incrementScore("user1", 999999, 1001));

        assertEquals(100, service.getScore("user1"), "rejected increment never lands");
        assertEquals(1, service.getSuspiciousRejected());
    }

    @Test
    public void testRejectedUpdateNeverLogged() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, 500, 1, null, null);
        service.incrementScore("user1", 100, 1000);
        service.incrementScore("user1", 999999, 1001);

        assertEquals(1, service.getEventLog().size(), "only the accepted update is durable");
    }

    @Test
    public void testValidationDisabledByDefaultParity() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        assertTrue(service.incrementScore("user1", 999999, 1000));
        assertEquals(999999, service.getScore("user1"));
        assertEquals(0, service.getSuspiciousRejected());
    }

    @Test
    public void testEventLogRecordsAllAcceptedUpdates() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, 500, 1, null, null);
        service.incrementScore("user1", 100, 1000);
        service.incrementScore("user2", 200, 1001);
        service.incrementScore("user1", 50, 1002);

        List<LeaderboardServiceV3.ScoreEvent> log = service.getEventLog();
        assertEquals(3, log.size());
        assertEquals("user1", log.get(0).userId);
        assertEquals(100, log.get(0).scoreIncrement);
        assertEquals(1000, log.get(0).timestamp);
        assertEquals("user2", log.get(1).userId);
        assertEquals("user1", log.get(2).userId);
        assertEquals(50, log.get(2).scoreIncrement);
    }

    @Test
    public void testReplayRebuildsIdenticalState() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, 500, 1, null, null);
        service.incrementScore("user1", 150, 1000);
        service.incrementScore("user2", 250, 1001);
        service.incrementScore("user1", 100, 1002);
        service.incrementScore("user3", 50, 1003);

        LeaderboardServiceV3 fresh = new LeaderboardServiceV3(100, 500, 1, null, null);
        fresh.replayLog(service.getEventLog());

        assertEquals(service.getTopK(3).get(0).userId, fresh.getTopK(3).get(0).userId);
        assertEquals(service.getRank("user1"), fresh.getRank("user1"));
        assertEquals(250, fresh.getScore("user2"));
        assertEquals(service.getEventLog().size(), fresh.getEventLog().size());
    }

    @Test
    public void testReplayIntoCorruptedServiceRecovers() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        service.incrementScore("user1", 100, 1000);
        service.incrementScore("user2", 200, 1001);
        List<LeaderboardServiceV3.ScoreEvent> log = service.getEventLog();

        // Simulated crash: the log survives, then a rogue write lands.
        service.incrementScore("rogue", 999, 2000);

        service.replayLog(log);
        assertNull(service.getScore("rogue"));
        assertEquals(1, service.getRank("user2"));
        assertEquals(2, service.getRank("user1"));
    }

    @Test
    public void testSubdivisionPreservesGlobalOrder() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 4, null, null);
        for (int i = 0; i < 50; i++) {
            service.incrementScore("user" + i, (i % 10) * 10, 1000 + i);
        }

        List<SkipListSortedSetV3.Entry> top10 = service.getTopK(10);
        for (int i = 1; i < top10.size(); i++) {
            assertTrue(top10.get(i - 1).score >= top10.get(i).score,
                    "scatter-gather keeps global order");
        }
        for (int i = 0; i < 50; i++) {
            assertNotEquals(-1, service.getRank("user" + i));
        }
    }

    @Test
    public void testSubdivisionRelativeWindowMatchesPlain() {
        LeaderboardServiceV3 subdivided = new LeaderboardServiceV3(100, null, 4, null, null);
        LeaderboardServiceV3 plain = new LeaderboardServiceV3(100, null, 1, null, null);
        for (int i = 0; i < 30; i++) {
            subdivided.incrementScore("user" + i, (i % 7) * 20, 1000 + i);
            plain.incrementScore("user" + i, (i % 7) * 20, 1000 + i);
        }

        List<String> windowS = new ArrayList<>();
        for (SkipListSortedSetV3.Entry e : subdivided.getRelativeWindow("user15", 3)) {
            windowS.add(e.userId);
        }
        List<String> windowP = new ArrayList<>();
        for (SkipListSortedSetV3.Entry e : plain.getRelativeWindow("user15", 3)) {
            windowP.add(e.userId);
        }
        assertEquals(windowP, windowS);
        assertEquals(plain.getRank("user15"), subdivided.getRank("user15"));
    }

    // ------------------------------------------------------------------
    // v3-only tests: one or more per improvement.
    // ------------------------------------------------------------------

    private static void seed(LeaderboardServiceV3 service, int n) {
        for (int i = 0; i < n; i++) {
            service.incrementScore("user" + i, 10 * (i + 1), 1000 + i);
        }
    }

    private static List<String> ids(List<SkipListSortedSetV3.Entry> entries) {
        List<String> out = new ArrayList<>();
        for (SkipListSortedSetV3.Entry e : entries) {
            out.add(e.userId);
        }
        return out;
    }

    // Improvement #1: hot/cold tiering (FOLLOW-UPS.md #2).

    @Test
    public void testHotCapacitySpillsColdestToCold() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 1, 3, null);
        seed(service, 5);

        assertEquals(3, service.hotSize());
        assertEquals(2, service.coldSize());
        // user3/user4 updated most recently; user0/user1 spilled.
        assertEquals(new HashSet<>(Arrays.asList("user0", "user1")), service.coldTierIds());
        assertEquals(2, service.getHotDemotions());
    }

    @Test
    public void testColdUsersKeepExactGlobalRank() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 1, 3, null);
        seed(service, 5);  // scores 10,20,30,40,50; ts 1000..1004

        // Global order: user4(50) > user3(40) > user2(30) > user1(20) > user0(10).
        assertEquals(1, service.getRank("user4"));
        assertEquals(3, service.getRank("user2"));
        assertEquals(5, service.getRank("user0"), "cold user keeps exact rank");
        assertEquals(4, service.getRank("user1"));

        assertEquals(Arrays.asList("user4", "user3", "user2", "user1", "user0"),
                ids(service.getTopK(5)), "top-k unions both tiers");

        List<SkipListSortedSetV3.Entry> window = service.getRelativeWindow("user1", 1);
        assertEquals(Arrays.asList("user2", "user1", "user0"), ids(window));
        assertEquals(10, service.getScore("user0"));
    }

    @Test
    public void testUpdatingColdUserPromotesAndEvicts() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 1, 3, null);
        seed(service, 4);  // user0 in cold

        assertEquals(10, service.getScore("user0"));
        service.incrementScore("user0", 100, 2000);  // promote + new high score

        assertFalse(service.coldTierIds().contains("user0"));
        assertEquals(1, service.getColdPromotions());
        assertEquals(110, service.getScore("user0"),
                "promotion keeps the stored cold score as the base");
        assertEquals(1, service.getRank("user0"));
        assertEquals(3, service.hotSize(), "someone else spilled to keep the cap");
        assertEquals(1, service.coldSize());
        // The least recently updated hot user (user1, ts 1001) spilled.
        assertEquals(new HashSet<>(Arrays.asList("user1")), service.coldTierIds());
    }

    @Test
    public void testReplayReproducesExactTierSplit() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, 500, 1, 3, null);
        seed(service, 6);
        service.incrementScore("user0", 300, 3000);  // promote user0, evict user1

        LeaderboardServiceV3 fresh = new LeaderboardServiceV3(100, 500, 1, 3, null);
        fresh.replayLog(service.getEventLog());

        assertEquals(service.coldTierIds(), fresh.coldTierIds());
        assertEquals(3, fresh.hotSize());
        assertEquals(service.hotSize(), fresh.hotSize());
        for (int i = 0; i < 6; i++) {
            String uid = "user" + i;
            assertEquals(service.getRank(uid), fresh.getRank(uid), uid);
            assertEquals(service.getScore(uid), fresh.getScore(uid), uid);
        }
        assertEquals(ids(service.getTopK(6)), ids(fresh.getTopK(6)));
    }

    @Test
    public void testDemotionFollowsUpdateOrderNotTimestamp() {
        // Round-2 review fix: the demotion victim is the least-recently-
        // UPDATED user (insertion order), never the smallest caller
        // timestamp - the header's "pure function of update order" claim.
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 1, 2, null);
        service.incrementScore("a", 10, 100);
        service.incrementScore("b", 10, 101);
        service.incrementScore("c", 10, 5);  // old timestamp, newest update

        assertEquals(new HashSet<>(Arrays.asList("a")), service.coldTierIds(),
                "a updated least recently");
        assertEquals(10, service.getScore("a"));
        // All scores tie at 10; the earlier timestamp wins: c(5) > a(100) > b(101).
        assertEquals(1, service.getRank("c"));
        assertEquals(2, service.getRank("a"), "cold user still ranked exactly");
        assertEquals(3, service.getRank("b"));
    }

    @Test
    public void testTopKNonPositiveWithColdTier() {
        // Round-2 review fix: k <= 0 is empty even with a cold tier
        // present (the negative slice only misbehaved on the merged path).
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 1, 1, null);
        seed(service, 4);  // 3 users cold

        assertTrue(service.getTopK(0).isEmpty());
        assertTrue(service.getTopK(-1).isEmpty());
    }

    // Improvement #2: friends-only leaderboard (FOLLOW-UPS.md Variants).

    @Test
    public void testFriendsLeaderboardRanksSocialGraphOnly() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        seed(service, 6);  // scores 10..60
        service.setFriends("user1", new HashSet<>(Arrays.asList("user3", "user4", "ghost")));

        assertEquals(Arrays.asList("user4", "user3", "user1"),
                ids(service.getFriendsLeaderboard("user1")),
                "ranked within the graph; strangers and unknown users excluded");
    }

    @Test
    public void testFriendsLeaderboardSpansTiers() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 1, 2, null);
        seed(service, 4);  // user0, user1 cold
        service.setFriends("user0", new HashSet<>(Arrays.asList("user3")));

        assertEquals(Arrays.asList("user3", "user0"),
                ids(service.getFriendsLeaderboard("user0")),
                "cold friends still appear, ranked by score");
    }

    @Test
    public void testFriendsLeaderboardUnknownUser() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100);
        seed(service, 3);
        service.setFriends("stranger", new HashSet<>(Arrays.asList("user2")));
        assertEquals(Arrays.asList("user2"), ids(service.getFriendsLeaderboard("stranger")));
        assertTrue(service.getFriendsLeaderboard("nobody").isEmpty());
    }

    // Improvement #3: batch ingest with bounded batches.

    @Test
    public void testBatchAppliesWithPerItemValidation() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, 500, 1, null, null);
        List<Boolean> accepted = service.submitBatch(Arrays.asList(
                new LeaderboardServiceV3.ScoreEvent("user1", 100, 1000),
                new LeaderboardServiceV3.ScoreEvent("user2", 999999, 1001),  // over the cap
                new LeaderboardServiceV3.ScoreEvent("user1", 50, 1002)));
        assertEquals(Arrays.asList(true, false, true), accepted);
        assertEquals(150, service.getScore("user1"));
        assertNull(service.getScore("user2"));
        assertEquals(1, service.getSuspiciousRejected());
        assertEquals(2, service.getEventLog().size());
    }

    @Test
    public void testBatchOverCapRejectedWhole() {
        LeaderboardServiceV3 service = new LeaderboardServiceV3(100, null, 1, null, 3);
        List<LeaderboardServiceV3.ScoreEvent> big = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            big.add(new LeaderboardServiceV3.ScoreEvent("u" + i, 10, 1000 + i));
        }
        List<Boolean> accepted = service.submitBatch(big);
        assertEquals(Arrays.asList(false, false, false, false), accepted);
        assertEquals(1, service.getBatchesRejected());
        assertEquals(0, service.hotSize(), "nothing in an oversized batch applies");
        assertTrue(service.getEventLog().isEmpty());

        accepted = service.submitBatch(Arrays.asList(
                new LeaderboardServiceV3.ScoreEvent("u0", 10, 1000)));
        assertEquals(Arrays.asList(true), accepted);
        assertEquals(10, service.getScore("u0"));
    }

    @Test
    public void testBatchMatchesSequentialUpdates() {
        LeaderboardServiceV3 batched = new LeaderboardServiceV3(100, 500, 1, 4, null);
        LeaderboardServiceV3 sequential = new LeaderboardServiceV3(100, 500, 1, 4, null);
        List<LeaderboardServiceV3.ScoreEvent> updates = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            updates.add(new LeaderboardServiceV3.ScoreEvent(
                    "user" + (i % 7), 10 * (i % 3 + 1), 1000 + i));
        }

        List<Boolean> expected = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            expected.add(true);
        }
        assertEquals(expected, batched.submitBatch(updates));
        for (LeaderboardServiceV3.ScoreEvent event : updates) {
            assertTrue(sequential.incrementScore(event.userId, event.scoreIncrement, event.timestamp));
        }

        assertEquals(sequential.coldTierIds(), batched.coldTierIds());
        for (int i = 0; i < 7; i++) {
            String uid = "user" + i;
            assertEquals(sequential.getRank(uid), batched.getRank(uid), uid);
        }
        assertEquals(ids(sequential.getTopK(7)), ids(batched.getTopK(7)));
    }
}
