import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PriorityJobQueueTest {

    @Test
    public void testPushAndPopNormalCase() {
        PriorityJobQueue<String> queue = new PriorityJobQueue<>(5);
        queue.push("job1", 100L, 1, "payload1");
        
        PriorityJobQueue.QueuedEntry<String> entry = queue.popDue(150L);
        
        Assertions.assertNotNull(entry);
        Assertions.assertEquals("job1", entry.jobId);
        Assertions.assertEquals("payload1", entry.payload);
        Assertions.assertEquals(0, queue.size());
    }

    @Test
    public void testCapacityBoundaryAndRejection() {
        PriorityJobQueue<String> queue = new PriorityJobQueue<>(1);
        
        boolean pushed1 = queue.push("job1", 100L, 1, "p1");
        boolean pushed2 = queue.push("job2", 100L, 1, "p2");
        
        Assertions.assertTrue(pushed1);
        Assertions.assertFalse(pushed2, "Should reject push when capacity is reached");
        Assertions.assertEquals(1, queue.size());
    }

    @Test
    public void testInvalidConstructorInputThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new PriorityJobQueue<>(0);
        }, "Capacity must be positive");
    }
}
