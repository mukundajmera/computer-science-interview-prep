
/**
 * Tests for the v2-realistic PubSubQueue: fan-out per consumer group,
 * visibility-timeout redelivery, ack semantics, and DLQ delivery limits.
 * Plain main() style with explicit AssertionError checks, matching this
 * unit's MainTest.
 */
public final class PubSubQueueV2Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) throws Exception {
        publishFansOutDistinctMessagesPerGroup();
        visibilityTimeoutRedeliversUnackedMessage();
        maxDeliveriesSendsToDlqWithoutFinalDelivery();
        System.out.println("PubSubQueueV2Test passed");
    }

    private static void publishFansOutDistinctMessagesPerGroup() {
        PubSubQueue<String> q = new PubSubQueue<>();
        q.createTopic("t");
        q.subscribe("t", "g1", 60000, 3);
        q.subscribe("t", "g2", 60000, 3);
        check(q.publish("t", "hello") == 2, "publish should fan out to 2 groups");
        PubSubQueue.Message<String> m1 = q.pull("t", "g1");
        PubSubQueue.Message<String> m2 = q.pull("t", "g2");
        check("hello".equals(m1.payload) && "hello".equals(m2.payload),
                "both groups should get the payload");
        check(!m1.id.equals(m2.id), "each group should get its own Message copy");
        check(q.publish("nope", "x") == 0, "unknown topic should publish to 0 groups");
        check(q.pull("t", "no-group") == null, "unknown group should pull null");
        check(!q.ack("t", "no-group", "any"), "unknown group ack should be false");
    }

    private static void visibilityTimeoutRedeliversUnackedMessage() throws Exception {
        PubSubQueue<String> q = new PubSubQueue<>();
        q.subscribe("t", "g", 50, 5);
        q.publish("t", "m");
        PubSubQueue.Message<String> first = q.pull("t", "g");
        check(first.deliveryCount == 1, "first delivery should count 1");
        check(q.pull("t", "g") == null, "still invisible: no immediate redelivery");
        Thread.sleep(100);
        PubSubQueue.Message<String> again = q.pull("t", "g");
        check(again != null && again.id.equals(first.id), "unacked message should redeliver");
        check(again.deliveryCount == 2, "redelivery should count 2");
        check(q.ack("t", "g", again.id), "ack should succeed");
        check(!q.ack("t", "g", again.id), "second ack should fail");
        Thread.sleep(100);
        check(q.pull("t", "g") == null, "acked message should not redeliver");
    }

    private static void maxDeliveriesSendsToDlqWithoutFinalDelivery() throws Exception {
        // Pinned as current behavior: deliveryCount is incremented AT pull,
        // and on reaching maxDeliveries the message is DLQ'd and pull returns
        // null - so with maxDeliveries 3 a message is handed out only twice.
        PubSubQueue<String> q = new PubSubQueue<>();
        q.subscribe("t", "g", 20, 3);
        q.publish("t", "poison");
        PubSubQueue.Message<String> first = q.pull("t", "g");
        check(first != null, "first pull should deliver");
        Thread.sleep(50);
        PubSubQueue.Message<String> second = q.pull("t", "g");
        check(second != null && second.deliveryCount == 2, "second pull should deliver");
        Thread.sleep(50);
        check(q.pull("t", "g") == null, "third pull should DLQ sight-unseen");
        check(q.getDlq("t", "g").size() == 1, "DLQ should hold the message");
        check(q.getDlq("t", "g").get(0).deliveryCount == 3, "DLQ message should count 3");
    }
}
