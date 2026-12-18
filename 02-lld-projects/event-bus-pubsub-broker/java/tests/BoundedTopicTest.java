import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BoundedTopicTest {

    @Test
    public void testPublishAcceptedMessage() {
        PartitionStrategy strategy = (key, count) -> 0;
        BoundedTopic topic = new BoundedTopic("test-topic", 1, strategy, 10);
        
        BoundedTopic.PublishResult result = topic.publish("msg1", "payload", "key1", 1000L);
        
        Assertions.assertTrue(result.isAccepted());
        Assertions.assertNotNull(result.getMessage());
        Assertions.assertEquals("msg1", result.getMessage().getId());
        Assertions.assertEquals(0, result.getMessage().getPartitionId());
    }

    @Test
    public void testPublishRejectedWhenPartitionFull() {
        PartitionStrategy strategy = (key, count) -> 0;
        // Capacity 1
        BoundedTopic topic = new BoundedTopic("test-topic", 1, strategy, 1);
        
        // Fill the partition
        topic.publish("msg1", "p1", "k1", 1000L);
        
        // Attempt to exceed capacity
        BoundedTopic.PublishResult result = topic.publish("msg2", "p2", "k2", 1001L);
        
        Assertions.assertFalse(result.isAccepted());
        Assertions.assertNull(result.getMessage());
        Assertions.assertNotNull(result.getReason());
        Assertions.assertTrue(result.getReason().contains("full"));
    }

    @Test
    public void testConstructorValidation() {
        PartitionStrategy strategy = (key, count) -> 0;
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BoundedTopic("", 1, strategy, 10);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BoundedTopic("topic", 0, strategy, 10);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BoundedTopic("topic", 1, null, 10);
        });
    }
}
