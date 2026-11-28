package kafka_broker_v3;

import kafka_broker_v2.BrokerCluster;
import kafka_broker_v2.PartitionLog;
import kafka_broker_v2.ConsumerGroupCoordinator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v3 test suite: transactions, batch accumulator, sticky assignor, and
 * the v1/v2 scenarios re-run against the v3 cluster. Main-style like the
 * v1/v2 Java suites (no JUnit).
 */
public class KafkaBrokerV3Test {

    private static int checks = 0;

    private static void check(boolean condition, String name) {
        checks++;
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }
    }

    private static BrokerClusterV3 makeCluster() {
        BrokerClusterV3 cluster = new BrokerClusterV3(Arrays.asList("b1", "b2", "b3"));
        cluster.createPartition("p0", Arrays.asList("b1", "b2", "b3"), "b1");
        cluster.createPartition("p1", Arrays.asList("b1", "b2", "b3"), "b1");
        return cluster;
    }

    // --- Item 1: transactions ---

    private static void testTransactionInvisibleUntilCommitThenAtomic() {
        BrokerClusterV3 cluster = makeCluster();
        cluster.beginTransaction("producer-1");
        cluster.produceTransactional("producer-1", "p0", "a".getBytes());
        cluster.produceTransactional("producer-1", "p1", "b".getBytes());
        check(cluster.fetch("p0", 0, 10).isEmpty(), "txn p0 invisible before commit");
        check(cluster.fetch("p1", 0, 10).isEmpty(), "txn p1 invisible before commit");
        Map<String, List<Integer>> offsets = cluster.commitTransaction("producer-1");
        check(offsets.get("p0").equals(Arrays.asList(0)), "txn p0 offset 0");
        check(offsets.get("p1").equals(Arrays.asList(0)), "txn p1 offset 0");
        check(cluster.fetch("p0", 0, 10).size() == 1 && cluster.fetch("p1", 0, 10).size() == 1,
                "txn visible on both partitions after commit");
        check(cluster.committedTransactions == 1, "committed counter");
    }

    private static void testAbortDiscardsEverything() {
        BrokerClusterV3 cluster = makeCluster();
        cluster.beginTransaction("producer-1");
        cluster.produceTransactional("producer-1", "p0", "a".getBytes());
        cluster.abortTransaction("producer-1");
        check(cluster.fetch("p0", 0, 10).isEmpty(), "aborted txn never visible");
        check(cluster.abortedTransactions == 1, "aborted counter");
        check(cluster.produce("p0", "x".getBytes(), 1) == 0, "log untouched after abort");
    }

    private static void testNoOpenTransactionRaises() {
        BrokerClusterV3 cluster = makeCluster();
        int raised = 0;
        try { cluster.produceTransactional("producer-1", "p0", "a".getBytes()); }
        catch (BrokerClusterV3.TransactionError e) { raised++; }
        try { cluster.commitTransaction("producer-1"); }
        catch (BrokerClusterV3.TransactionError e) { raised++; }
        try { cluster.abortTransaction("producer-1"); }
        catch (BrokerClusterV3.TransactionError e) { raised++; }
        check(raised == 3, "no open transaction raises on all three ops");
    }

    private static void testOneOpenTransactionPerProducer() {
        BrokerClusterV3 cluster = makeCluster();
        cluster.beginTransaction("producer-1");
        boolean raised = false;
        try { cluster.beginTransaction("producer-1"); }
        catch (BrokerClusterV3.TransactionError e) { raised = true; }
        check(raised, "second begin raises");
        cluster.commitTransaction("producer-1");
        cluster.beginTransaction("producer-1"); // allowed after commit
        cluster.abortTransaction("producer-1");
    }

    private static void testTransactionPendingBytesBounded() {
        BrokerClusterV3 cluster = new BrokerClusterV3(Arrays.asList("b1", "b2", "b3"), 10, 1024);
        cluster.createPartition("p0", Arrays.asList("b1", "b2", "b3"), "b1");
        cluster.beginTransaction("producer-1");
        cluster.produceTransactional("producer-1", "p0", new byte[5]);
        boolean raised = false;
        try { cluster.produceTransactional("producer-1", "p0", new byte[6]); }
        catch (BackpressureError e) { raised = true; }
        check(raised, "pending-byte bound raises");
        cluster.abortTransaction("producer-1");
    }

    private static void testOversizedMessageRejectedAtProduceTime() {
        BrokerClusterV3 cluster = makeCluster();
        cluster.beginTransaction("producer-1");
        boolean raised = false;
        try { cluster.produceTransactional("producer-1", "p0", new byte[2000]); }
        catch (IllegalArgumentException e) { raised = true; }
        check(raised, "oversized message rejected at produce time");
        // The transaction is still usable after a rejected message.
        cluster.produceTransactional("producer-1", "p0", "ok".getBytes());
        cluster.commitTransaction("producer-1");
        check(cluster.fetch("p0", 0, 10).size() == 1, "txn still usable after rejection");
    }

    // Review round 2 (B finding 1 / A finding 1): a broker failure between
    // produce and commit must not apply half the transaction, leave zombie
    // offsets, or trap the transaction.
    private static void testIsrFailureBlocksCommitAndLeavesTxnOpen() {
        BrokerClusterV3 cluster = makeCluster();
        cluster.failBroker("b2");
        cluster.failBroker("b3");
        cluster.beginTransaction("producer-1");
        cluster.produceTransactional("producer-1", "p0", "a".getBytes());
        cluster.produceTransactional("producer-1", "p1", "b".getBytes());
        boolean raised = false;
        try { cluster.commitTransaction("producer-1"); }
        catch (BrokerClusterV3.TransactionError e) { raised = true; }
        check(raised, "commit raises on insufficient ISR");
        // Nothing was appended to EITHER partition, so nothing is fetchable.
        check(cluster.fetch("p0", 0, 10).isEmpty(), "p0 untouched by failed commit");
        check(cluster.fetch("p1", 0, 10).isEmpty(), "p1 untouched by failed commit");
        // The transaction is still open: abortable, and the counters move.
        cluster.abortTransaction("producer-1");
        check(cluster.abortedTransactions == 1, "failed commit leaves txn abortable");
        check(cluster.committedTransactions == 0, "no committed txn counted");
        // Zombie-offset probe: after the cluster heals, a normal produce
        // must land at offset 0 - a partial append from the failed commit
        // would have consumed it (and would later become fetchable).
        cluster.recoverBroker("b2");
        cluster.recoverBroker("b3");
        check(cluster.produce("p0", "x".getBytes(), -1) == 0, "no zombie offset on p0");
        check(cluster.produce("p1", "y".getBytes(), -1) == 0, "no zombie offset on p1");
    }

    private static void testCommitRetriesAfterClusterHeals() {
        BrokerClusterV3 cluster = makeCluster();
        cluster.failBroker("b2");
        cluster.failBroker("b3");
        cluster.beginTransaction("producer-1");
        cluster.produceTransactional("producer-1", "p0", "a".getBytes());
        boolean raised = false;
        try { cluster.commitTransaction("producer-1"); }
        catch (BrokerClusterV3.TransactionError e) { raised = true; }
        check(raised, "commit blocked while ISR short");
        cluster.recoverBroker("b2");
        cluster.recoverBroker("b3");
        Map<String, List<Integer>> offsets = cluster.commitTransaction("producer-1");
        check(offsets.get("p0").equals(Arrays.asList(0)), "retry commits at offset 0");
        check(cluster.fetch("p0", 0, 10).size() == 1, "retried commit visible");
    }

    // --- Item 2: batch accumulator ---

    private static void testSizeTriggerFlushesFullBatch() {
        BatchAccumulator acc = new BatchAccumulator(10, 1000, 65536, () -> 0L);
        check(acc.add("p0", "12345".getBytes()) == null, "no flush below size trigger");
        BatchAccumulator.CompressedBatch batch = acc.add("p0", "67890".getBytes());
        check(batch != null, "size trigger flushes");
        check(batch.partitionId.equals("p0"), "batch partition");
        check(batch.messages.size() == 2, "batch preserves append order");
        check(acc.pendingBytes() == 0, "buffer empty after flush");
    }

    private static void testLingerTriggerFlushesPartialBatch() {
        long[] now = {0L};
        BatchAccumulator acc = new BatchAccumulator(1000, 100, 65536, () -> now[0]);
        acc.add("p0", "hello".getBytes());
        check(acc.pollDue().isEmpty(), "not due before linger");
        now[0] = 150;
        List<BatchAccumulator.CompressedBatch> due = acc.pollDue();
        check(due.size() == 1 && due.get(0).messages.size() == 1, "linger flushes partial batch");
    }

    private static void testCompressionShrinksRepetitivePayload() {
        BatchAccumulator acc = new BatchAccumulator(500, 1000, 65536, () -> 0L);
        BatchAccumulator.CompressedBatch batch = null;
        byte[] message = new byte[46];
        Arrays.fill(message, (byte) 'x'); // repetitive payload compresses well
        for (int i = 0; i < 20; i++) { // flushes at 11 messages
            BatchAccumulator.CompressedBatch flushed = acc.add("p0", message);
            if (flushed != null) {
                batch = flushed;
            }
        }
        check(batch != null, "batch flushed");
        check(batch.messages.size() == 11, "flush at size trigger");
        check(batch.compressionRatio() < 0.2, "repetitive payload compresses below 0.2");
        check(batch.compressedBytes() < batch.uncompressedBytes, "compressed smaller than raw");
    }

    private static void testBackpressureWhenBoundReached() {
        BatchAccumulator acc = new BatchAccumulator(1000, 1000, 1005, () -> 0L);
        acc.add("p0", new byte[500]);
        acc.add("p1", new byte[500]);
        boolean raised = false;
        try { acc.add("p2", new byte[500]); }
        catch (BackpressureError e) { raised = true; }
        check(raised, "accumulator bound raises");
    }

    private static void testBatchFeedsClusterInOrder() {
        BrokerClusterV3 cluster = makeCluster();
        BatchAccumulator acc = new BatchAccumulator(8, 1000, 65536, () -> 0L);
        acc.add("p0", "aaaa".getBytes());
        BatchAccumulator.CompressedBatch batch = acc.add("p0", "bbbb".getBytes());
        List<Integer> offsets = cluster.produceBatch(batch.partitionId, batch.messages, -1);
        check(offsets.equals(Arrays.asList(0, 1)), "batch offsets contiguous");
        check(cluster.fetch("p0", 0, 10).size() == 2, "batch messages fetchable in order");
    }

    // --- Item 3: sticky assignor ---

    private static void testInitialAssignmentBalanced() {
        StickyAssignor assignor = new StickyAssignor();
        Map<String, List<String>> assignment = assignor.assign(
                Arrays.asList("m1", "m2", "m3"),
                Arrays.asList("p0", "p1", "p2", "p3", "p4", "p5"), null);
        for (List<String> owned : assignment.values()) {
            check(owned.size() == 2, "initial assignment balanced 2/2/2");
        }
    }

    private static void testMemberJoinMovesTheMinimum() {
        StickyAssignor assignor = new StickyAssignor();
        Map<String, List<String>> previous = assignor.assign(
                Arrays.asList("m1", "m2"), Arrays.asList("p0", "p1", "p2", "p3"), null);
        Map<String, List<String>> next = assignor.assign(
                Arrays.asList("m1", "m2", "m3"), Arrays.asList("p0", "p1", "p2", "p3"), previous);
        List<Integer> loads = new ArrayList<>();
        for (List<String> owned : next.values()) {
            loads.add(owned.size());
        }
        loads.sort(null);
        check(loads.equals(Arrays.asList(1, 1, 2)), "balanced 2/1/1 after join");
        // Only ONE partition moves: m2 gives p3 to the new member.
        check(StickyAssignor.countMoves(previous, next) == 1, "exactly one move on join");
        check(next.get("m3").equals(Arrays.asList("p3")), "new member takes p3");
        check(next.get("m1").equals(previous.get("m1")), "m1 keeps everything");
    }

    private static void testMemberLeavesOrphansSpreadOthersKeepTheirs() {
        StickyAssignor assignor = new StickyAssignor();
        Map<String, List<String>> previous = assignor.assign(
                Arrays.asList("m1", "m2", "m3"),
                Arrays.asList("p0", "p1", "p2", "p3", "p4", "p5"), null);
        Map<String, List<String>> next = assignor.assign(
                Arrays.asList("m1", "m2"),
                Arrays.asList("p0", "p1", "p2", "p3", "p4", "p5"), previous);
        check(next.get("m1").size() == 3 && next.get("m2").size() == 3,
                "orphans spread 3/3 after leave");
        for (String member : new String[]{"m1", "m2"}) {
            check(next.get(member).containsAll(previous.get(member)),
                    member + " keeps its partitions after m3 leaves");
        }
    }

    // Review round 2 (B finding 2): capacities float between floor and
    // ceil; a new member whose id sorts FIRST must not force the
    // incumbents to reshuffle.
    private static void testLateLowSortingMemberMovesOne() {
        StickyAssignor assignor = new StickyAssignor();
        Map<String, List<String>> previous = new LinkedHashMap<>();
        previous.put("B", Arrays.asList("p0", "p1", "p2"));
        previous.put("C", Arrays.asList("p3", "p4"));
        Map<String, List<String>> afterD = assignor.assign(
                Arrays.asList("B", "C", "D"),
                Arrays.asList("p0", "p1", "p2", "p3", "p4"), previous);
        check(StickyAssignor.countMoves(previous, afterD) == 1, "D joins with one move");
        Map<String, List<String>> afterA = assignor.assign(
                Arrays.asList("A", "B", "C", "D"),
                Arrays.asList("p0", "p1", "p2", "p3", "p4"), afterD);
        check(StickyAssignor.countMoves(afterD, afterA) == 1, "A joins with one move");
        check(afterA.get("A").size() == 1, "late low-sort member gets one partition");
        List<Integer> loads = new ArrayList<>();
        for (List<String> owned : afterA.values()) { loads.add(owned.size()); }
        Collections.sort(loads);
        check(loads.equals(Arrays.asList(1, 1, 1, 2)), "loads stay balanced 1/1/1/2");
    }

    // Review round 3 (B): with even division every capacity is the
    // floor, so a surviving member at its fair share keeps everything.
    private static void testEvenDivisionLeaveKeepsSurvivorsPartitions() {
        StickyAssignor assignor = new StickyAssignor();
        Map<String, List<String>> previous = new LinkedHashMap<>();
        previous.put("B", Arrays.asList("p0"));
        previous.put("C", Arrays.asList("p1"));
        Map<String, List<String>> after = assignor.assign(
                Arrays.asList("C", "D"), Arrays.asList("p0", "p1"), previous);
        check(StickyAssignor.countMoves(previous, after) == 1, "even-division leave moves only the orphan");
        check(after.get("C").equals(Arrays.asList("p1")), "survivor keeps its partition");
        check(after.get("D").equals(Arrays.asList("p0")), "new member takes the orphan");
    }

    // Review round 3 (A): re-assigning an unchanged membership over 12
    // partitions and 4 members must be a no-op.
    private static void testStableAssignmentMovesNothing() {
        StickyAssignor assignor = new StickyAssignor();
        List<String> members = Arrays.asList("m1", "m2", "m3", "m4");
        List<String> partitions = new ArrayList<>();
        for (int i = 0; i < 12; i++) { partitions.add(String.format("p%02d", i)); }
        Map<String, List<String>> first = assignor.assign(members, partitions, null);
        Map<String, List<String>> again = assignor.assign(members, partitions, first);
        check(StickyAssignor.countMoves(first, again) == 0, "stable assignment moves nothing");
        check(again.equals(first), "stable assignment identical");
    }

    // Review round 3 (A): 12 partitions over 3 members, a 4th joins:
    // exactly 3 partitions move (the newcomer's fair share).
    private static void testEvenDivisionJoinMovesOnlyTheNewcomerShare() {
        StickyAssignor assignor = new StickyAssignor();
        List<String> partitions = new ArrayList<>();
        for (int i = 0; i < 12; i++) { partitions.add(String.format("p%02d", i)); }
        Map<String, List<String>> previous = assignor.assign(
                Arrays.asList("m1", "m2", "m3"), partitions, null);
        Map<String, List<String>> after = assignor.assign(
                Arrays.asList("m1", "m2", "m3", "m4"), partitions, previous);
        check(StickyAssignor.countMoves(previous, after) == 3, "even-division join moves the fair share");
        List<Integer> loads = new ArrayList<>();
        for (List<String> owned : after.values()) { loads.add(owned.size()); }
        Collections.sort(loads);
        check(loads.equals(Arrays.asList(3, 3, 3, 3)), "loads balanced 3/3/3/3");
        for (String member : new String[]{"m1", "m2", "m3"}) {
            check(previous.get(member).containsAll(after.get(member)),
                    member + " only gives partitions up");
        }
    }

    private static void testNoMembersReturnsEmpty() {
        check(new StickyAssignor().assign(new ArrayList<>(), Arrays.asList("p0"), null).isEmpty(),
                "no members -> empty assignment");
    }

    // --- v1/v2 parity through the v3 cluster ---

    private static void testParityProduceFetchHw() {
        BrokerClusterV3 cluster = makeCluster();
        check(cluster.produce("p0", "msg".getBytes(), -1) == 0, "parity produce offset");
        check(cluster.fetch("p0", 0, 10).size() == 1, "parity fetch above HW");
    }

    private static void testParityIdempotentProduceDedupesRetry() {
        BrokerClusterV3 cluster = makeCluster();
        int first = cluster.produceIdempotent("p0", "msg".getBytes(), -1, "prod", 0);
        int retry = cluster.produceIdempotent("p0", "msg".getBytes(), -1, "prod", 0);
        check(first == retry, "idempotent retry returns original offset");
        check(cluster.fetch("p0", 0, 10).size() == 1, "idempotent retry appends no duplicate");
        boolean raised = false;
        try { cluster.produceIdempotent("p0", "other".getBytes(), -1, "prod", 5); }
        catch (IllegalStateException e) { raised = true; }
        check(raised, "sequence gap raises");
    }

    private static void testParityRetentionDeletesInactiveSegments() {
        PartitionLog log = new PartitionLog(10);
        for (int i = 0; i < 8; i++) {
            log.append("12345".getBytes()); // 5 bytes, 2 per segment
        }
        int deleted = log.enforceRetention(15L, null);
        check(deleted > 0, "retention deletes whole inactive segments");
        check(log.diskUsageBytes() <= 25, "disk usage bounded after retention");
    }

    private static void testParityCoordinatorLagAndRebalance() {
        long[] now = {0L};
        ConsumerGroupCoordinator coordinator = new ConsumerGroupCoordinator(5000, () -> now[0]);
        coordinator.registerGroup("g1", Arrays.asList("p0", "p1"));
        coordinator.joinGroup("g1", "m1");
        check(coordinator.getAssignment("g1", "m1").size() == 2, "parity: first member gets all");
        coordinator.joinGroup("g1", "m2");
        check(coordinator.getAssignment("g1", "m1").size() == 1, "parity: range rebalance");
        coordinator.commitOffset("g1", "p0", 3);
        check(coordinator.consumerLag("g1", "p0", 10) == 7, "parity: consumer lag");
        now[0] = 10000;
        coordinator.checkHealth();
        check(coordinator.getAssignment("g1", "m1").isEmpty(), "parity: dead members evicted");
    }

    public static void main(String[] args) {
        System.out.println("Running KafkaBrokerV3Test...");
        testTransactionInvisibleUntilCommitThenAtomic();
        testAbortDiscardsEverything();
        testNoOpenTransactionRaises();
        testOneOpenTransactionPerProducer();
        testTransactionPendingBytesBounded();
        testOversizedMessageRejectedAtProduceTime();
        testIsrFailureBlocksCommitAndLeavesTxnOpen();
        testCommitRetriesAfterClusterHeals();
        testSizeTriggerFlushesFullBatch();
        testLingerTriggerFlushesPartialBatch();
        testCompressionShrinksRepetitivePayload();
        testBackpressureWhenBoundReached();
        testBatchFeedsClusterInOrder();
        testInitialAssignmentBalanced();
        testMemberJoinMovesTheMinimum();
        testMemberLeavesOrphansSpreadOthersKeepTheirs();
        testLateLowSortingMemberMovesOne();
        testEvenDivisionLeaveKeepsSurvivorsPartitions();
        testStableAssignmentMovesNothing();
        testEvenDivisionJoinMovesOnlyTheNewcomerShare();
        testNoMembersReturnsEmpty();
        testParityProduceFetchHw();
        testParityIdempotentProduceDedupesRetry();
        testParityRetentionDeletesInactiveSegments();
        testParityCoordinatorLagAndRebalance();
        System.out.println("All KafkaBrokerV3 tests passed (" + checks + " checks).");
    }
}
