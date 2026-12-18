import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class ConsumerGroupTest {

    private static class MockConsumer implements Consumer {
        private final String id;
        public MockConsumer(String id) { this.id = id; }
        @Override public String getId() { return id; }
        @Override public void consume(Message message) {}
    }

    @Test
    public void testAddAndRemoveConsumers() {
        ConsumerGroup group = new ConsumerGroup("test-group");
        Consumer c1 = new MockConsumer("c1");
        Consumer c2 = new MockConsumer("c2");

        group.addConsumer(c1);
        group.addConsumer(c2);
        
        List<Consumer> consumers = group.getConsumers();
        Assertions.assertEquals(2, consumers.size());
        Assertions.assertEquals("c1", consumers.get(0).getId());

        group.removeConsumer("c1");
        Assertions.assertEquals(1, group.getConsumers().size());
        Assertions.assertFalse(group.isEmpty());
    }

    @Test
    public void testEmptyGroupReturnsZeroDelivered() {
        ConsumerGroup group = new ConsumerGroup("empty-group");
        Partition partition = new Partition(0);
        
        int delivered = group.deliverPending(partition);
        
        Assertions.assertEquals(0, delivered);
        Assertions.assertTrue(group.isEmpty());
    }

    @Test
    public void testInvalidConstructorInputThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ConsumerGroup("");
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ConsumerGroup(null);
        });
    }
}
