package v3_optimized.multi_region;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;

import v2_extended.multi_region.HybridLogicalClock;
import v2_extended.multi_region.Record;

/**
 * v3 test suite (main-style, like the v1/v2 Java suites): far-future
 * quarantine, anti-entropy repair, session guard, and the v1/v2
 * scenarios re-run against the v3 database.
 */
public class ReplicationEngineV3Test {

    private static int passed = 0;

    static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }
        passed++;
    }

    /** Deterministic clock source for drift and ordering tests. */
    static class FakeClock implements java.util.function.LongSupplier {
        final AtomicLong now;

        FakeClock(long startMs) {
            this.now = new AtomicLong(startMs);
        }

        public long getAsLong() {
            return now.get();
        }

        void advance(long ms) {
            now.addAndGet(ms);
        }
    }

    private static RegionDatabaseV3[] makePair(FakeClock clock, Integer queueCapacity,
                                               ReplicationMetricsV3[] metricsOut) {
        ReplicationMetricsV3 metricsA = new ReplicationMetricsV3();
        ReplicationMetricsV3 metricsB = new ReplicationMetricsV3();
        RegionDatabaseV3 a = new RegionDatabaseV3("US", Arrays.asList("EU"),
                queueCapacity, metricsA, clock, 60_000L);
        RegionDatabaseV3 b = new RegionDatabaseV3("EU", Arrays.asList("US"),
                queueCapacity, metricsB, clock, 60_000L);
        metricsOut[0] = metricsA;
        metricsOut[1] = metricsB;
        return new RegionDatabaseV3[]{a, b};
    }

    // --- v1/v2 parity through the v3 database ---

    static void testBasicReplication() {
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(new FakeClock(1_000_000), null, m);
        pair[0].write("user1", "data-from-us");
        check(pair[1].read("user1") == null, "not replicated before replicate_to");
        pair[0].replicateTo(pair[1]);
        check("data-from-us".equals(pair[1].read("user1").getData()), "basic replication");
    }

    static void testConflictResolutionLww() throws InterruptedException {
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(new FakeClock(1_000_000), null, m);
        pair[0].setPartitioned(true);
        pair[1].setPartitioned(true);
        pair[0].write("user1", "data-from-us");
        Thread.sleep(10);
        pair[1].write("user1", "data-from-eu");
        pair[0].setPartitioned(false);
        pair[1].setPartitioned(false);
        pair[0].replicateTo(pair[1]);
        pair[1].replicateTo(pair[0]);
        check(pair[0].read("user1").getData().equals(pair[1].read("user1").getData()),
                "replicas converge on the LWW winner");
    }

    static void testBoundedQueueDropsOldestAndCounts() {
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(new FakeClock(1_000_000), 2, m);
        pair[0].setPartitioned(true);
        for (int i = 0; i < 4; i++) {
            pair[0].write("k" + i, "v" + i);
        }
        check(pair[0].lag("EU") == 2, "queue bounded at capacity");
        check(pair[0].getDroppedRecords() == 2, "overflow drops counted");
    }

    static void testRecordInsideDriftBoundStillMerges() {
        FakeClock clock = new FakeClock(1_000_000);
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(clock, null, m);
        // A record INSIDE the drift bound still merges (the quarantine
        // only refuses records past maxDrift).
        Record inside = new Record("y", "y",
                new HybridLogicalClock(clock.getAsLong() + 30_000, 0), "EU", false);
        pair[0].applyReplication(inside);
        check(pair[0].read("y") != null, "inside-bound record merges");
        check(m[0].getDriftClamps() == 0, "inside the bound, no clamp");
    }

    // --- Item 1: far-future quarantine ---

    static void testFarFutureWriteDoesNotOverwriteLocalValue() {
        FakeClock clock = new FakeClock(1_000_000);
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(clock, null, m);
        pair[0].write("k", "local-newer");
        Record skewed = new Record("k", "skewed-remote",
                new HybridLogicalClock(clock.getAsLong() + 60_001, 0), "EU", false);
        pair[0].applyReplication(skewed);
        check("local-newer".equals(pair[0].read("k").getData()), "local value survives");
        check(pair[0].getQuarantinedRecords() == 1, "quarantine counted on db");
        check(m[0].getQuarantines() == 1, "quarantine counted on metrics");
    }

    static void testLegitimatelyNewerRemoteWriteStillWins() {
        FakeClock clock = new FakeClock(1_000_000);
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(clock, null, m);
        pair[0].write("k", "local-older");
        clock.advance(5_000);
        Record newer = new Record("k", "remote-newer",
                new HybridLogicalClock(clock.getAsLong(), 0), "EU", false);
        pair[0].applyReplication(newer);
        check("remote-newer".equals(pair[0].read("k").getData()), "newer remote wins");
        check(pair[0].getQuarantinedRecords() == 0, "no false quarantine");
    }

    static void testFarFutureWriteForNewKeyIsRefused() {
        FakeClock clock = new FakeClock(1_000_000);
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(clock, null, m);
        Record skewed = new Record("fresh", "skewed",
                new HybridLogicalClock(clock.getAsLong() + 3_600_000, 0), "EU", false);
        pair[0].applyReplication(skewed);
        check(pair[0].read("fresh") == null, "skewed write for new key refused");
        check(pair[0].getQuarantinedRecords() == 1, "quarantine counted");
    }

    // --- Item 2: anti-entropy repair ---

    static void testRepairHealsRecordsDroppedDuringPartition() {
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(new FakeClock(1_000_000), 2, m);
        RegionDatabaseV3 us = pair[0], eu = pair[1];
        us.setPartitioned(true);
        eu.setPartitioned(true);
        for (int i = 0; i < 4; i++) {
            us.write("k" + i, "us-" + i);
        }
        eu.write("e0", "eu-0");
        check(us.getDroppedRecords() == 2, "queue overflowed during partition");
        us.setPartitioned(false);
        eu.setPartitioned(false);
        us.replicateTo(eu); // only the newest two survive the drop
        check(eu.read("k0") == null && eu.read("k1") == null, "dropped writes missing");
        check(us.read("e0") == null, "eu never replicated back");

        int healed = AntiEntropyRepair.repair(us, eu);
        check(healed == 3, "k0, k1 -> EU; e0 -> US");
        for (int i = 0; i < 4; i++) {
            check(("us-" + i).equals(eu.read("k" + i).getData()), "k" + i + " healed");
        }
        check("eu-0".equals(us.read("e0").getData()), "e0 healed");
        check(m[1].getRecordsHealed() == 2, "eu metrics count its healed records");
        check(m[0].getRecordsHealed() == 1, "us metrics count its healed record");
    }

    static void testRepairOnConvergedReplicasHealsNothing() {
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(new FakeClock(1_000_000), null, m);
        pair[0].write("k", "v");
        pair[0].replicateTo(pair[1]);
        check(AntiEntropyRepair.repair(pair[0], pair[1]) == 0, "no divergence, no heal");
    }

    static void testRepairKeepsTheTrueLwwWinner() {
        FakeClock clock = new FakeClock(1_000_000);
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(clock, null, m);
        pair[0].setPartitioned(true);
        pair[1].setPartitioned(true);
        pair[0].write("k", "us-older");
        clock.advance(10_000);
        pair[1].write("k", "eu-newer");
        pair[0].setPartitioned(false);
        pair[1].setPartitioned(false);
        AntiEntropyRepair.repair(pair[0], pair[1]);
        check("eu-newer".equals(pair[0].read("k").getData()), "us converged to eu-newer");
        check("eu-newer".equals(pair[1].read("k").getData()), "eu keeps eu-newer");
    }

    static void testRepairCannotSmuggleAQuarantinedRecord() {
        FakeClock skewedClock = new FakeClock(5_000_000);
        RegionDatabaseV3 us = new RegionDatabaseV3("US", Arrays.asList("EU"),
                null, new ReplicationMetricsV3(), skewedClock, 60_000L);
        FakeClock euClock = new FakeClock(1_000_000);
        RegionDatabaseV3 eu = new RegionDatabaseV3("EU", Arrays.asList("US"),
                null, new ReplicationMetricsV3(), euClock, 60_000L);
        us.write("k", "skewed-far-future"); // us's own clock is skewed
        int healed = AntiEntropyRepair.repair(us, eu);
        check(healed == 0, "quarantined winner not delivered, not counted healed");
        check(eu.read("k") == null, "skewed record not smuggled in");
        check(eu.getQuarantinedRecords() == 1, "quarantine on the receiver counted");
    }

    // --- Item 3: session guard ---

    static void testTravelingSessionKeepsItsWrites() {
        FakeClock clock = new FakeClock(1_000_000);
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(clock, null, m);
        RegionDatabaseV3 us = pair[0], eu = pair[1];
        SessionGuard guard = new SessionGuard();
        guard.noteWrite("sess-1", "profile", us.write("profile", "name=ada"));
        clock.advance(1_000);
        guard.noteWrite("sess-1", "cart", us.write("cart", "item=42"));
        // The user hops to the EU BEFORE async replication runs.
        check(eu.read("profile") == null && eu.read("cart") == null, "not yet replicated");
        int applied = guard.attach("sess-1", us, eu);
        check(applied == 2, "both session writes caught up");
        check("name=ada".equals(eu.read("profile").getData()), "profile visible in eu");
        check("item=42".equals(eu.read("cart").getData()), "cart visible in eu");
    }

    static void testAttachWithoutWritesIsANoop() {
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(new FakeClock(1_000_000), null, m);
        SessionGuard guard = new SessionGuard();
        check(guard.attach("sess-unknown", pair[0], pair[1]) == 0, "no watermark, no catch-up");
        check(guard.watermark("sess-unknown") == null, "no watermark recorded");
    }

    static void testWatermarkIsMonotonic() {
        SessionGuard guard = new SessionGuard();
        guard.noteWrite("s", "k", new HybridLogicalClock(2_000, 0));
        guard.noteWrite("s", "k", new HybridLogicalClock(1_000, 0)); // stale, ignored
        check(guard.watermark("s").getPhysicalTime() == 2_000, "watermark monotonic");
    }

    static void testOverwriteAfterWatermarkStillReachesSession() {
        // Another writer overwrites the session's key AFTER the
        // session's watermark; read-your-writes must deliver the newer
        // value, not strand the key (round-2 review fix).
        FakeClock clock = new FakeClock(1_000_000);
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(clock, null, m);
        RegionDatabaseV3 us = pair[0], eu = pair[1];
        SessionGuard guard = new SessionGuard();
        guard.noteWrite("sess-1", "doc", us.write("doc", "v1"));
        clock.advance(10);
        us.write("doc", "v2"); // another writer, above the watermark
        check(eu.read("doc") == null, "not yet replicated");
        int applied = guard.attach("sess-1", us, eu);
        check(applied == 1, "newer overwrite caught up");
        check("v2".equals(eu.read("doc").getData()), "newer value visible in eu");
    }

    static void testAttachOnlyRepairsWrittenKeys() {
        ReplicationMetricsV3[] m = new ReplicationMetricsV3[2];
        RegionDatabaseV3[] pair = makePair(new FakeClock(1_000_000), null, m);
        RegionDatabaseV3 us = pair[0], eu = pair[1];
        SessionGuard guard = new SessionGuard();
        guard.noteWrite("sess-1", "doc", us.write("doc", "v1"));
        us.write("other", "x"); // never written by this session
        int applied = guard.attach("sess-1", us, eu);
        check(applied == 1, "only the written key repaired");
        check(eu.read("other") == null, "unwritten key not touched");
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Running ReplicationEngineV3Test...");
        testBasicReplication();
        testConflictResolutionLww();
        testBoundedQueueDropsOldestAndCounts();
        testRecordInsideDriftBoundStillMerges();
        testFarFutureWriteDoesNotOverwriteLocalValue();
        testLegitimatelyNewerRemoteWriteStillWins();
        testFarFutureWriteForNewKeyIsRefused();
        testRepairHealsRecordsDroppedDuringPartition();
        testRepairOnConvergedReplicasHealsNothing();
        testRepairKeepsTheTrueLwwWinner();
        testRepairCannotSmuggleAQuarantinedRecord();
        testTravelingSessionKeepsItsWrites();
        testAttachWithoutWritesIsANoop();
        testWatermarkIsMonotonic();
        testOverwriteAfterWatermarkStillReachesSession();
        testAttachOnlyRepairsWrittenKeys();
        System.out.println("All checks passed (" + passed + " assertions, 16 tests).");
    }
}
