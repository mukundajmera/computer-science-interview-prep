package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class UrlFrontierTest {

    @Test
    public void testEnqueueAndDequeueNormalCase() {
        UrlFrontier frontier = new UrlFrontier();
        CrawlRequest request = new CrawlRequest("http://example.com", 1);
        
        frontier.enqueue(request);
        
        Assertions.assertTrue(frontier.hasNext());
        Assertions.assertEquals(1, frontier.size());
        
        CrawlRequest dequeued = frontier.dequeue();
        Assertions.assertEquals("http://example.com", dequeued.getUrl());
        Assertions.assertEquals(1, dequeued.getDepth());
        Assertions.assertFalse(frontier.hasNext());
    }

    @Test
    public void testEnqueueInvalidUrlEdgeCase() {
        UrlFrontier frontier = new UrlFrontier();
        // Urls not starting with http are ignored by the implementation
        CrawlRequest invalidRequest = new CrawlRequest("ftp://example.com", 0);
        
        frontier.enqueue(invalidRequest);
        
        Assertions.assertFalse(frontier.hasNext());
        Assertions.assertEquals(0, frontier.size());
    }

    @Test
    public void testEnqueueDuplicateUrlRejection() {
        UrlFrontier frontier = new UrlFrontier();
        CrawlRequest req1 = new CrawlRequest("http://example.com/", 0);
        CrawlRequest req2 = new CrawlRequest("http://example.com", 0);
        
        frontier.enqueue(req1);
        frontier.enqueue(req2);
        
        // Should only contain one because of normalization and visited set
        Assertions.assertEquals(1, frontier.size());
        
        CrawlRequest first = frontier.dequeue();
        Assertions.assertEquals("http://example.com", first.getUrl());
        Assertions.assertFalse(frontier.hasNext());
    }
}
