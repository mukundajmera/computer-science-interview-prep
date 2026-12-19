import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class ConsumerTest {

    @Test
    public void testPollAndAckNormalCase() {
        MessageQueueBroker broker = new MessageQueueBroker();
        broker.createTopic("test-topic", 1);
        Producer producer = new Producer(broker);
        Message msg = new Message("m1", "payload1");
        producer.send("test-topic", msg);

        Consumer consumer = new Consumer(broker, "group1", "test-topic");
        List<Message> polled = consumer.poll();
        
        Assertions.assertEquals(1, polled.size());
        Assertions.assertEquals("m1", polled.get(0).getId());
        
        consumer.ack(polled.get(0));
        // Verify it's removed from inFlight by polling again (should be empty)
        List<Message> polledAgain = consumer.poll();
        Assertions.assertEquals(0, polledAgain.size());
        
        consumer.close();
    }

    @Test
    public void testPollEmptyTopicReturnsEmptyList() {
        MessageQueueBroker broker = new MessageQueueBroker();
        broker.createTopic("empty-topic", 1);
        
        Consumer consumer = new Consumer(broker, "group1", "empty-topic");
        List<Message> polled = consumer.poll();
        
        Assertions.assertEquals(0, polled.size());
        consumer.close();
    }

    @Test
    public void testAckNonExistentMessageDoesNotThrow() {
        MessageQueueBroker broker = new MessageQueueBroker();
        Consumer consumer = new Consumer(broker, "group1", "non-existent");
        Message fakeMsg = new Message("ghost", "data");
        
        // The implementation checks if info != null before calling group.ack
        // This should execute without throwing an exception
        Assertions.assertDoesNotThrow(() -> {
            consumer.ack(fakeMsg);
        });
        
        consumer.close();
    }
}
