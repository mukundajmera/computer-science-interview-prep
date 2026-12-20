import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RateLimiterFactoryTest {

    @Test
    public void testCreateSlidingWindowCounterLimiterNormalCase() {
        RateLimitConfig config = RateLimitConfig.perSecond(10);
        RateLimiter limiter = RateLimiterFactory.createSlidingWindowCounterLimiter(config);
        
        Assertions.assertNotNull(limiter);
        Assertions.assertEquals(0, limiter.getClientCount());
        
        RateLimitResult result = limiter.allowRequest("client1");
        Assertions.assertTrue(result.isAllowed());
        Assertions.assertEquals("SlidingWindowCounter", result.getAlgorithmUsed());
    }

    @Test
    public void testPerSecondFactoryMethodBoundaryInput() {
        // Testing with 1 request per second
        RateLimiter limiter = RateLimiterFactory.perSecond(1);
        
        Assertions.assertNotNull(limiter);
        RateLimitResult result = limiter.allowRequest("client1");
        Assertions.assertTrue(result.isAllowed());
        
        // Second request should be rejected immediately as capacity is 1
        RateLimitResult result2 = limiter.allowRequest("client1");
        Assertions.assertFalse(result2.isAllowed());
        Assertions.assertEquals(0, result2.getRemainingRequests());
    }

    @Test
    public void testInvalidClientKeyThrowsException() {
        RateLimiter limiter = RateLimiterFactory.perMinute(60);
        
        // Testing that the underlying RateLimiter enforces validation
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            limiter.allowRequest(null);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            limiter.allowRequest("");
        });
    }
}
