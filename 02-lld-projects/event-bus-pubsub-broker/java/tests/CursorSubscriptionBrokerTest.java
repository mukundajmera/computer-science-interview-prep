import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class CursorSubscriptionBrokerTest {

    @Test
    void testPublishAndPoll() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("test-topic", 2, 10);
        broker.subscribe("sub1", true);
        
        // Publish a message
        Message msg = broker.publish("payload1", "key1");
        Assertions.assertNotNull(msg);
        Assertions.assertEquals("payload1", msg.getPayload());
        
        // Poll the message
        List<Message> messages = broker.poll("sub1", 10);
        Assertions.assertEquals(1, messages.size());
        Assertions.assertEquals("payload1", messages.get(0).getPayload());
        
        // Verify lag is 0 after polling
        Assertions.assertEquals(0, broker.lag("sub1", messages.get(0).getPartitionId()));
    }

    @Test
    void testBackpressureRejection() {
        // Create broker with partition size 1
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("test-topic", 1, 1);
        broker.subscribe("sub1", true);
        
        // Publish 1st message (should succeed)
        broker.publish("p1", "k1");
        
        // Publish 2nd message (should be rejected because sub1 hasn't polled yet)
        Message rejected = broker.publish("p2", "k1");
        Assertions.assertNull(rejected);
        
        // Verify rejection count
        Assertions.assertEquals(1, broker.rejectedCount(0));
    }

    @Test
    void testUnknownSubscriberThrowsException() {
        CursorSubscriptionBroker broker = new CursorSubscriptionBroker("test-topic", 1, 10);
        
        // Attempt to poll with an unknown subscriber
        Assertions.assertThrows(IllegalStateException.class, () -> {
            broker.poll("unknown-sub", 10);
        });
    }
}
