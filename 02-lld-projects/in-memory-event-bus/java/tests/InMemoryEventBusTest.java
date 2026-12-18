package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import java.util.Map;
import java.util.List;
import java.util.function.Consumer;

public class InMemoryEventBusTest {
    private final InMemoryEventBus bus = new InMemoryEventBus();

    @AfterEach
    void tearDown() {
        bus.unsubscribeAll();
    }

    @Test
    void testPublishAndRetrieveEvent() {
        bus.createTopic("testTopic", 2);
        bus.publish("testTopic", "event1", 0);
        
        Map<String, InMemoryEventBus.Topic> topics = bus.getTopics();
        InMemoryEventBus.Topic topic = topics.get("testTopic");
        
        Assertions.assertNotNull(topic, "Topic should exist");
        Assertions.assertEquals(1, topic.getPartitions().get(0).size(), "Partition 0 should have 1 event");
        Assertions.assertEquals("event1", topic.getPartitions().get(0).read(0), "Event should match");
    }

    @Test
    void testPollNonExistentGroupReturnsNull() {
        Object result = bus.poll("nonExistentGroup", "nonExistentTopic", 0);
        Assertions.assertNull(result, "Polling non-existent group should return null");
    }

    @Test
    void testPollInvalidPartitionThrowsException() {
        bus.createTopic("t1", 1);
        bus.subscribe("g1", "t1");
        
        Assertions.assertThrows(IndexOutOfBoundsException.class, () -> {
            bus.poll("g1", "t1", 99);
        }, "Polling invalid partition should throw IndexOutOfBoundsException");
    }
}
