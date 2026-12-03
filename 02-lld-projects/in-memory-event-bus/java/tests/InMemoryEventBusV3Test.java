import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import v3_optimized.InMemoryEventBus;

// Plain main test, same style as the unit's other Java tests (no JUnit needed).
// Tests for the v3-optimized track: compile with java/v3-optimized (package v3_optimized).
public class InMemoryEventBusV3Test {

    private static void assertEquals(Object expected, Object actual) {
        if (expected == null && actual == null) return;
        if (expected != null && expected.equals(actual)) return;
        throw new RuntimeException("Assertion failed: expected " + expected + " but got " + actual);
    }

    private static void assertTrue(boolean condition) {
        if (!condition) throw new RuntimeException("Assertion failed: expected true");
    }

    private static void assertFalse(boolean condition) {
        if (condition) throw new RuntimeException("Assertion failed: expected false");
    }

    /** Handler that blocks on the first event until released, so the queue state is deterministic. */
    private static class Gated implements java.util.function.Consumer<Object> {
        final List<Object> received = Collections.synchronizedList(new ArrayList<>());
        final CountDownLatch started = new CountDownLatch(1);
        final CountDownLatch gate = new CountDownLatch(1);

        public void accept(Object event) {
            received.add(event);
            started.countDown();
            try { gate.await(5, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    private static InMemoryEventBus busWithFullQueue(Gated handler, InMemoryEventBus.QueuePolicy policy) throws Exception {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 1);
        bus.subscribe("t", handler, 1, policy);
        bus.publish("t", "m1", 0);
        assertTrue(handler.started.await(2, TimeUnit.SECONDS));
        bus.publish("t", "m2", 0); // worker is busy with m1, so m2 fills the capacity-1 queue
        return bus;
    }

    public static void testPartitionKeyUsesAbsoluteValueModuloPartitionCount() {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 3);
        bus.subscribe("g", "t");
        bus.publish("t", "a", 0);
        bus.publish("t", "b", 4);
        bus.publish("t", "c", -1); // abs(-1) % 3 = 1
        bus.publish("t", "d", 3);
        assertEquals("a", bus.poll("g", "t", 0));
        bus.commitOffset("g", "t", 0, 1);
        assertEquals("d", bus.poll("g", "t", 0));
        assertEquals("b", bus.poll("g", "t", 1));
        bus.commitOffset("g", "t", 1, 1);
        assertEquals("c", bus.poll("g", "t", 1));
        assertEquals(null, bus.poll("g", "t", 2));
        System.out.println("testPartitionKeyUsesAbsoluteValueModuloPartitionCount passed.");
    }

    public static void testGroupsKeepSeparateOffsetsAndCommitNeverMovesBack() {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 1);
        bus.subscribe("g1", "t");
        bus.subscribe("g2", "t");
        bus.publish("t", "m0", 0);
        bus.publish("t", "m1", 0);
        bus.publish("t", "m2", 0);
        bus.commitOffset("g1", "t", 0, 2);
        bus.commitOffset("g1", "t", 0, 1); // lower offset is ignored
        assertEquals("m2", bus.poll("g1", "t", 0));
        assertEquals("m0", bus.poll("g2", "t", 0));
        System.out.println("testGroupsKeepSeparateOffsetsAndCommitNeverMovesBack passed.");
    }

    public static void testPollReturnsNullWhenNotSubscribedOrCaughtUp() {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 1);
        assertEquals(null, bus.poll("g", "t", 0)); // group never subscribed
        bus.subscribe("g", "t");
        assertEquals(null, bus.poll("g", "t", 0)); // nothing published yet
        bus.publish("t", "m0", 0);
        bus.commitOffset("g", "t", 0, 1);
        assertEquals(null, bus.poll("g", "t", 0)); // caught up
        assertEquals(null, bus.poll("g", "missing", 0));
        System.out.println("testPollReturnsNullWhenNotSubscribedOrCaughtUp passed.");
    }

    public static void testRejectPolicyThrowsWhenTheQueueIsFull() throws Exception {
        Gated handler = new Gated();
        InMemoryEventBus bus = busWithFullQueue(handler, InMemoryEventBus.QueuePolicy.REJECT);
        try {
            bus.publish("t", "m3", 0);
            throw new RuntimeException("Assertion failed: expected the full queue to reject m3");
        } catch (RuntimeException e) {
            assertEquals("Queue is full", e.getMessage());
        } finally {
            handler.gate.countDown();
            bus.unsubscribeAll();
        }
        System.out.println("testRejectPolicyThrowsWhenTheQueueIsFull passed.");
    }

    public static void testDropPolicySilentlyDropsTheOverflowEvent() throws Exception {
        Gated handler = new Gated();
        InMemoryEventBus bus = busWithFullQueue(handler, InMemoryEventBus.QueuePolicy.DROP);
        bus.publish("t", "m3", 0); // dropped, no exception
        handler.gate.countDown();
        bus.unsubscribeAll();
        assertEquals(java.util.Arrays.asList("m1", "m2"), new ArrayList<>(handler.received));
        System.out.println("testDropPolicySilentlyDropsTheOverflowEvent passed.");
    }

    public static void testBlockPolicyDeliversEveryEventInOrder() throws Exception {
        Gated handler = new Gated();
        InMemoryEventBus bus = busWithFullQueue(handler, InMemoryEventBus.QueuePolicy.BLOCK);
        Thread publisher = new Thread(() -> bus.publish("t", "m3", 0));
        publisher.start();
        publisher.join(300);
        assertTrue(publisher.isAlive()); // blocked on the full queue
        handler.gate.countDown();
        publisher.join(3000);
        assertFalse(publisher.isAlive());
        bus.unsubscribeAll();
        assertEquals(java.util.Arrays.asList("m1", "m2", "m3"), new ArrayList<>(handler.received));
        System.out.println("testBlockPolicyDeliversEveryEventInOrder passed.");
    }

    public static void testFailingHandlerDoesNotStopLaterEvents() throws Exception {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 1);
        List<Object> seen = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch done = new CountDownLatch(1);
        bus.subscribe("t", e -> {
            seen.add(e);
            if ("bad".equals(e)) throw new IllegalStateException("boom");
            done.countDown();
        }, 4, InMemoryEventBus.QueuePolicy.BLOCK);
        bus.publish("t", "bad", 0);
        bus.publish("t", "good", 0);
        assertTrue(done.await(2, TimeUnit.SECONDS));
        bus.unsubscribeAll();
        assertEquals(java.util.Arrays.asList("bad", "good"), new ArrayList<>(seen));
        System.out.println("testFailingHandlerDoesNotStopLaterEvents passed.");
    }

    public static void testConcurrentPublishersLoseNothingAndKeepPerKeyOrder() throws Exception {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 4);
        bus.subscribe("g", "t");
        Thread[] threads = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int key = i;
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 100; j++) bus.publish("t", key + ":" + j, key);
            });
            threads[i].start();
        }
        for (Thread t : threads) t.join();
        for (int p = 0; p < 4; p++) {
            bus.commitOffset("g", "t", p, 0);
            assertEquals(p + ":0", bus.poll("g", "t", p));
            bus.commitOffset("g", "t", p, 99);
            assertEquals(p + ":99", bus.poll("g", "t", p)); // order kept: last in is last out
            bus.commitOffset("g", "t", p, 100);
            assertEquals(null, bus.poll("g", "t", p)); // exactly 100 events
        }
        System.out.println("testConcurrentPublishersLoseNothingAndKeepPerKeyOrder passed.");
    }

    private static InMemoryEventBus retryBus() {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 1);
        bus.subscribe("g", "t");
        bus.publish("t", "m0", 0);
        bus.publish("t", "m1", 0);
        return bus;
    }

    public static void testFailedEventIsRedeliveredBeforeTheNextPartitionEvent() {
        InMemoryEventBus bus = retryBus();
        assertEquals("m0", bus.poll("g", "t", 0));
        bus.failEvent("g", "t", "m0");
        assertEquals("m0", bus.poll("g", "t", 0)); // from the retry queue, and the entry is consumed
        assertEquals("m0", bus.poll("g", "t", 0)); // then the partition at the uncommitted offset
        bus.commitOffset("g", "t", 0, 1);
        assertEquals("m1", bus.poll("g", "t", 0));
        System.out.println("testFailedEventIsRedeliveredBeforeTheNextPartitionEvent passed.");
    }

    public static void testRetriesAreServedFirstInFailOrderAndPerGroup() {
        InMemoryEventBus bus = retryBus();
        bus.subscribe("other", "t");
        bus.failEvent("g", "t", "x");
        bus.failEvent("g", "t", "y");
        assertEquals("m0", bus.poll("other", "t", 0)); // other group has its own retry queue
        assertEquals("x", bus.poll("g", "t", 0));
        assertEquals("y", bus.poll("g", "t", 0));
        assertEquals("m0", bus.poll("g", "t", 0));
        System.out.println("testRetriesAreServedFirstInFailOrderAndPerGroup passed.");
    }

    public static void testFourthFailureMovesTheEventToTheDeadLetterQueue() {
        InMemoryEventBus bus = retryBus();
        for (int i = 0; i < 3; i++) bus.failEvent("g", "t", "m0");
        assertFalse(bus.getDlq().containsKey("g_t"));
        bus.failEvent("g", "t", "m0");
        assertEquals(java.util.Arrays.asList("m0"), new ArrayList<>(bus.getDlq().get("g_t")));
        // Pinned as current behavior: each failure queued a copy and only one copy is removed on the way
        // to the DLQ, so two retries of the dead event are still served.
        bus.commitOffset("g", "t", 0, 2);
        assertEquals("m0", bus.poll("g", "t", 0));
        assertEquals("m0", bus.poll("g", "t", 0));
        assertEquals(null, bus.poll("g", "t", 0));
        System.out.println("testFourthFailureMovesTheEventToTheDeadLetterQueue passed.");
    }

    public static void testFailureCountsAreTrackedPerEventAndPerGroup() {
        InMemoryEventBus bus = retryBus();
        for (int i = 0; i < 4; i++) bus.failEvent("g", "t", "a");
        bus.failEvent("g", "t", "b");
        bus.failEvent("h", "t", "a");
        assertEquals(1, bus.getDlq().size());
        assertEquals(java.util.Arrays.asList("a"), new ArrayList<>(bus.getDlq().get("g_t")));
        System.out.println("testFailureCountsAreTrackedPerEventAndPerGroup passed.");
    }

    public static void testPartitionSizeCountsPublishedEvents() {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("t", 2);
        bus.publish("t", "a", 0);
        bus.publish("t", "b", 0);
        bus.publish("t", "c", 1);
        assertEquals(2, bus.getTopics().get("t").getPartitions().get(0).size());
        assertEquals(1, bus.getTopics().get("t").getPartitions().get(1).size());
        System.out.println("testPartitionSizeCountsPublishedEvents passed.");
    }

    public static void main(String[] args) throws Exception {
        testPartitionKeyUsesAbsoluteValueModuloPartitionCount();
        testGroupsKeepSeparateOffsetsAndCommitNeverMovesBack();
        testPollReturnsNullWhenNotSubscribedOrCaughtUp();
        testRejectPolicyThrowsWhenTheQueueIsFull();
        testDropPolicySilentlyDropsTheOverflowEvent();
        testBlockPolicyDeliversEveryEventInOrder();
        testFailingHandlerDoesNotStopLaterEvents();
        testConcurrentPublishersLoseNothingAndKeepPerKeyOrder();
        testFailedEventIsRedeliveredBeforeTheNextPartitionEvent();
        testRetriesAreServedFirstInFailOrderAndPerGroup();
        testFourthFailureMovesTheEventToTheDeadLetterQueue();
        testFailureCountsAreTrackedPerEventAndPerGroup();
        testPartitionSizeCountsPublishedEvents();
    }
}
