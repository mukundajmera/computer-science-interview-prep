import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import v3optimized.MessageQueueEvolutionSimulator;
import v3optimized.MessageQueueEvolutionSimulator.KafkaMessage;
import v3optimized.MessageQueueEvolutionSimulator.Message;
import v3optimized.MessageQueueEvolutionSimulator.PulsarFetchResult;

public class MessageQueueEvolutionSimulatorV3Test {
    private MessageQueueEvolutionSimulator sim;

    @BeforeEach
    public void setUp() {
        sim = new MessageQueueEvolutionSimulator();
    }

    private static void expectFailure(Runnable call, String message) {
        try {
            call.run();
        } catch (IllegalArgumentException e) {
            assertEquals(message, e.getMessage());
            return;
        }
        fail("expected IllegalArgumentException: " + message);
    }

    private int routed(String bindKey, String routingKey) {
        MessageQueueEvolutionSimulator s = new MessageQueueEvolutionSimulator();
        s.createExchange("x", "topic");
        s.createQueue("q");
        s.bindQueue("x", "q", bindKey);
        s.publishAmqp("x", routingKey, "m");
        return s.getQueueSize("q");
    }

    // --- Gen 1: routing and acknowledgement ---
    @Test
    public void publishingToAnUnknownExchangeFails() {
        expectFailure(() -> sim.publishAmqp("nope", "k", "m"), "Exchange not found: nope");
    }

    @Test
    public void routingRules() {
        assertEquals(1, routed("#", "anything.at.all"));
        assertEquals(1, routed("order.created", "order.created"));
        assertEquals(0, routed("order.created", "order.paid"));
        assertEquals(1, routed("order.*", "order.created"));
        assertEquals(0, routed("order.*", "user.signup"));
        assertEquals(0, routed("order.*", "ordex.created"));
        // the wildcard only checks the prefix, so a key equal to the prefix also matches
        assertEquals(1, routed("order.*", "order"));
        assertEquals(0, routed("other", "order.created"));
    }

    @Test
    public void messagesAreQueuedUnackedInPublishOrder() {
        sim.createExchange("x", "topic");
        sim.createQueue("q");
        sim.bindQueue("x", "q", "#");
        sim.publishAmqp("x", "k", "one");
        sim.publishAmqp("x", "k", "two");
        assertEquals(2, sim.getQueueSize("q"));
        Message first = sim.consumeAmqp("q");
        assertEquals("one", first.msg);
        assertFalse(first.acked);
    }

    @Test
    public void consumePeeksAndAckRemoves() {
        sim.createExchange("x", "topic");
        sim.createQueue("q");
        sim.bindQueue("x", "q", "#");
        sim.publishAmqp("x", "k", "one");
        sim.publishAmqp("x", "k", "two");
        assertEquals("one", sim.consumeAmqp("q").msg);
        assertEquals("one", sim.consumeAmqp("q").msg);
        assertEquals("one", sim.ackAmqp("q").msg);
        assertEquals(1, sim.getQueueSize("q"));
        assertEquals("two", sim.consumeAmqp("q").msg);
        assertEquals("two", sim.ackAmqp("q").msg);
        assertEquals(0, sim.getQueueSize("q"));
    }

    @Test
    public void emptyOrUnknownQueuesGiveNull() {
        sim.createQueue("q");
        assertNull(sim.consumeAmqp("q"));
        assertNull(sim.ackAmqp("q"));
        assertNull(sim.consumeAmqp("missing"));
        assertNull(sim.ackAmqp("missing"));
        assertEquals(0, sim.getQueueSize("missing"));
    }

    // --- Gen 2: partitions and offsets ---
    @Test
    public void creatingATopicTwiceKeepsTheFirstLayout() {
        sim.createTopicPartitions("t", 2);
        sim.publishKafka("t", 1, "kept");
        sim.createTopicPartitions("t", 5);
        expectFailure(() -> sim.publishKafka("t", 2, "m"), "Topic/Partition not found");
        assertEquals("kept", sim.consumeKafka("t", 1, "g").msg);
    }

    @Test
    public void publishReturnsOffsetsPerPartition() {
        sim.createTopicPartitions("t", 2);
        assertEquals(0, sim.publishKafka("t", 0, "a"));
        assertEquals(1, sim.publishKafka("t", 0, "b"));
        assertEquals(0, sim.publishKafka("t", 1, "c"));
        KafkaMessage second = sim.consumeKafka("t", 0, "g");
        assertEquals(0, second.offset);
        assertEquals("a", second.msg);
    }

    @Test
    public void unknownTopicOrPartitionFailsOnPublishAndConsume() {
        sim.createTopicPartitions("t", 2);
        expectFailure(() -> sim.publishKafka("nope", 0, "m"), "Topic/Partition not found");
        expectFailure(() -> sim.publishKafka("t", 2, "m"), "Topic/Partition not found");
        expectFailure(() -> sim.consumeKafka("nope", 0, "g"), "Topic/Partition not found");
        expectFailure(() -> sim.consumeKafka("t", 2, "g"), "Topic/Partition not found");
    }

    @Test
    public void consumeWithoutCommitRepeatsAndCommitAdvances() {
        sim.createTopicPartitions("t", 1);
        sim.publishKafka("t", 0, "a");
        sim.publishKafka("t", 0, "b");
        assertEquals("a", sim.consumeKafka("t", 0, "g").msg);
        assertEquals("a", sim.consumeKafka("t", 0, "g").msg);
        sim.commitOffsetKafka("t", 0, "g", 0);
        assertEquals("b", sim.consumeKafka("t", 0, "g").msg);
        assertEquals(1, sim.consumeKafka("t", 0, "g").offset);
        sim.commitOffsetKafka("t", 0, "g", 1);
        assertNull(sim.consumeKafka("t", 0, "g"));
    }

    @Test
    public void groupsAndPartitionsKeepSeparateOffsets() {
        sim.createTopicPartitions("t", 2);
        sim.publishKafka("t", 0, "p0");
        sim.publishKafka("t", 1, "p1");
        sim.commitOffsetKafka("t", 0, "g1", 0);
        assertNull(sim.consumeKafka("t", 0, "g1"));
        assertEquals("p0", sim.consumeKafka("t", 0, "g2").msg);
        assertEquals("p1", sim.consumeKafka("t", 1, "g1").msg);
    }

    @Test
    public void replayMovesTheOffsetBack() {
        sim.createTopicPartitions("t", 1);
        for (int i = 0; i < 3; i++) {
            sim.publishKafka("t", 0, "m" + i);
            sim.commitOffsetKafka("t", 0, "g", i);
        }
        assertNull(sim.consumeKafka("t", 0, "g"));
        sim.replayKafka("t", 0, "g", 1);
        assertEquals("m1", sim.consumeKafka("t", 0, "g").msg);
    }

    // --- Gen 3: segment roll and tiered storage ---
    @Test
    public void segmentsRollAfterThreeMessages() {
        sim.publishPulsar("tp", "a");
        sim.publishPulsar("tp", "b");
        assertEquals(0, sim.getTieredStorageSize("tp"));
        assertEquals(2, sim.getActiveLedgerSize("tp"));
        sim.publishPulsar("tp", "c");
        assertEquals(1, sim.getTieredStorageSize("tp"));
        assertEquals(0, sim.getActiveLedgerSize("tp"));
        sim.publishPulsar("tp", "d");
        assertEquals(1, sim.getActiveLedgerSize("tp"));
    }

    private void assertFetch(String source, String msg, PulsarFetchResult result) {
        assertEquals(source, result.source);
        assertEquals(msg, result.msg);
    }

    @Test
    public void consumeReadsColdThenActiveData() {
        for (int i = 0; i < 8; i++) {
            sim.publishPulsar("tp", "L" + i);
        }
        assertFetch("S3_TIERED", "L0", sim.consumePulsar("tp", 0));
        assertFetch("S3_TIERED", "L2", sim.consumePulsar("tp", 2));
        assertFetch("S3_TIERED", "L5", sim.consumePulsar("tp", 5));
        assertFetch("ACTIVE_BOOKIE", "L6", sim.consumePulsar("tp", 6));
        assertFetch("ACTIVE_BOOKIE", "L7", sim.consumePulsar("tp", 7));
        assertNull(sim.consumePulsar("tp", 8));
        assertNull(sim.consumePulsar("unknown", 0));
    }

    @Test
    public void partitionsDoNotShareSegments() {
        for (int i = 0; i < 3; i++) {
            sim.publishPulsar("one", "m" + i);
        }
        sim.publishPulsar("two", "x");
        assertEquals(1, sim.getTieredStorageSize("one"));
        assertEquals(0, sim.getTieredStorageSize("two"));
        assertNull(sim.consumePulsar("two", 1));
    }

    // --- v2: keyed partitioning ---
    private static int keyHash(String key) throws Exception {
        Method method = MessageQueueEvolutionSimulator.class.getDeclaredMethod("keyHash", String.class);
        method.setAccessible(true);
        return (Integer) method.invoke(null, key);
    }

    @Test
    public void keyHashMatchesTheStringHashWithUnsignedWrap() throws Exception {
        assertEquals(97, keyHash("a"));
        assertEquals(3105, keyHash("ab"));
        // 3458935471 does not fit a signed int, so it is stored as its 32-bit pattern
        assertEquals((int) 3458935471L, keyHash("user-1"));
        assertEquals(1097476992, keyHash("zzzzzzzzzzzz"));
        assertEquals(1996812, keyHash("\u00e9\uD83D\uDE00"));
    }

    @Test
    public void partitionForKeyIsTheHashModuloThePartitionCount() {
        sim.createTopicPartitions("t3", 3);
        sim.createTopicPartitions("t4", 4);
        String[] keys = {"a", "ab", "user-1", "user-2", "user-3"};
        int[] expected3 = {1, 0, 1, 2, 0};
        int[] expected4 = {1, 1, 3, 0, 1};
        for (int i = 0; i < keys.length; i++) {
            assertEquals(expected3[i], sim.partitionForKey("t3", keys[i]));
            assertEquals(expected4[i], sim.partitionForKey("t4", keys[i]));
        }
        assertEquals(0, sim.partitionForKey("t3", "\u00e9\uD83D\uDE00"));
    }

    @Test
    public void theSameKeyAlwaysGetsTheSamePartition() {
        sim.createTopicPartitions("t", 5);
        assertEquals(4, sim.partitionForKey("t", "order-9"));
        assertEquals(4, sim.partitionForKey("t", "order-9"));
    }

    @Test
    public void keyedPublishAppendsToTheKeyPartitionInOrder() {
        sim.createTopicPartitions("t", 3);
        assertArrayEquals(new int[] {1, 0}, sim.publishKafkaKeyed("t", "user-1", "first"));
        assertArrayEquals(new int[] {1, 1}, sim.publishKafkaKeyed("t", "user-1", "second"));
        assertArrayEquals(new int[] {2, 0}, sim.publishKafkaKeyed("t", "user-2", "other"));
        assertEquals("first", sim.consumeKafka("t", 1, "g").msg);
        sim.commitOffsetKafka("t", 1, "g", 0);
        assertEquals("second", sim.consumeKafka("t", 1, "g").msg);
        assertEquals("other", sim.consumeKafka("t", 2, "g").msg);
        assertNull(sim.consumeKafka("t", 0, "g"));
    }

    @Test
    public void keyedPublishingRejectsBadInput() {
        sim.createTopicPartitions("t", 3);
        sim.createTopicPartitions("empty", 0);
        expectFailure(() -> sim.partitionForKey("nope", "k"), "Topic/Partition not found");
        expectFailure(() -> sim.partitionForKey("empty", "k"), "Topic/Partition not found");
        expectFailure(() -> sim.publishKafkaKeyed("nope", "k", "m"), "Topic/Partition not found");
        expectFailure(() -> sim.partitionForKey("t", ""), "key must not be empty");
        expectFailure(() -> sim.publishKafkaKeyed("t", null, "m"), "key must not be empty");
        expectFailure(() -> sim.partitionForKey("nope", ""), "Topic/Partition not found");
        assertNull(sim.consumeKafka("t", 0, "g"));
        assertNull(sim.consumeKafka("t", 1, "g"));
        assertNull(sim.consumeKafka("t", 2, "g"));
    }

    // --- v3: batch polling ---
    private void fill(int count) {
        sim.createTopicPartitions("t", 2);
        for (int i = 0; i < count; i++) {
            sim.publishKafka("t", 0, "m" + i);
        }
    }

    private static String texts(List<KafkaMessage> batch) {
        StringBuilder out = new StringBuilder();
        for (KafkaMessage m : batch) {
            out.append(m.offset).append(':').append(m.msg).append(' ');
        }
        return out.toString().trim();
    }

    @Test
    public void aBatchReturnsTheNextMessagesAndMovesTheOffset() {
        fill(5);
        assertEquals("0:m0 1:m1", texts(sim.pollKafkaBatch("t", 0, "g", 2)));
        assertEquals("2:m2 3:m3", texts(sim.pollKafkaBatch("t", 0, "g", 2)));
        assertEquals("m4", sim.consumeKafka("t", 0, "g").msg);
    }

    @Test
    public void theLastBatchCanBeShortAndThenPollsAreEmpty() {
        fill(3);
        assertEquals(3, sim.pollKafkaBatch("t", 0, "g", 10).size());
        assertEquals(0, sim.pollKafkaBatch("t", 0, "g", 10).size());
        assertNull(sim.consumeKafka("t", 0, "g"));
    }

    @Test
    public void anEmptyPartitionGivesAnEmptyBatchAndLaterMessagesAreNotSkipped() {
        fill(5);
        assertEquals(0, sim.pollKafkaBatch("t", 1, "g", 3).size());
        sim.publishKafka("t", 1, "late");
        assertEquals("0:late", texts(sim.pollKafkaBatch("t", 1, "g", 3)));
    }

    @Test
    public void aBatchOfOneMatchesASingleConsumeAndCommit() {
        fill(5);
        assertEquals("0:m0", texts(sim.pollKafkaBatch("t", 0, "g", 1)));
        assertEquals("m1", sim.consumeKafka("t", 0, "g").msg);
    }

    @Test
    public void groupsPollIndependentlyAndReplayRewindsABatch() {
        fill(5);
        sim.pollKafkaBatch("t", 0, "g1", 4);
        assertEquals("0:m0 1:m1", texts(sim.pollKafkaBatch("t", 0, "g2", 2)));
        sim.replayKafka("t", 0, "g1", 1);
        assertEquals("1:m1", texts(sim.pollKafkaBatch("t", 0, "g1", 1)));
    }

    @Test
    public void theReturnedBatchIsACopyOfTheLogSlice() {
        fill(5);
        List<KafkaMessage> batch = sim.pollKafkaBatch("t", 0, "g", 2);
        batch.clear();
        sim.replayKafka("t", 0, "g", 0);
        assertEquals("0:m0 1:m1 2:m2 3:m3 4:m4", texts(sim.pollKafkaBatch("t", 0, "g", 9)));
    }

    @Test
    public void batchPollingRejectsBadInput() {
        fill(5);
        expectFailure(() -> sim.pollKafkaBatch("t", 0, "g", 0), "max_messages must be >= 1");
        expectFailure(() -> sim.pollKafkaBatch("t", 0, "g", -1), "max_messages must be >= 1");
        expectFailure(() -> sim.pollKafkaBatch("nope", 0, "g", 1), "Topic/Partition not found");
        expectFailure(() -> sim.pollKafkaBatch("t", 2, "g", 1), "Topic/Partition not found");
        expectFailure(() -> sim.pollKafkaBatch("nope", 0, "g", 0), "max_messages must be >= 1");
        assertEquals("m0", sim.consumeKafka("t", 0, "g").msg);
    }

    @Test
    public void aHugeLimitReturnsTheRemainderWithoutOverflow() {
        fill(4);
        assertEquals("0:m0", texts(sim.pollKafkaBatch("t", 0, "g", 1)));
        assertEquals("1:m1 2:m2 3:m3", texts(sim.pollKafkaBatch("t", 0, "g", Integer.MAX_VALUE)));
        assertNull(sim.consumeKafka("t", 0, "g"));
    }

    @Test
    public void aLimitExactlyAtTheLogSizeTakesEverything() {
        fill(4);
        assertEquals("0:m0 1:m1 2:m2 3:m3", texts(sim.pollKafkaBatch("t", 0, "g", 4)));
        assertNull(sim.consumeKafka("t", 0, "g"));
        assertEquals("0:m0 1:m1 2:m2", texts(sim.pollKafkaBatch("t", 0, "g2", 3)));
        assertEquals("m3", sim.consumeKafka("t", 0, "g2").msg);
    }
}
