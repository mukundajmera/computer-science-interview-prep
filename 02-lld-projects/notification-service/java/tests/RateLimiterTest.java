import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RateLimiterTest {

    @Test
    public void testAcquireWithinLimit() {
        RateLimiter limiter = new RateLimiter(2);
        Assertions.assertTrue(limiter.acquire("EMAIL"));
        Assertions.assertTrue(limiter.acquire("EMAIL"));
        Assertions.assertFalse(limiter.acquire("EMAIL"));
    }

    @Test
    public void testAcquireWithZeroLimit() {
        RateLimiter limiter = new RateLimiter(0);
        Assertions.assertFalse(limiter.acquire("SMS"));
    }

    @Test
    public void testAcquireDifferentChannelsIndependent() {
        RateLimiter limiter = new RateLimiter(1);
        Assertions.assertTrue(limiter.acquire("EMAIL"));
        Assertions.assertTrue(limiter.acquire("SMS"));
        Assertions.assertFalse(limiter.acquire("EMAIL"));
        Assertions.assertFalse(limiter.acquire("SMS"));
    }
}
