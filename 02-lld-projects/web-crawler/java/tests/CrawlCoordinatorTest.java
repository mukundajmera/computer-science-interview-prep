package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class CrawlCoordinatorTest {

    @Test
    public void testRunConcurrentlyProcessesRequestsSuccessfully() {
        ShardQueue queue = new ShardQueue();
        BackpressureController backpressure = new BackpressureController(10);
        CrawlCoordinator coordinator = new CrawlCoordinator(queue, backpressure);
        
        String host = "example.com";
        queue.enqueue(new CrawlRequest("http://example.com/1", 0));
        queue.enqueue(new CrawlRequest("http://example.com/2", 0));
        
        coordinator.runConcurrently(host, 2, 1);
        
        List<String> completed = coordinator.getCompleted();
        Assertions.assertEquals(2, completed.size());
        Assertions.assertTrue(completed.contains("http://example.com/1"));
        Assertions.assertTrue(completed.contains("http://example.com/2"));
    }

    @Test
    public void testRunConcurrentlyWithZeroTasksDoesNothing() {
        ShardQueue queue = new ShardQueue();
        BackpressureController backpressure = new BackpressureController(10);
        CrawlCoordinator coordinator = new CrawlCoordinator(queue, backpressure);
        
        queue.enqueue(new CrawlRequest("http://example.com/1", 0));
        
        coordinator.runConcurrently("example.com", 0, 1);
        
        Assertions.assertEquals(0, coordinator.getCompleted().size());
    }

    @Test
    public void testCancelStopsExecution() {
        ShardQueue queue = new ShardQueue();
        BackpressureController backpressure = new BackpressureController(10);
        CrawlCoordinator coordinator = new CrawlCoordinator(queue, backpressure);
        
        // Cancel before running
        coordinator.cancel();
        queue.enqueue(new CrawlRequest("http://example.com/1", 0));
        
        coordinator.runConcurrently("example.com", 1, 1);
        
        Assertions.assertEquals(0, coordinator.getCompleted().size());
    }
}
