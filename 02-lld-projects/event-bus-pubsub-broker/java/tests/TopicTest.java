import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class TopicTest {

    @Test
    public void testTopicInitializationAndProperties() {
        String name = "test-topic";
        int partitionCount = 3;
        PartitionStrategy strategy = new RoundRobinPartitionStrategy();
        Topic topic = new Topic(name, partitionCount, strategy);

        Assertions.assertEquals(name, topic.getName());
        Assertions.assertEquals(partitionCount, topic.getPartitionCount());
        Assertions.assertEquals(strategy, topic.getPartitionStrategy());
        
        List<Partition> partitions = topic.getPartitions();
        Assertions.assertEquals(partitionCount, partitions.size());
        Assertions.assertEquals(0, partitions.get(0).getId());
    }

    @Test
    public void testTopicCreationWithInvalidPartitionCountThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Topic("invalid-topic", 0, new RoundRobinPartitionStrategy());
        });
    }

    @Test
    public void testPublishMessageRoutesToCorrectPartition() {
        Topic topic = new Topic("data-topic", 2, new RoundRobinPartitionStrategy());
        
        // First message goes to partition 0
        Message msg1 = topic.publish("m1", "payload1", null, 1000L);
        Assertions.assertEquals(0, msg1.getPartitionId());
        Assertions.assertEquals(0, msg1.getOffset());

        // Second message goes to partition 1
        Message msg2 = topic.publish("m2", "payload2", null, 1001L);
        Assertions.assertEquals(1, msg2.getPartitionId());
        Assertions.assertEquals(0, msg2.getOffset());
    }
}
