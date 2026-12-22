import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class PubSubQueueTest {

    @Test
    public void testPublishAndPullMessageSuccessfully() {
        PubSubQueue<String> queue = new PubSubQueue<>();
        String topic = "orders";
        String group = "processor";
        
        queue.createTopic(topic);
        queue.subscribe(topic, group, 1000, 3);
        queue.publish(topic, "hello");
        
        PubSubQueue.Message<String> msg = queue.pull(topic, group);
        
        Assertions.assertNotNull(msg);
        Assertions.assertEquals("hello", msg.payload);
        Assertions.assertEquals(1, msg.deliveryCount);
        
        boolean acked = queue.ack(topic, group, msg.id);
        Assertions.assertTrue(acked);
    }

    @Test
    public void testPullFromEmptyQueueReturnsNull() {
        PubSubQueue<String> queue = new PubSubQueue<>();
        String topic = "empty-topic";
        String group = "empty-group";
        
        queue.createTopic(topic);
        queue.subscribe(topic, group, 1000, 3);
        
        PubSubQueue.Message<String> msg = queue.pull(topic, group);
        
        Assertions.assertNull(msg);
    }

    @Test
    public void testMessageSentToDeadLetterQueueAfterMaxDeliveries() {
        PubSubQueue<String> queue = new PubSubQueue<>();
        String topic = "retry-topic";
        String group = "retry-group";
        
        // Max deliveries set to 1, so first pull will trigger DLQ logic
        queue.createTopic(topic);
        queue.subscribe(topic, group, 0, 1);
        queue.publish(topic, "poison-pill");
        
        // First pull: deliveryCount becomes 1, which is >= maxDeliveries (1)
        // The pull method returns null and adds to DLQ
        PubSubQueue.Message<String> msg = queue.pull(topic, group);
        
        Assertions.assertNull(msg);
        
        List<PubSubQueue.Message<String>> dlq = queue.getDlq(topic, group);
        Assertions.assertEquals(1, dlq.size());
        Assertions.assertEquals("poison-pill", dlq.get(0).payload);
    }
}
