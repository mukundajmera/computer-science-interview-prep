import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ProducerTest {

    private Broker broker;
    private Producer producer;

    @BeforeEach
    void setUp() {
        Broker.resetInstance();
        broker = new Broker();
        producer = new Producer("test-producer", broker);
    }

    @Test
    void testPublishNormalCase() {
        broker.createTopic("test-topic", 1);
        Message msg = producer.publish("test-topic", "hello-world", "key-1");
        
        Assertions.assertEquals("test-topic", msg.getTopicName());
        Assertions.assertEquals("hello-world", msg.getPayload());
        Assertions.assertEquals("key-1", msg.getKey());
    }

    @Test
    void testPublishEmptyPayloadRejection() {
        broker.createTopic("test-topic", 1);
        // The Broker.publish method throws IllegalArgumentException if payload is null
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            producer.publish("test-topic", null, "key-1");
        });
    }

    @Test
    void testPublishToNonExistentTopicThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            producer.publish("non-existent", "data");
        });
    }
}
