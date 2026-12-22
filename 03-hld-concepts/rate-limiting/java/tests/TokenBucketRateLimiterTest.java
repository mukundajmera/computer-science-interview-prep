import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TokenBucketRateLimiterTest {

    @Test
    public void testInitialCapacityIsFull() {
        long capacity = 10;
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(capacity, 1.0);
        
        // The constructor initializes tokens to capacity
        Assertions.assertEquals((double) capacity, limiter.getAvailableTokens(), 0.001);
    }

    @Test
    public void testAcquireMoreThanCapacityIsRejected() {
        long capacity = 5;
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(capacity, 1.0);
        
        // Attempting to acquire more than the total capacity should return false
        boolean allowed = limiter.tryAcquire(10);
        
        Assertions.assertFalse(allowed, "Should reject request exceeding total capacity");
        Assertions.assertEquals((double) capacity, limiter.getAvailableTokens(), 0.001);
    }

    @Test
    public void testBasicAcquisitionReducesTokens() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(10, 1.0);
        
        boolean allowed = limiter.tryAcquire(3);
        
        Assertions.assertTrue(allowed, "Request for 3 tokens should be allowed");
        Assertions.assertEquals(7.0, limiter.getAvailableTokens(), 0.001);
    }
}
