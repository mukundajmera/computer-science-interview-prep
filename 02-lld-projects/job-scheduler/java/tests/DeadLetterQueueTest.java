import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class DeadLetterQueueTest {

    @Test
    public void testEnqueueAndGetEntry() {
        DeadLetterQueue dlq = new DeadLetterQueue(5);
        String jobId = "job-1";
        String reason = "timeout";
        long now = 1000L;
        int attempts = 3;
        Object payload = "data";

        boolean success = dlq.enqueue(jobId, reason, now, attempts, payload);
        
        Assertions.assertTrue(success);
        Assertions.assertEquals(1, dlq.size());
        
        DeadLetterQueue.DeadLetterEntry entry = dlq.get(jobId);
        Assertions.assertNotNull(entry);
        Assertions.assertEquals(jobId, entry.jobId);
        Assertions.assertEquals(reason, entry.reason);
        Assertions.assertEquals(attempts, entry.attempts);
    }

    @Test
    public void testCapacityLimitRejection() {
        DeadLetterQueue dlq = new DeadLetterQueue(1);
        
        boolean first = dlq.enqueue("job-1", "fail", 100L, 1, null);
        boolean second = dlq.enqueue("job-2", "fail", 100L, 1, null);
        
        Assertions.assertTrue(first);
        Assertions.assertFalse(second);
        Assertions.assertEquals(1, dlq.size());
    }

    @Test
    public void testInvalidConstructorInput() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new DeadLetterQueue(0);
        });
    }

    @Test
    public void testDrainClearsQueue() {
        DeadLetterQueue dlq = new DeadLetterQueue(10);
        dlq.enqueue("job-1", "err", 100L, 1, null);
        dlq.enqueue("job-2", "err", 100L, 1, null);
        
        List<DeadLetterQueue.DeadLetterEntry> drained = dlq.drain();
        
        Assertions.assertEquals(2, drained.size());
        Assertions.assertEquals(0, dlq.size());
    }
}
