import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Optional;

public class BoundedTaskQueueTest {

    @Test
    public void testOfferAndPollNormalCase() throws InterruptedException {
        BoundedTaskQueue<String> queue = new BoundedTaskQueue<>(2);
        
        boolean offered = queue.offer("task1", 100);
        Assertions.assertEquals(true, offered);
        Assertions.assertEquals(1, queue.size());
        
        Optional<String> result = queue.poll(100);
        Assertions.assertEquals(true, result.isPresent());
        Assertions.assertEquals("task1", result.get());
        Assertions.assertEquals(0, queue.size());
    }

    @Test
    public void testConstructorThrowsExceptionForInvalidCapacity() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BoundedTaskQueue<>(0);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BoundedTaskQueue<>(-5);
        });
    }

    @Test
    public void testOfferRejectsWhenFull() throws InterruptedException {
        BoundedTaskQueue<Integer> queue = new BoundedTaskQueue<>(1);
        queue.offer(100, 100);
        
        // Queue is full, should return false immediately on timeout 0
        boolean offered = queue.offer(200, 0);
        
        Assertions.assertEquals(false, offered);
        Assertions.assertEquals(1, queue.size());
        
        Optional<Integer> result = queue.poll(0);
        Assertions.assertEquals(100, result.orElse(-1));
    }
}
