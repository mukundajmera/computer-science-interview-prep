import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for the v2-extended Java track of event-bus-pubsub-broker. */
public class EventBusV2Test {

    private static final class RecordingConsumer implements Consumer {
        private final String id;
        final List<Message> messages = new ArrayList<>();
        private final Set<String> failIds;
        private final Map<String, Integer> failTimes;

        RecordingConsumer(String id) {
            this(id, Set.of(), Map.of());
        }

        RecordingConsumer(String id, Set<String> failIds, Map<String, Integer> failTimes) {
            this.id = id;
            this.failIds = failIds;
            this.failTimes = new HashMap<>(failTimes);
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public void consume(Message message) {
            if (failIds.contains(message.getId())) {
                throw new RuntimeException("always fails: " + message.getId());
            }
            int remaining = failTimes.getOrDefault(message.getId(), 0);
            if (remaining > 0) {
                failTimes.put(message.getId(), remaining - 1);
                throw new RuntimeException("transient failure: " + message.getId());
            }
            messages.add(message);
        }
    }

    private static List<String> ids(List<Message> messages) {
        List<String> ids = new ArrayList<>();
        for (Message m : messages) {
            ids.add(m.getId());
        }
        return ids;
    }

    // ---------- item 1: bounded back-pressure ----------

    @Test
    void boundedPartitionAcceptsUpToCapacityThenRejects() {
        BoundedPartition p = new BoundedPartition(new Partition(0), 2);
        assertNotNull(p.append("m1", "t", "a", null, 1));
        assertNotNull(p.append("m2", "t", "b", null, 2));
        assertNull(p.append("m3", "t", "c", null, 3));
        assertNull(p.append("m4", "t", "d", null, 4));
        assertEquals(2, p.getRejectedCount());
        assertEquals(2, p.size());
        assertEquals(List.of("m1", "m2"), ids(p.readFrom(0)));
    }

    @Test
    void boundedTopicPublishReportsRejectionWithoutThrowing() {
        BoundedTopic t = new BoundedTopic("orders", 1, new RoundRobinPartitionStrategy(), 1);
        BoundedTopic.PublishResult first = t.publish("m1", "p1", null, 1001);
        assertTrue(first.isAccepted());
        assertEquals("m1", first.getMessage().getId());
        BoundedTopic.PublishResult second = t.publish("m2", "p2", null, 1002);
        assertFalse(second.isAccepted());
        assertNull(second.getMessage());
        assertTrue(second.getReason().contains("full"));
        assertEquals(1, t.getPartition(0).getRejectedCount());
    }

    // ---------- item 2: manual ack / at-least-once ----------

    @Test
    void pollDoesNotAdvanceWithoutAckAndRedelivers() {
        Partition p = new Partition(0);
        p.append("m1", "t", "a", null, 1);
        RecordingConsumer c = new RecordingConsumer("c1");
        AcknowledgingConsumerGroup g = new AcknowledgingConsumerGroup("g");
        g.addConsumer(c);
        assertEquals(1, g.poll(p, 1));
        assertEquals(0, g.committedOffset(0));
        assertEquals(1, g.poll(p, 1));  // redelivery of the same message
        assertEquals(List.of("m1", "m1"), ids(c.messages));
        g.ack(0, 0);
        assertEquals(1, g.committedOffset(0));
        assertEquals(0, g.poll(p, 1));
    }

    @Test
    void consumerFailureLeavesMessageUnacked() {
        Partition p = new Partition(0);
        p.append("m1", "t", "a", null, 1);
        p.append("m2", "t", "b", null, 2);
        RecordingConsumer c = new RecordingConsumer("c1", Set.of(), Map.of("m1", 1));
        AcknowledgingConsumerGroup g = new AcknowledgingConsumerGroup("g");
        g.addConsumer(c);
        assertEquals(0, g.poll(p, 2));  // m1 fails, batch stops (order kept)
        assertEquals(2, g.poll(p, 2));  // retry: m1 now succeeds, then m2
        assertEquals(List.of("m1", "m2"), ids(c.messages));
    }

    @Test
    void pollRoundRobinsAcrossConsumers() {
        Partition p = new Partition(0);
        for (int i = 0; i < 4; i++) {
            p.append("m" + i, "t", "x", null, i);
        }
        RecordingConsumer c1 = new RecordingConsumer("c1");
        RecordingConsumer c2 = new RecordingConsumer("c2");
        AcknowledgingConsumerGroup g = new AcknowledgingConsumerGroup("g");
        g.addConsumer(c1);
        g.addConsumer(c2);
        assertEquals(4, g.poll(p, 4));
        assertEquals(List.of("m0", "m2"), ids(c1.messages));
        assertEquals(List.of("m1", "m3"), ids(c2.messages));
    }

    @Test
    void emptyGroupPollsNothing() {
        Partition p = new Partition(0);
        p.append("m1", "t", "a", null, 1);
        assertEquals(0, new AcknowledgingConsumerGroup("g").poll(p, 1));
    }

    // ---------- item 3: retry + dead-letter ----------

    @Test
    void transientFailureRetriesUntilSuccess() {
        Partition p = new Partition(0);
        p.append("m1", "t", "a", null, 1);
        Partition dlq = new Partition(0);
        RecordingConsumer c = new RecordingConsumer("c1", Set.of(), Map.of("m1", 2));
        RetryingConsumerGroup g = new RetryingConsumerGroup("g", 3);
        g.addConsumer(c);
        assertEquals(0, g.poll(p, dlq, 1));  // attempt 1 fails
        assertEquals(0, g.poll(p, dlq, 1));  // attempt 2 fails
        assertEquals(1, g.poll(p, dlq, 1));  // attempt 3 succeeds
        assertEquals(1, g.committedOffset(0));
        assertTrue(g.getDeadLetters().isEmpty());
        assertEquals(0, dlq.size());
        assertEquals(List.of("m1"), ids(c.messages));
    }

    @Test
    void persistentFailureDeadLettersAndUnblocksLaterMessages() {
        Partition p = new Partition(0);
        p.append("poison", "orders", "bad", null, 1);
        p.append("m2", "orders", "good", null, 2);
        Partition dlq = new Partition(0);
        RecordingConsumer c = new RecordingConsumer("c1", Set.of("poison"), Map.of());
        RetryingConsumerGroup g = new RetryingConsumerGroup("g", 2);
        g.addConsumer(c);

        assertEquals(0, g.poll(p, dlq, 10));  // attempt 1 fails -> retry pending
        assertEquals(1, g.poll(p, dlq, 10));  // attempt 2 exhausts -> DLQ, then m2
        assertEquals(2, g.committedOffset(0));

        List<RetryingConsumerGroup.DeadLetter> letters = g.getDeadLetters();
        assertEquals(1, letters.size());
        RetryingConsumerGroup.DeadLetter letter = letters.get(0);
        assertEquals("poison", letter.getMessageId());
        assertEquals("orders", letter.getOriginalTopic());
        assertEquals(0, letter.getOriginalOffset());
        assertEquals(2, letter.getAttempts());
        assertTrue(letter.getLastError().contains("RuntimeException"));

        assertEquals(1, dlq.size());
        Message dead = dlq.readFrom(0).get(0);
        assertEquals("orders.DLQ", dead.getTopicName());
        assertEquals("bad", dead.getPayload());
        assertEquals(List.of("m2"), ids(c.messages));
    }

    /** Round-1 review: a full bounded DLQ must not ack or record - the
     * message stays pending and the batch stops. */
    @Test
    void dlqFullBlocksWithoutLoss() {
        Partition p = new Partition(0);
        for (int i = 0; i < 3; i++) {
            p.append("poison" + i, "t", "bad", null, i);
        }
        BoundedPartition dlq = new BoundedPartition(new Partition(9), 1);
        RecordingConsumer c = new RecordingConsumer("c1",
                Set.of("poison0", "poison1", "poison2"), Map.of());
        RetryingConsumerGroup g = new RetryingConsumerGroup("g", 1);
        g.addConsumer(c);
        assertEquals(0, g.poll(p, dlq, 10));
        // poison0 dead-lettered; poison1 blocked on the full DLQ: not
        // acked, not recorded, batch stopped.
        assertEquals(1, dlq.size());
        assertEquals(1, g.getDeadLetters().size());
        assertEquals(1, g.committedOffset(0));
        // Still blocked on the next poll; nothing silently lost.
        assertEquals(0, g.poll(p, dlq, 10));
        assertEquals(1, dlq.size());
        assertEquals(1, g.getDeadLetters().size());
        assertEquals(1, g.committedOffset(0));
    }

    /** Round-1 review: a stale/buggy ack must not skip unseen messages. */
    @Test
    void ackRejectsNeverDeliveredOffsets() {
        AcknowledgingConsumerGroup g = new AcknowledgingConsumerGroup("g");
        assertThrows(IllegalArgumentException.class, () -> g.ack(0, 100));
        Partition p = new Partition(0);
        p.append("m1", "t", "a", null, 1);
        g.addConsumer(new RecordingConsumer("c1"));
        assertEquals(1, g.poll(p, 1));
        g.ack(0, 0);
        assertEquals(1, g.committedOffset(0));
        assertThrows(IllegalArgumentException.class, () -> g.ack(0, 5));
    }

    /** Round-1 review (both reviewers): manual-ack groups are naturally
     * used by acking inside the callback; Java monitors are reentrant,
     * and this pins the behaviour. */
    @Test
    void ackInsideConsumeCallbackDoesNotDeadlock() {
        Partition p = new Partition(0);
        p.append("m1", "t", "a", null, 1);
        AcknowledgingConsumerGroup g = new AcknowledgingConsumerGroup("g");
        g.addConsumer(new Consumer() {
            @Override
            public String getId() {
                return "c1";
            }

            @Override
            public void consume(Message message) {
                g.ack(message.getPartitionId(), message.getOffset());
            }
        });
        assertEquals(1, g.poll(p, 1));
        assertEquals(1, g.committedOffset(0));
        assertEquals(0, g.poll(p, 1));
    }

    /** Round-1 review (A): the retry group's lock is reentrant too. */
    @Test
    void deadLettersReadInsideConsumeCallbackDoesNotDeadlock() {
        Partition p = new Partition(0);
        p.append("m1", "t", "a", null, 1);
        Partition dlq = new Partition(0);
        RetryingConsumerGroup g = new RetryingConsumerGroup("g", 2);
        List<Integer> seen = new ArrayList<>();
        g.addConsumer(new Consumer() {
            @Override
            public String getId() {
                return "c1";
            }

            @Override
            public void consume(Message message) {
                seen.add(g.getDeadLetters().size());
            }
        });
        assertEquals(1, g.poll(p, dlq, 1));
        assertEquals(List.of(0), seen);
    }

    @Test
    void deadLetteredMessageIsNotRedelivered() {
        Partition p = new Partition(0);
        p.append("poison", "t", "bad", null, 1);
        Partition dlq = new Partition(0);
        RecordingConsumer c = new RecordingConsumer("c1", Set.of("poison"), Map.of());
        RetryingConsumerGroup g = new RetryingConsumerGroup("g", 1);
        g.addConsumer(c);
        assertEquals(0, g.poll(p, dlq, 1));  // single attempt -> straight to DLQ
        assertEquals(1, g.getDeadLetters().size());
        assertEquals(0, g.poll(p, dlq, 1));  // nothing left to deliver
        assertEquals(1, dlq.size());
    }
}
