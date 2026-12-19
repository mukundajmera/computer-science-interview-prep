import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class MessageQueueBrokerTest {

    @Test
    public void testCreateAndPublishToTopic() {
        MessageQueueBroker broker = new MessageQueueBroker();
        String topicName = "test-topic";
        broker.createTopic(topicName, 1);
        
        Message msg = new Message("m1", "payload1");
        broker.publish(topicName, msg);
        
        Topic topic = broker.getTopic(topicName);
        Assertions.assertNotNull(topic);
        Assertions.assertEquals(topicName, topic.getName());
        Assertions.assertEquals(1, topic.getPartitions().size());
        Assertions.assertEquals(1, topic.getPartitions().get(0).size());
    }

    @Test
    public void testGetTopicsMatchingEmptyResult() {
        MessageQueueBroker broker = new MessageQueueBroker();
        broker.createTopic("orders", 1);
        
        List<Topic> matches = broker.getTopicsMatching("payments.*");
        Assertions.assertEquals(0, matches.size());
    }

    @Test
    public void testPublishToNonExistentTopicThrowsException() {
        MessageQueueBroker broker = new MessageQueueBroker();
        Message msg = new Message("m1", "data");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            broker.publish("non-existent", msg);
        });
    }
}
