import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.atomic.AtomicInteger;

public class OutboxPublisherTest {

    @Test
    public void testEnqueueAndPublishSuccess() {
        OutboxPublisher publisher = new OutboxPublisher();
        boolean enqueued = publisher.enqueue("evt1", "topic1", "payload1");
        
        Assertions.assertTrue(enqueued);
        Assertions.assertEquals(1, publisher.pendingCount());
        
        AtomicInteger publishedCount = new AtomicInteger(0);
        int count = publisher.publishPending(evt -> {
            publishedCount.incrementAndGet();
        });
        
        Assertions.assertEquals(1, count);
        Assertions.assertEquals(1, publishedCount.get());
        Assertions.assertEquals(0, publisher.pendingCount());
        Assertions.assertEquals(1, publisher.publishedCount());
    }

    @Test
    public void testEnqueueDuplicateEventIdReturnsFalse() {
        OutboxPublisher publisher = new OutboxPublisher();
        publisher.enqueue("evt1", "topic1", "data");
        
        boolean secondEnqueue = publisher.enqueue("evt1", "topic2", "data2");
        
        Assertions.assertFalse(secondEnqueue);
        Assertions.assertEquals(1, publisher.pendingCount());
    }

    @Test
    public void testPublishPendingWithNoEvents() {
        OutboxPublisher publisher = new OutboxPublisher();
        
        int count = publisher.publishPending(evt -> {
            // Should not be called
        });
        
        Assertions.assertEquals(0, count);
        Assertions.assertEquals(0, publisher.pendingCount());
        Assertions.assertEquals(0, publisher.publishedCount());
    }
}
