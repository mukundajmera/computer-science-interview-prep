package v2_extended.multi_region;

import java.util.Arrays;
import java.util.Collections;
import java.util.function.LongSupplier;

/**
 * v2 test suite (main-style, like the v1_basic test): the four v1
 * tests re-run against the v2 modules (parity), plus one test per v2
 * improvement: bounded replication queues, the clock-drift bound with
 * an injectable clock source, and replication metrics hooks.
 */
public class ReplicationEngineTest {

    private static int passed = 0;

    /** Deterministic clock source for drift and ordering tests. */
    static class FakeClock implements LongSupplier {
        long now;

        FakeClock(long startMs) {
            this.now = startMs;
        }

        @Override
        public long getAsLong() {
            return now;
        }

        void advance(long ms) {
            now += ms;
        }
    }

    // ---------------- v1 parity ----------------

    static void testBasicReplication() {
        RegionDatabase us = new RegionDatabase("US", Arrays.asList("EU", "APAC"));
        RegionDatabase eu = new RegionDatabase("EU", Arrays.asList("US", "APAC"));

        us.write("user1", "data-from-us");
        check(eu.read("user1") == null, "parity: before replication EU has no record");

        us.replicateTo(eu);

        Record record = eu.read("user1");
        check(record != null && "data-from-us".equals(record.getData()),
                "parity: basic replication delivers the write");
    }

    static void testConflictResolutionLww() throws InterruptedException {
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"));
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"));

        us.setPartitioned(true);
        eu.setPartitioned(true);

        us.write("user1", "data-from-us");
        Thread.sleep(10);
        eu.write("user1", "data-from-eu");

        us.setPartitioned(false);
        eu.setPartitioned(false);

        us.replicateTo(eu);
        eu.replicateTo(us);

        check("data-from-eu".equals(us.read("user1").getData()), "parity LWW: US converges to EU write");
        check("data-from-eu".equals(eu.read("user1").getData()), "parity LWW: EU keeps its own write");
    }

    static void testConflictResolutionTiebreaker() {
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"));
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"));

        HybridLogicalClock clock = new HybridLogicalClock(1000, 0);
        Record recordUs = new Record("user1", "data-us", clock, "US", false);
        Record recordEu = new Record("user1", "data-eu", clock, "EU", false);

        us.applyReplication(recordUs);
        eu.applyReplication(recordEu);

        us.applyReplication(recordEu);
        eu.applyReplication(recordUs);

        check("data-us".equals(us.read("user1").getData()), "parity tiebreaker: US keeps higher region name");
        check("data-us".equals(eu.read("user1").getData()), "parity tiebreaker: EU adopts higher region name");
    }

    static void testNetworkPartitionSplitBrain() throws InterruptedException {
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"));
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"));

        us.setPartitioned(true);
        eu.setPartitioned(true);

        us.write("shared-doc", "content-from-us");
        Thread.sleep(10);

        us.replicateTo(eu);
        check(eu.read("shared-doc") == null, "parity partition: no replication while partitioned");

        eu.write("shared-doc", "content-from-eu-updated");

        us.setPartitioned(false);
        eu.setPartitioned(false);

        us.replicateTo(eu);
        eu.replicateTo(us);

        check("content-from-eu-updated".equals(us.read("shared-doc").getData()),
                "parity split-brain: US converges after heal");
        check("content-from-eu-updated".equals(eu.read("shared-doc").getData()),
                "parity split-brain: EU converges after heal");
    }

    // ---------------- bounded replication queues ----------------

    static void testOverflowDropsOldestAndCounts() {
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"),
                2, new ReplicationMetrics(), System::currentTimeMillis,
                RegionDatabase.DEFAULT_MAX_DRIFT_MS);
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"));

        us.write("k1", "v1");
        us.write("k2", "v2");
        us.write("k3", "v3"); // over capacity: k1's record drops

        check(us.lag("EU") == 2, "bounded: queue depth stays at capacity");
        check(us.getDroppedRecords() == 1, "bounded: one drop counted");
        check(us.getMetrics().getQueueOverflows() == 1, "bounded: overflow metric counted");

        us.replicateTo(eu);
        check(eu.read("k1") == null, "bounded: the dropped write is gone");
        check("v2".equals(eu.read("k2").getData()), "bounded: k2 replicates");
        check("v3".equals(eu.read("k3").getData()), "bounded: k3 replicates");
        // The divergence is observable, not silent: the source still has
        // k1 and droppedRecords explains why the replica does not.
        check("v1".equals(us.read("k1").getData()), "bounded: source keeps k1");
        check(us.getDroppedRecords() == 1, "bounded: divergence explained by the drop counter");
    }

    static void testUnboundedDefaultKeepsEverything() {
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"));
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"));

        for (int i = 0; i < 10; i++) {
            us.write("k" + i, "v" + i);
        }
        check(us.lag("EU") == 10, "unbounded: all ten writes queued");
        check(us.getDroppedRecords() == 0, "unbounded: nothing dropped");

        us.replicateTo(eu);
        for (int i = 0; i < 10; i++) {
            Record r = eu.read("k" + i);
            check(r != null && ("v" + i).equals(r.getData()), "unbounded: k" + i + " replicates");
        }
    }

    static void testLagReportsQueueDepthPerPeer() {
        RegionDatabase us = new RegionDatabase("US", Arrays.asList("EU", "APAC"),
                5, new ReplicationMetrics(), System::currentTimeMillis,
                RegionDatabase.DEFAULT_MAX_DRIFT_MS);
        us.write("k1", "v1");
        us.write("k2", "v2");
        check(us.lag("EU") == 2, "lag: EU sees depth 2");
        check(us.lag("APAC") == 2, "lag: APAC sees depth 2");
    }

    static void testCapacityMustBePositive() {
        boolean thrown = false;
        try {
            new RegionDatabase("US", Collections.singletonList("EU"),
                    0, new ReplicationMetrics(), System::currentTimeMillis,
                    RegionDatabase.DEFAULT_MAX_DRIFT_MS);
        } catch (IllegalArgumentException expected) {
            thrown = true;
        }
        check(thrown, "bounded: capacity 0 rejected");
    }

    static void testLagUnknownPeerReportsZero() {
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"));
        check(us.lag("NOWHERE") == 0, "lag: unknown peer reports 0");
    }

    static void testConcurrentWritesAndReplicationStayConsistent() throws InterruptedException {
        // The bounded queue must survive concurrent writers and drainers:
        // write() mutates the deque under its monitor, replicateTo()
        // drains under the same monitor (into a local list, so
        // cross-replication cannot deadlock), and lag() reads under it.
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"),
                4, new ReplicationMetrics(), System::currentTimeMillis,
                RegionDatabase.DEFAULT_MAX_DRIFT_MS);
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"));
        java.util.List<Throwable> errors = Collections.synchronizedList(new java.util.ArrayList<>());

        Thread writer = new Thread(() -> {
            try {
                for (int i = 0; i < 200; i++) {
                    us.write("k" + i, "v" + i);
                }
            } catch (Throwable t) {
                errors.add(t);
            }
        });
        Thread replicator = new Thread(() -> {
            try {
                for (int i = 0; i < 200; i++) {
                    us.replicateTo(eu);
                }
            } catch (Throwable t) {
                errors.add(t);
            }
        });
        writer.start();
        replicator.start();
        writer.join();
        replicator.join();

        check(errors.isEmpty(), "concurrent: no corruption under write/replicate races");
        us.replicateTo(eu); // final drain after the threads finish
        // Every one of the 200 writes left the queue exactly once:
        // either replicated to EU or counted as a drop.
        check(us.getMetrics().getReplications() + us.getDroppedRecords() == 200,
                "concurrent: replications + drops account for every write");
    }

    // ---------------- clock-drift bound ----------------

    static void testInjectableClockDrivesDeterministicOrdering() {
        FakeClock clockUs = new FakeClock(1000);
        FakeClock clockEu = new FakeClock(1000);
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"),
                null, new ReplicationMetrics(), clockUs, RegionDatabase.DEFAULT_MAX_DRIFT_MS);
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"),
                null, new ReplicationMetrics(), clockEu, RegionDatabase.DEFAULT_MAX_DRIFT_MS);

        us.write("doc", "from-us");
        clockEu.advance(10); // EU's clock is 10ms ahead
        eu.write("doc", "from-eu");

        us.replicateTo(eu);
        eu.replicateTo(us);

        check("from-eu".equals(us.read("doc").getData()), "drift: later physical time wins on US");
        check("from-eu".equals(eu.read("doc").getData()), "drift: later physical time wins on EU");
    }

    static void testSkewedRemoteClockIsClamped() {
        FakeClock localClock = new FakeClock(1000);
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"),
                null, new ReplicationMetrics(), localClock, 100);
        // A remote record stamped an hour ahead of local physical time.
        Record skewed = new Record("doc", "from-skewed-clock",
                new HybridLogicalClock(1000 + 3_600_000, 0), "EU", false);
        us.applyReplication(skewed);

        check(us.getClock().getDriftClampedCount() == 1, "drift: clamp counted on the clock");
        check(us.getMetrics().getDriftClamps() == 1, "drift: clamp counted on the metrics");
        // The local HLC moves only to the drift ceiling, not an hour out.
        check(us.getClock().getPhysicalTime() <= 1000 + 100,
                "drift: local clock bounded by the ceiling");
    }

    static void testNormalRemoteClockNotClamped() {
        FakeClock localClock = new FakeClock(1000);
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"),
                null, new ReplicationMetrics(), localClock, 1000);
        Record record = new Record("doc", "from-eu", new HybridLogicalClock(1500, 3), "EU", false);
        us.applyReplication(record);

        check(us.getClock().getDriftClampedCount() == 0, "drift: in-bound clock not clamped");
        check(us.getClock().getPhysicalTime() == 1500, "drift: remote physical time adopted");
        check(us.getClock().getLogicalCounter() == 4, "drift: remote counter + 1");
    }

    // ---------------- replication metrics ----------------

    static void testWriteAndReplicateEventsCounted() {
        ReplicationMetrics metrics = new ReplicationMetrics();
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"),
                null, metrics, System::currentTimeMillis, RegionDatabase.DEFAULT_MAX_DRIFT_MS);
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"),
                null, metrics, System::currentTimeMillis, RegionDatabase.DEFAULT_MAX_DRIFT_MS);

        us.write("k1", "v1");
        us.write("k2", "v2");
        check(metrics.getWrites() == 2, "metrics: two writes counted");
        check(metrics.getReplications() == 0, "metrics: nothing replicated yet");

        us.replicateTo(eu);
        check(metrics.getReplications() == 2, "metrics: two replications counted");
    }

    static void testPartitionSuppressesReplicationEvents() {
        ReplicationMetrics metrics = new ReplicationMetrics();
        RegionDatabase us = new RegionDatabase("US", Collections.singletonList("EU"),
                null, metrics, System::currentTimeMillis, RegionDatabase.DEFAULT_MAX_DRIFT_MS);
        RegionDatabase eu = new RegionDatabase("EU", Collections.singletonList("US"),
                null, metrics, System::currentTimeMillis, RegionDatabase.DEFAULT_MAX_DRIFT_MS);

        us.write("k1", "v1");
        us.setPartitioned(true);
        us.replicateTo(eu);

        check(metrics.getReplications() == 0, "metrics: partition suppresses events");
        check(eu.read("k1") == null, "metrics: nothing delivered under partition");
    }

    // ---------------- harness ----------------

    static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }
        passed++;
        System.out.println("PASS: " + name);
    }

    public static void main(String[] args) throws InterruptedException {
        testBasicReplication();
        testConflictResolutionLww();
        testConflictResolutionTiebreaker();
        testNetworkPartitionSplitBrain();
        testOverflowDropsOldestAndCounts();
        testUnboundedDefaultKeepsEverything();
        testLagReportsQueueDepthPerPeer();
        testLagUnknownPeerReportsZero();
        testCapacityMustBePositive();
        testConcurrentWritesAndReplicationStayConsistent();
        testInjectableClockDrivesDeterministicOrdering();
        testSkewedRemoteClockIsClamped();
        testNormalRemoteClockNotClamped();
        testWriteAndReplicateEventsCounted();
        testPartitionSuppressesReplicationEvents();
        System.out.println("All checks passed (" + passed + " assertions, 15 tests).");
    }
}
