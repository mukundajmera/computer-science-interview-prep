import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class AcknowledgingConsumerGroupTest {

    @Test
    public void testPollAndAckFlow() {
        AcknowledgingConsumerGroup group = new AcknowledgingConsumerGroup("test-group");
        Partition partition = new Partition(0);
        partition.append("m1", "topic", "payload", "key", 100L);
        
        group.addConsumer(new Consumer() {
            public String getId() { return "c1"; }
            public void consume(Message m) {}
        });

        int polled = group.poll(partition, 1);
        Assertions.assertEquals(1, polled);
        Assertions.assertEquals(0L, group.deliveredHighWater(0));
        
        group.ack(0, 0L);
        Assertions.assertEquals(1L, group.committedOffset(0));
    }

    @Test
    public void testPollWithEmptyConsumersReturnsZero() {
        AcknowledgingConsumerGroup group = new AcknowledgingConsumerGroup("test-group");
        Partition partition = new Partition(0);
        partition.append("m1", "topic", "payload", "key", 100L);

        int polled = group.poll(partition, 1);
        Assertions.assertEquals(0, polled);
        Assertions.assertEquals(-1L, group.deliveredHighWater(0));
    }

    @Test
    public void testAckThrowsExceptionForUndeliveredOffset() {
        AcknowledgingConsumerGroup group = new AcknowledgingConsumerGroup("test-group");
        
        // Attempting to ack an offset that was never delivered
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            group.ack(0, 99L);
        });
    }
}
