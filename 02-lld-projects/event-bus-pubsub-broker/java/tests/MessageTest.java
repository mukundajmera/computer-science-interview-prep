import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class MessageTest {

    @Test
    public void testMessageCreationAndAccessors() {
        Message msg = new Message("id-1", "topic-a", "payload-data", "key-1", 1000L, 0, 5L);
        
        Assertions.assertEquals("id-1", msg.getId());
        Assertions.assertEquals("topic-a", msg.getTopicName());
        Assertions.assertEquals("payload-data", msg.getPayload());
        Assertions.assertEquals("key-1", msg.getKey());
        Assertions.assertEquals(1000L, msg.getTimestampMillis());
        Assertions.assertEquals(0, msg.getPartitionId());
        Assertions.assertEquals(5L, msg.getOffset());
    }

    @Test
    public void testMessageWithEmptyKey() {
        // Key is allowed to be null, but id/topic/payload are validated
        Message msg = new Message("id-1", "topic-a", "payload", null, 1000L, 0, 0L);
        Assertions.assertNull(msg.getKey());
    }

    @Test
    public void testInvalidMessageRejection() {
        // Test blank ID
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Message("", "topic", "payload", "key", 1L, 0, 0L);
        });

        // Test null payload
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Message("id", "topic", null, "key", 1L, 0, 0L);
        });

        // Test negative offset
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Message("id", "topic", "payload", "key", 1L, 0, -1L);
        });
    }
}
