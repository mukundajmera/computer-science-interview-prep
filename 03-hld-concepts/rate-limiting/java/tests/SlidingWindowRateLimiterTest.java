import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SlidingWindowRateLimiterTest {

    @Test
    public void testNormalRequestAllowed() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(5, 10);
        SlidingWindowRateLimiter.RateLimitResult result = limiter.tryAcquire("user1");
        
        Assertions.assertTrue(result.isAllowed());
        Assertions.assertEquals(4, result.getRemaining());
        Assertions.assertEquals(5, result.getLimit());
    }

    @Test
    public void testZeroMaxRequestsRejectsImmediately() {
        // Edge case: 0 max requests should reject immediately
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(0, 10);
        SlidingWindowRateLimiter.RateLimitResult result = limiter.tryAcquire("user1");
        
        Assertions.assertFalse(result.isAllowed());
        Assertions.assertEquals(0, result.getRemaining());
    }

    @Test
    public void testStatsTracking() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 10);
        
        limiter.tryAcquire("user1"); // Allowed
        limiter.tryAcquire("user1"); // Rejected
        
        SlidingWindowRateLimiter.Stats stats = limiter.getStats();
        Assertions.assertEquals(1, stats.getAllowed());
        Assertions.assertEquals(1, stats.getRejected());
        Assertions.assertEquals(50.0, stats.getAcceptanceRate(), 0.01);
    }
}
