package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class HostRateLimiterTest {

    @Test
    public void testTryAcquireAllowsUpToLimit() {
        int limit = 2;
        HostRateLimiter limiter = new HostRateLimiter(limit);
        String host = "example.com";

        Assertions.assertTrue(limiter.tryAcquire(host), "First acquisition should succeed");
        Assertions.assertTrue(limiter.tryAcquire(host), "Second acquisition should succeed");
        Assertions.assertFalse(limiter.tryAcquire(host), "Third acquisition should fail");
    }

    @Test
    public void testReleaseAllowsSubsequentAcquisition() {
        int limit = 1;
        HostRateLimiter limiter = new HostRateLimiter(limit);
        String host = "test.com";

        Assertions.assertTrue(limiter.tryAcquire(host));
        Assertions.assertFalse(limiter.tryAcquire(host));
        
        limiter.release(host);
        
        Assertions.assertTrue(limiter.tryAcquire(host), "Acquisition should succeed after release");
    }

    @Test
    public void testZeroLimitRejectsImmediately() {
        HostRateLimiter limiter = new HostRateLimiter(0);
        String host = "blocked.com";

        Assertions.assertFalse(limiter.tryAcquire(host), "Acquisition should fail when limit is zero");
    }
}
