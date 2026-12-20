import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RateLimitConfigTest {

    @Test
    public void testPerSecondConfigurationValues() {
        int requestsPerSecond = 100;
        RateLimitConfig config = RateLimitConfig.perSecond(requestsPerSecond);
        
        Assertions.assertEquals(100, config.getBucketCapacity());
        Assertions.assertEquals(0.1, config.getRefillRatePerMs(), 0.0001);
        Assertions.assertEquals(1000L, config.getWindowSizeMs());
    }

    @Test
    public void testZeroRequestsPerSecondEdgeCase() {
        // Testing the constructor logic for zero refill rate
        RateLimitConfig config = new RateLimitConfig(50, 0);
        
        Assertions.assertEquals(50, config.getBucketCapacity());
        Assertions.assertEquals(0.0, config.getRefillRatePerMs());
        // Based on implementation: refillPerSecond > 0 ? ... : 1000L
        Assertions.assertEquals(1000L, config.getWindowSizeMs());
    }

    @Test
    public void testMaxRequestsAliasMatchesBucketCapacity() {
        RateLimitConfig config = RateLimitConfig.perMinute(600);
        
        // Verify that getMaxRequests() returns the same value as getBucketCapacity()
        int capacity = config.getBucketCapacity();
        int maxRequests = config.getMaxRequests();
        
        Assertions.assertEquals(capacity, maxRequests);
        Assertions.assertEquals(600, maxRequests);
    }
}
