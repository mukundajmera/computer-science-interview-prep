package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RecrawlSchedulerTest {

    @Test
    public void testIsReadyReturnsFalseForUnscheduledUrl() {
        RecrawlScheduler scheduler = new RecrawlScheduler();
        Assertions.assertFalse(scheduler.isReady("http://example.com"), 
            "Scheduler should return false for URLs that have not been scheduled.");
    }

    @Test
    public void testIsReadyReturnsFalseImmediatelyAfterScheduling() {
        RecrawlScheduler scheduler = new RecrawlScheduler();
        String url = "http://example.com";
        // Schedule with a long interval so it is definitely not ready yet
        scheduler.scheduleRecrawl(url, 1000000L);
        
        Assertions.assertFalse(scheduler.isReady(url), 
            "Scheduler should not be ready immediately after scheduling with a future interval.");
    }

    @Test
    public void testIsReadyHandlesEmptyUrlInput() {
        RecrawlScheduler scheduler = new RecrawlScheduler();
        // The class uses a Map, so empty string is a valid key
        Assertions.assertFalse(scheduler.isReady(""), 
            "Scheduler should handle empty string input gracefully.");
    }
}
