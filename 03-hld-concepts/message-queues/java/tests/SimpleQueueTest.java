import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SimpleQueueTest {

    @Test
    public void testEnqueueAndDequeueNormalCase() throws InterruptedException {
        SimpleQueue<String> queue = new SimpleQueue<>(5);
        queue.enqueue("message1");
        
        Assertions.assertEquals(1, queue.size());
        Assertions.assertEquals("message1", queue.dequeue());
        Assertions.assertTrue(queue.isEmpty());
    }

    @Test
    public void testDequeueFromEmptyQueueReturnsNullWithTimeout() throws InterruptedException {
        SimpleQueue<String> queue = new SimpleQueue<>(2);
        
        // Testing the timeout version of dequeue on an empty queue
        String result = queue.dequeue(10);
        
        Assertions.assertNull(result);
        Assertions.assertEquals(0, queue.size());
    }

    @Test
    public void testEnqueueRejectsWhenFullWithTimeout() throws InterruptedException {
        SimpleQueue<Integer> queue = new SimpleQueue<>(1);
        queue.enqueue(100);
        
        // Attempt to enqueue to a full queue with a short timeout
        boolean success = queue.enqueue(200, 10);
        
        Assertions.assertFalse(success);
        Assertions.assertEquals(1, queue.size());
        Assertions.assertEquals(100, queue.dequeue());
    }
}
