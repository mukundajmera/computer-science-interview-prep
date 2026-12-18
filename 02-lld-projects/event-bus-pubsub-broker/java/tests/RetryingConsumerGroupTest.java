import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class RetryingConsumerGroupTest {

    @Test
    public void testSuccessfulConsumption() {
        RetryingConsumerGroup rcg = new RetryingConsumerGroup("test-group", 3);
        rcg.addConsumer(new Consumer() {
            public String getId() { return "c1"; }
            public void consume(Message m) {}
        });

        Partition p = new Partition(0);
        p.append("m1", "topic", "payload", null, 100L);
        
        int delivered = rcg.poll(p, new Partition(1), 1);
        Assertions.assertEquals(1, delivered);
        Assertions.assertEquals(1L, rcg.committedOffset(0));
    }

    @Test
    public void testEmptyConsumerGroupReturnsZero() {
        RetryingConsumerGroup rcg = new RetryingConsumerGroup("test-group", 3);
        Partition p = new Partition(0);
        p.append("m1", "topic", "payload", null, 100L);
        
        int delivered = rcg.poll(p, new Partition(1), 1);
        Assertions.assertEquals(0, delivered);
        Assertions.assertEquals(0L, rcg.committedOffset(0));
    }

    @Test
    public void testDeadLetterAfterMaxAttempts() {
        RetryingConsumerGroup rcg = new RetryingConsumerGroup("test-group", 1);
        rcg.addConsumer(new Consumer() {
            public String getId() { return "c1"; }
            public void consume(Message m) { throw new RuntimeException("fail"); }
        });

        Partition p = new Partition(0);
        Partition dlq = new Partition(1);
        p.append("m1", "topic", "payload", null, 100L);

        // First poll fails, but since maxAttempts=1, it should immediately DLQ and ack
        int delivered = rcg.poll(p, dlq, 1);
        
        Assertions.assertEquals(0, delivered);
        Assertions.assertEquals(1L, rcg.committedOffset(0));
        List<RetryingConsumerGroup.DeadLetter> dls = rcg.getDeadLetters();
        Assertions.assertEquals(1, dls.size());
        Assertions.assertEquals("m1", dls.get(0).getMessageId());
    }
}
