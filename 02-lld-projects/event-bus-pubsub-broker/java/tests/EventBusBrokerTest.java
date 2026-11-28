import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit and concurrency tests for the v1-basic Event Bus / Pub-Sub Broker.
 */
public class EventBusBrokerTest {

    private static final long BASE_EPOCH_MILLIS = 1700000000000L;

    private MutableClock clock;
    private Broker broker;
    private Producer producer;

    private static final class MutableClock extends Clock {
        private final AtomicLong currentMillis;

        MutableClock(long initialMillis) {
            this.currentMillis = new AtomicLong(initialMillis);
        }

        void advanceMillis(long delta) {
            currentMillis.addAndGet(delta);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(currentMillis.get());
        }

        @Override
        public long millis() {
            return currentMillis.get();
        }
    }

    private static final class RecordingConsumer implements Consumer {
        private final String id;
        private final List<Message> received = new CopyOnWriteArrayList<>();

        RecordingConsumer(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public void consume(Message message) {
            received.add(message);
        }

        List<Message> getReceived() {
            return received;
        }
    }

    @BeforeEach
    void setUp() {
        Broker.resetInstance();
        clock = new MutableClock(BASE_EPOCH_MILLIS);
        broker = new Broker(clock);
        producer = new Producer("test-producer", broker);
    }

    @AfterEach
    void tearDown() {
        Broker.resetInstance();
    }

    @Test
    void testCreateListAndDeleteTopic() {
        broker.createTopic("payments", 3);
        broker.createTopic("analytics", 2);
        broker.createTopic("orders", 4);

        assertEquals(List.of("analytics", "orders", "payments"), broker.listTopics());
        assertThrows(IllegalArgumentException.class, () -> broker.createTopic("orders", 2));

        assertTrue(broker.deleteTopic("orders"));
        assertFalse(broker.deleteTopic("orders"));
        assertEquals(List.of("analytics", "payments"), broker.listTopics());
    }

    @Test
    void testKeyHashCrc32FixedVectors() {
        KeyHashPartitionStrategy strategy = new KeyHashPartitionStrategy();

        assertEquals(1, strategy.selectPartition("order-1001", 4));
        assertEquals(3, strategy.selectPartition("user-42", 4));
        assertEquals(2, strategy.selectPartition("event-\u03b1\u03b2\u03b3", 5));
    }

    @Test
    void testPublishWithKeyAlwaysLandsInSamePartition() {
        broker.createTopic("orders", 4);

        Set<Integer> partitions = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            Message msg = producer.publish("orders", "event-" + i, "order-1001");
            partitions.add(msg.getPartitionId());
            assertEquals(i, msg.getOffset());
        }
        assertEquals(Set.of(1), partitions);
    }

    @Test
    void testPublishWithNullKeyUsesRoundRobin() {
        broker.createTopic("events", 3);

        List<Integer> assigned = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Message msg = producer.publish("events", "payload-" + i, null);
            assigned.add(msg.getPartitionId());
        }
        assertEquals(List.of(0, 1, 2, 0, 1, 2), assigned);
    }

    @Test
    void testOrderingPreservedWithinPartition() {
        broker.createTopic("orders", 4);
        RecordingConsumer consumer = new RecordingConsumer("c1");
        broker.subscribe("orders", "order-group", consumer);

        for (int i = 0; i < 15; i++) {
            producer.publish("orders", "step-" + i, "order-1001");
        }

        List<Message> received = consumer.getReceived();
        assertEquals(15, received.size());
        for (int i = 0; i < 15; i++) {
            assertEquals("step-" + i, received.get(i).getPayload());
            assertEquals(i, received.get(i).getOffset());
            assertEquals(1, received.get(i).getPartitionId());
        }
    }

    @Test
    void testConsumerGroupLoadBalancingRoundRobin() {
        broker.createTopic("jobs", 2);
        RecordingConsumer workerA = new RecordingConsumer("worker-a");
        RecordingConsumer workerB = new RecordingConsumer("worker-b");
        broker.subscribe("jobs", "workers", workerA);
        broker.subscribe("jobs", "workers", workerB);

        for (int i = 0; i < 6; i++) {
            producer.publish("jobs", "job-" + i, "fixed-key");
        }

        assertEquals(3, workerA.getReceived().size());
        assertEquals(3, workerB.getReceived().size());
        assertEquals(List.of("job-0", "job-2", "job-4"), payloads(workerA.getReceived()));
        assertEquals(List.of("job-1", "job-3", "job-5"), payloads(workerB.getReceived()));
    }

    @Test
    void testBroadcastAcrossMultipleConsumerGroups() {
        broker.createTopic("notifications", 3);
        RecordingConsumer emailConsumer = new RecordingConsumer("email-1");
        RecordingConsumer pushConsumer = new RecordingConsumer("push-1");
        RecordingConsumer soloConsumer = new RecordingConsumer("audit-solo");

        broker.subscribe("notifications", "email-group", emailConsumer);
        broker.subscribe("notifications", "push-group", pushConsumer);
        broker.subscribe("notifications", soloConsumer);

        producer.publish("notifications", "welcome", "user-42");
        producer.publish("notifications", "receipt", "user-42");

        assertEquals(List.of("welcome", "receipt"), payloads(emailConsumer.getReceived()));
        assertEquals(List.of("welcome", "receipt"), payloads(pushConsumer.getReceived()));
        assertEquals(List.of("welcome", "receipt"), payloads(soloConsumer.getReceived()));
    }

    @Test
    void testRetainedBacklogDeliveredOnLateSubscribe() {
        broker.createTopic("logs", 2);
        producer.publish("logs", "log-0", "svc-a");
        producer.publish("logs", "log-1", "svc-a");
        producer.publish("logs", "log-2", "svc-a");

        RecordingConsumer lateGroupA = new RecordingConsumer("late-a");
        broker.subscribe("logs", "group-a", lateGroupA);
        assertEquals(List.of("log-0", "log-1", "log-2"), payloads(lateGroupA.getReceived()));

        // A second consumer joining the same group does not replay already-delivered messages.
        RecordingConsumer secondInGroupA = new RecordingConsumer("late-a-2");
        broker.subscribe("logs", "group-a", secondInGroupA);
        assertTrue(secondInGroupA.getReceived().isEmpty());

        // A distinct group subscribing later receives the full retained backlog independently.
        RecordingConsumer lateGroupB = new RecordingConsumer("late-b");
        broker.subscribe("logs", "group-b", lateGroupB);
        assertEquals(List.of("log-0", "log-1", "log-2"), payloads(lateGroupB.getReceived()));
    }

    @Test
    void testDeleteTopicPreventsFurtherPublishAndSubscribe() {
        broker.createTopic("temp", 2);
        RecordingConsumer consumer = new RecordingConsumer("c1");
        broker.subscribe("temp", "g1", consumer);
        producer.publish("temp", "before-delete", "k1");
        assertEquals(1, consumer.getReceived().size());

        assertTrue(broker.deleteTopic("temp"));
        assertThrows(IllegalArgumentException.class, () -> producer.publish("temp", "after", "k1"));
        assertThrows(
                IllegalArgumentException.class,
                () -> broker.subscribe("temp", "g2", new RecordingConsumer("c2")));
    }

    @Test
    void testConcurrentPublishingFromEightThreadsNoLostMessages() throws Exception {
        final int threads = 8;
        final int messagesPerThread = 100;
        final int totalMessages = threads * messagesPerThread;

        broker.createTopic("high-volume", 4);
        RecordingConsumer consumer = new RecordingConsumer("collector");
        broker.subscribe("high-volume", "collectors", consumer);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(threads);
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());

        for (int t = 0; t < threads; t++) {
            final int threadId = t;
            pool.submit(() -> {
                try {
                    startGate.await();
                    Producer threadProducer = new Producer("p-" + threadId, broker);
                    for (int i = 0; i < messagesPerThread; i++) {
                        String key = "key-" + (threadId % 4);
                        threadProducer.publish("high-volume", "t" + threadId + "-m" + i, key);
                    }
                } catch (Throwable ex) {
                    errors.add(ex);
                } finally {
                    doneGate.countDown();
                }
            });
        }

        startGate.countDown();
        assertTrue(doneGate.await(5, TimeUnit.SECONDS), "Publisher threads timed out");
        pool.shutdownNow();

        assertTrue(errors.isEmpty(), "Unexpected concurrent errors: " + errors);

        Topic topic = broker.getTopic("high-volume");
        int retainedTotal = 0;
        for (Partition partition : topic.getPartitions()) {
            List<Message> records = partition.readFrom(0);
            for (int i = 0; i < records.size(); i++) {
                assertEquals(i, records.get(i).getOffset());
            }
            retainedTotal += records.size();
        }
        assertEquals(totalMessages, retainedTotal);

        Set<String> deliveredPayloads = new HashSet<>(payloads(consumer.getReceived()));
        assertEquals(totalMessages, consumer.getReceived().size());
        assertEquals(totalMessages, deliveredPayloads.size());
    }

    @Test
    void testUnsubscribeStopsDeliveryAndResumesFromSavedOffset() {
        broker.createTopic("alerts", 2);
        RecordingConsumer c1 = new RecordingConsumer("c1");
        broker.subscribe("alerts", "ops", c1);

        producer.publish("alerts", "alert-1", "host-1");
        assertEquals(List.of("alert-1"), payloads(c1.getReceived()));

        assertTrue(broker.unsubscribe("alerts", "ops", "c1"));
        assertFalse(broker.unsubscribe("alerts", "ops", "c1"));

        producer.publish("alerts", "alert-2", "host-1");
        assertEquals(List.of("alert-1"), payloads(c1.getReceived()));

        // Re-subscribing to the same group delivers the missed message without replaying alert-1.
        RecordingConsumer c2 = new RecordingConsumer("c2");
        broker.subscribe("alerts", "ops", c2);
        assertEquals(List.of("alert-2"), payloads(c2.getReceived()));
    }

    @Test
    void testFaultyConsumerIsolatedFromOtherGroups() {
        broker.createTopic("metrics", 2);
        Consumer faulty = new Consumer() {
            @Override
            public String getId() {
                return "faulty-1";
            }

            @Override
            public void consume(Message message) {
                throw new IllegalStateException("Simulated consumer failure");
            }
        };
        RecordingConsumer healthy = new RecordingConsumer("healthy-1");

        broker.subscribe("metrics", "faulty-group", faulty);
        broker.subscribe("metrics", "healthy-group", healthy);

        producer.publish("metrics", "cpu=90", "node-1");
        assertEquals(List.of("cpu=90"), payloads(healthy.getReceived()));
    }

    @Test
    void testInjectableClockProducesDeterministicTimestamps() {
        broker.createTopic("audit", 1);

        Message first = producer.publish("audit", "login", "u1");
        clock.advanceMillis(5000L);
        Message second = producer.publish("audit", "logout", "u1");

        assertEquals(BASE_EPOCH_MILLIS, first.getTimestampMillis());
        assertEquals(BASE_EPOCH_MILLIS + 5000L, second.getTimestampMillis());
    }

    @Test
    void testSingletonGetInstanceAndResetInstance() {
        Broker first = Broker.getInstance();
        Broker second = Broker.getInstance();
        assertSame(first, second);

        first.createTopic("singleton-topic", 1);
        assertEquals(List.of("singleton-topic"), second.listTopics());

        Broker.resetInstance();
        Broker fresh = Broker.getInstance();
        assertNotSame(first, fresh);
        assertTrue(fresh.listTopics().isEmpty());
    }

    private static List<String> payloads(List<Message> messages) {
        List<String> result = new ArrayList<>(messages.size());
        for (Message message : messages) {
            result.add(message.getPayload());
        }
        return result;
    }
}
