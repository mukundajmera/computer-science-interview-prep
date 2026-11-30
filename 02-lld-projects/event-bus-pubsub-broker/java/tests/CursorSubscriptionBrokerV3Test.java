import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CursorSubscriptionBrokerV3Test {

    @Test
    void publishThenPollRoundTripsInOrder() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 2, 16);
        broker.subscribe("s1", true);
        broker.publish("m1", null);
        broker.publish("m2", null);
        broker.publish("m3", null);
        List<Message> out = broker.poll("s1", 10);
        assertEquals(3, out.size());
        // ordering is per partition: round-robin puts m1,m3 on p0 and m2 on p1
        assertEquals("m1", out.get(0).getPayload());
        assertEquals("m3", out.get(1).getPayload());
        assertEquals("m2", out.get(2).getPayload());
        assertTrue(broker.poll("s1", 10).isEmpty()); // cursor advanced
    }

    @Test
    void keyedMessagesLandOnOnePartition() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 4, 16);
        broker.subscribe("s1", true);
        broker.publish("a", "user-7");
        broker.publish("b", "user-7");
        broker.publish("c", "user-7");
        List<Message> out = broker.poll("s1", 10);
        assertEquals(3, out.size());
        long partition = out.get(0).getPartitionId();
        assertTrue(out.stream().allMatch(m -> m.getPartitionId() == partition));
        assertEquals(0, out.get(0).getOffset());
        assertEquals(1, out.get(1).getOffset()); // per-key ordering preserved
    }

    @Test
    void subscribersHaveIndependentCursors() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 1, 16);
        broker.subscribe("fast", true);
        broker.publish("m1", null);
        assertEquals(1, broker.poll("fast", 10).size());
        broker.subscribe("slow", true); // starts at retained base: sees m1 too
        List<Message> out = broker.poll("slow", 10);
        assertEquals(1, out.size());
        assertEquals("m1", out.get(0).getPayload());
    }

    @Test
    void lateSubscriberWithoutFromBeginningSeesOnlyNew() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 1, 16);
        broker.publish("old", null);
        broker.subscribe("late", false);
        broker.publish("new", null);
        List<Message> out = broker.poll("late", 10);
        assertEquals(1, out.size());
        assertEquals("new", out.get(0).getPayload());
    }

    @Test
    void backpressureRejectsWhenSlowestSubscriberLags() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 1, 2);
        broker.subscribe("stuck", true);
        assertNotNull(broker.publish("m1", null));
        assertNotNull(broker.publish("m2", null));
        assertNull(broker.publish("m3", null)); // full and m1 unconsumed -> reject
        assertEquals(1, broker.rejectedCount(0));
    }

    @Test
    void evictionAdvancesBaseOnceAllCursorsPass() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 1, 2);
        broker.subscribe("s1", true);
        broker.publish("m1", null);
        broker.publish("m2", null);
        broker.poll("s1", 10); // cursor now past m1 and m2
        assertNotNull(broker.publish("m3", null)); // evicts m1 instead of rejecting
        assertEquals(1, broker.baseOffset(0));
        broker.subscribe("new", true); // starts at retained base, cannot see m1
        List<Message> out = broker.poll("new", 10);
        assertEquals(2, out.size());
        assertEquals("m2", out.get(0).getPayload());
    }

    @Test
    void laggingSubscriberPinsRetentionForEveryone() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 1, 2);
        broker.subscribe("caught-up", true);
        broker.subscribe("lagging", true);
        broker.publish("m1", null);
        broker.publish("m2", null);
        broker.poll("caught-up", 10);
        assertNull(broker.publish("m3", null)); // lagging still needs m1
        // the caught-up subscriber is unaffected: nothing new for it
        assertTrue(broker.poll("caught-up", 10).isEmpty());
        broker.poll("lagging", 10); // now everyone passed m1
        assertNotNull(broker.publish("m3", null));
    }

    @Test
    void lagTracksUnconsumedMessages() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("t", 2, 16);
        broker.subscribe("s1", true);
        broker.publish("a", null);
        broker.publish("b", null);
        assertEquals(1, broker.lag("s1", 0));
        assertEquals(1, broker.lag("s1", 1));
        broker.poll("s1", 1); // one message from each partition
        assertEquals(0, broker.lag("s1", 0));
        assertEquals(0, broker.lag("s1", 1));
    }
}
