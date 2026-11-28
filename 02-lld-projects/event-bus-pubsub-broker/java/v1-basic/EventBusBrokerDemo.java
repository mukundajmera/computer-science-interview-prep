import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Runnable demonstration of the v1-basic Event Bus / Pub-Sub Broker.
 *
 * <p>Exercises topic management, CRC-32 key partitioning, null-key round-robin partitioning,
 * competing consumers within a group, broadcast across groups, and retained backlog replay.
 */
public class EventBusBrokerDemo {

    private static final class PrintingConsumer implements Consumer {
        private final String id;
        private final List<Message> received = new ArrayList<>();

        PrintingConsumer(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public void consume(Message message) {
            received.add(message);
            System.out.printf(
                    "  [%s] partition=%d offset=%d key=%s payload=%s%n",
                    id,
                    message.getPartitionId(),
                    message.getOffset(),
                    message.getKey(),
                    message.getPayload());
        }

        int count() {
            return received.size();
        }
    }

    public static void main(String[] args) {
        Clock fixedClock = Clock.fixed(Instant.ofEpochMilli(1700000000000L), ZoneOffset.UTC);
        Broker broker = new Broker(fixedClock);

        broker.createTopic("orders", 4);
        broker.createTopic("audit", 2);
        System.out.println("Topics created: " + broker.listTopics());

        Producer producer = new Producer("order-service", broker);

        // Publish retained backlog before any consumer subscribes
        producer.publish("orders", "order-created:1001", "order-1001");
        producer.publish("orders", "order-paid:1001", "order-1001");

        PrintingConsumer billingWorkerA = new PrintingConsumer("billing-a");
        PrintingConsumer billingWorkerB = new PrintingConsumer("billing-b");
        PrintingConsumer analyticsWorker = new PrintingConsumer("analytics-1");

        System.out.println("Subscribing billing group (receives retained backlog):");
        broker.subscribe("orders", "billing-group", billingWorkerA);
        broker.subscribe("orders", "billing-group", billingWorkerB);

        System.out.println("Subscribing analytics group (broadcasts retained backlog):");
        broker.subscribe("orders", "analytics-group", analyticsWorker);

        System.out.println("Publishing live events:");
        producer.publish("orders", "order-shipped:1001", "order-1001");
        producer.publish("orders", "unkeyed-heartbeat-1", null);
        producer.publish("orders", "unkeyed-heartbeat-2", null);

        System.out.printf(
                "Summary -> billing-a=%d, billing-b=%d, analytics-1=%d%n",
                billingWorkerA.count(), billingWorkerB.count(), analyticsWorker.count());

        broker.deleteTopic("audit");
        System.out.println("Remaining topics after delete: " + broker.listTopics());
    }
}
