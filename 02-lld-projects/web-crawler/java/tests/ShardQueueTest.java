package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ShardQueueTest {

    @Test
    public void testEnqueueAndDequeueNormalCase() {
        ShardQueue queue = new ShardQueue();
        String host = "example.com";
        CrawlRequest request = new CrawlRequest("http://example.com/page1", 0);
        
        queue.enqueue(request);
        CrawlRequest result = queue.dequeue(host);
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals("http://example.com/page1", result.getUrl());
        Assertions.assertEquals(0, result.getDepth());
    }

    @Test
    public void testDequeueFromEmptyQueueReturnsNull() {
        ShardQueue queue = new ShardQueue();
        
        CrawlRequest result = queue.dequeue("nonexistent.com");
        
        Assertions.assertNull(result);
    }

    @Test
    public void testEnqueueWithInvalidUrlDoesNotThrowException() {
        ShardQueue queue = new ShardQueue();
        // Malformed URL that might cause URISyntaxException
        CrawlRequest invalidRequest = new CrawlRequest("http://invalid url with spaces", 0);
        
        // The implementation catches URISyntaxException and ignores it
        Assertions.assertDoesNotThrow(() -> {
            queue.enqueue(invalidRequest);
        });
        
        // Verify it didn't get added to any valid host shard
        Assertions.assertNull(queue.dequeue("invalid url with spaces"));
    }
}
