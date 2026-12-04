import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Tests for the v3-production DurableQueue: sequential offsets, consume vs
 * commit semantics, forward-only commits, restart durability, and the
 * idempotent consumer. Plain main() style with explicit AssertionError
 * checks, matching this unit's MainTest.
 */
public final class DurableQueueV3Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) throws Exception {
        produceAssignsSequentialOffsetsPerPartition();
        consumeReadsAtCommittedOffsetWithoutAdvancing();
        stateSurvivesRestart();
        idempotentConsumerSkipsDuplicatesAndDlqsPoison();
        idempotentConsumerDedupsReplay();
        System.out.println("DurableQueueV3Test passed");
    }

    private static void deleteTree(Path dir) throws Exception {
        if (!Files.exists(dir)) {
            return;
        }
        Files.walk(dir)
                .sorted(java.util.Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.delete(p);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Map<Integer, Long>> offsetsOf(DurableQueue q) throws Exception {
        // consumerOffsets is private; the replay scenario needs to rewind a
        // committed offset, which the public forward-only API forbids.
        Field f = DurableQueue.class.getDeclaredField("consumerOffsets");
        f.setAccessible(true);
        return (Map<String, Map<Integer, Long>>) f.get(q);
    }

    private static void idempotentConsumerDedupsReplay() throws Exception {
        Path dir = Files.createTempDirectory("dq5");
        try {
            DurableQueue q = new DurableQueue(dir.toString(), 1);
            q.produce("k", "good");
            java.util.List<String> calls = new java.util.ArrayList<>();
            DurableQueue.IdempotentConsumer wrapper =
                    new DurableQueue.IdempotentConsumer(q, "g", 2);
            check(wrapper.consumeAndProcess(0, p -> calls.add(p)), "good should process");
            check(calls.size() == 1, "processor should run once");
            // Replay the same offset: the processor must NOT run again, and
            // the wrapper re-commits past the duplicate.
            offsetsOf(q).get("g").put(0, 0L);
            check(wrapper.consumeAndProcess(0, p -> calls.add(p)), "replay should report success");
            check(calls.size() == 1, "processor must not run on replay");
            check(offsetsOf(q).get("g").get(0) == 1L, "offset should be re-committed to 1");
        } finally {
            deleteTree(dir);
        }
    }

    private static void produceAssignsSequentialOffsetsPerPartition() throws Exception {
        Path dir = Files.createTempDirectory("dq1");
        DurableQueue q = new DurableQueue(dir.toString(), 4);
        long[] r0 = q.produce("same-key", "m0");
        long[] r1 = q.produce("same-key", "m1");
        long[] r2 = q.produce("same-key", "m2");
        check(r0[0] == r1[0] && r1[0] == r2[0], "same key should route to one partition");
        check(r0[1] == 0 && r1[1] == 1 && r2[1] == 2, "offsets should be sequential");
        check("m0".equals(q.consume("reader", (int) r0[0]).payload),
                "consume at offset 0 should return m0");
    }

    private static void consumeReadsAtCommittedOffsetWithoutAdvancing() throws Exception {
        Path dir = Files.createTempDirectory("dq2");
        DurableQueue q = new DurableQueue(dir.toString(), 1);
        q.produce("k", "first");
        q.produce("k", "second");
        check("first".equals(q.consume("g", 0).payload), "consume should read first");
        check("first".equals(q.consume("g", 0).payload), "no advance without commit");
        q.commitOffset("g", 0, 1);
        check("second".equals(q.consume("g", 0).payload), "after commit should read second");
        q.commitOffset("g", 0, 0);
        check("second".equals(q.consume("g", 0).payload), "commits only move forward");
        q.commitOffset("g", 0, 2);
        check(q.consume("g", 0) == null, "past the end should be null");
    }

    private static void stateSurvivesRestart() throws Exception {
        Path dir = Files.createTempDirectory("dq3");
        try {
            DurableQueue q = new DurableQueue(dir.toString(), 1);
            q.produce("k", "m0");
            q.produce("k", "m1");
            q.commitOffset("g", 0, 1);
            DurableQueue reopened = new DurableQueue(dir.toString(), 1);
            check("m1".equals(reopened.consume("g", 0).payload),
                    "reopened queue should resume from the committed offset");
            check("m0".equals(reopened.consume("other", 0).payload),
                    "a fresh group should start at offset 0 after restart");
            // The next-offset counter is recovered too: no offset reuse.
            long[] r = reopened.produce("k", "m2");
            check(r[1] == 2, "produce after reopen should get offset 2, got " + r[1]);
        } finally {
            deleteTree(dir);
        }
    }

    private static void idempotentConsumerSkipsDuplicatesAndDlqsPoison() throws Exception {
        Path dir = Files.createTempDirectory("dq4");
        DurableQueue q = new DurableQueue(dir.toString(), 1);
        q.produce("k", "good");
        q.produce("k", "poison");
        java.util.List<String> seen = new java.util.ArrayList<>();
        DurableQueue.IdempotentConsumer wrapper =
                new DurableQueue.IdempotentConsumer(q, "g", 2);
        check(wrapper.consumeAndProcess(0, p -> seen.add(p)), "good message should process");
        check(seen.size() == 1 && "good".equals(seen.get(0)), "seen should be [good]");
        DurableQueue.IdempotentConsumer.Processor boom = p -> {
            throw new RuntimeException("bad payload");
        };
        check(!wrapper.consumeAndProcess(0, boom), "poison should fail once");
        check(!wrapper.consumeAndProcess(0, boom), "poison should fail twice");
        check(wrapper.getDlq().size() == 1, "poison should be DLQ'd at max retries");
        check("poison".equals(wrapper.getDlq().get(0).payload), "DLQ should hold poison");
        check(q.consume("g", 0) == null, "offset should have moved past the DLQ'd poison");
    }
}
