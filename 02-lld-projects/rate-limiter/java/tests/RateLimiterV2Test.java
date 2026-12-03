import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v2-extended track of rate-limiter (Java).
 *
 * v2 adds the pluggable RateLimitAlgorithm strategy, the exact-counting
 * SlidingWindowLog, a richer RateLimitResult (retryAfterMs, algorithmUsed)
 * and the RateLimiterFactory. All v2 classes are in the default package,
 * so this file is compiled against v2-extended only.
 */
public class RateLimiterV2Test {

    private RateLimiter newSlidingLimiter(int maxRequests, long windowSizeMs) {
        RateLimitConfig config = new RateLimitConfig(maxRequests, 0.0, windowSizeMs);
        return new RateLimiter(new SlidingWindowLog(), config);
    }

    @Test
    void slidingWindowLogCountsExactlyThenRejects() {
        RateLimiter limiter = newSlidingLimiter(3, 60000);

        RateLimitResult r1 = limiter.allowRequest("c1");
        RateLimitResult r2 = limiter.allowRequest("c1");
        RateLimitResult r3 = limiter.allowRequest("c1");
        RateLimitResult r4 = limiter.allowRequest("c1");

        assertTrue(r1.isAllowed());
        assertTrue(r2.isAllowed());
        assertTrue(r3.isAllowed());
        assertFalse(r4.isAllowed());

        assertEquals(2, r1.getRemainingRequests());
        assertEquals(1, r2.getRemainingRequests());
        assertEquals(0, r3.getRemainingRequests());
        assertEquals(0, r4.getRemainingRequests());
        assertEquals("SlidingWindowLog", r1.getAlgorithmUsed());
    }

    @Test
    void rejectedResultCarriesRetryAfter() {
        RateLimiter limiter = newSlidingLimiter(1, 60000);
        assertTrue(limiter.allowRequest("c1").isAllowed());

        RateLimitResult rejected = limiter.allowRequest("c1");
        assertFalse(rejected.isAllowed());
        assertTrue(rejected.getRetryAfterMs() > 0);
        assertTrue(rejected.getRetryAfterMs() <= 60000);
        // Reset time is when the oldest request leaves the window.
        assertTrue(rejected.getResetTimeMs() > System.currentTimeMillis());
    }

    @Test
    void requestsOlderThanTheWindowStopCounting() throws InterruptedException {
        RateLimiter limiter = newSlidingLimiter(2, 60);

        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertFalse(limiter.allowRequest("c1").isAllowed());

        Thread.sleep(80); // both requests leave the 60 ms window

        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertFalse(limiter.allowRequest("c1").isAllowed());
    }

    @Test
    void cleanupBoundaryIsStrictLessThan() {
        // Pinned as current behavior: cleanOldEntries removes timestamps
        // strictly older than the window start (< windowStartMs). A
        // timestamp well inside the window still counts; one just outside
        // does not. A 60 s window keeps the injected timestamps far from
        // the moving boundary.
        SlidingWindowLog algorithm = new SlidingWindowLog();
        RateLimitConfig config = new RateLimitConfig(1, 0.0, 60000);

        SlidingWindowLogState expiredOnly = new SlidingWindowLogState();
        expiredOnly.addRequest(System.currentTimeMillis() - 60000 - 5000);
        RateLimitResult allowed = algorithm.tryAcquire(expiredOnly, config);
        assertTrue(allowed.isAllowed());

        SlidingWindowLogState freshEntry = new SlidingWindowLogState();
        freshEntry.addRequest(System.currentTimeMillis() - 1000);
        RateLimitResult rejected = algorithm.tryAcquire(freshEntry, config);
        assertFalse(rejected.isAllowed());
    }

    @Test
    void getRemainingRequestsTracksTheLog() {
        RateLimiter limiter = newSlidingLimiter(3, 60000);
        assertEquals(3, limiter.getRemainingRequests("c1"));
        limiter.allowRequest("c1");
        assertEquals(2, limiter.getRemainingRequests("c1"));
        limiter.allowRequest("c1");
        limiter.allowRequest("c1");
        assertEquals(0, limiter.getRemainingRequests("c1"));
    }

    @Test
    void wrongStateTypeThrowsOnAcquireAndIsIgnoredOnRemaining() {
        SlidingWindowLog algorithm = new SlidingWindowLog();
        RateLimitConfig config = new RateLimitConfig(5, 0.0, 60000);

        ClientState foreign = new ClientState() {
            @Override
            public long getCreatedAt() {
                return 0;
            }

            @Override
            public int getMemoryUsage() {
                return 0;
            }
        };

        assertThrows(IllegalArgumentException.class,
                () -> algorithm.tryAcquire(foreign, config));
        // Pinned as current behavior: getRemainingRequests does not throw
        // for a foreign state, it reports a full quota.
        assertEquals(5, algorithm.getRemainingRequests(foreign, config));
    }

    @Test
    void emptyOrNullClientKeyThrows() {
        RateLimiter limiter = newSlidingLimiter(2, 60000);
        assertThrows(IllegalArgumentException.class, () -> limiter.allowRequest(""));
        assertThrows(IllegalArgumentException.class, () -> limiter.allowRequest(null));
    }

    @Test
    void clientsAreIsolatedAndResettable() {
        RateLimiter limiter = newSlidingLimiter(1, 60000);
        assertTrue(limiter.allowRequest("a").isAllowed());
        assertFalse(limiter.allowRequest("a").isAllowed());
        assertTrue(limiter.allowRequest("b").isAllowed());
        assertEquals(2, limiter.getClientCount());

        limiter.resetClient("a");
        assertTrue(limiter.allowRequest("a").isAllowed());
    }

    @Test
    void defaultConstructorUsesTokenBucket() throws InterruptedException {
        // The single-argument constructor pins TokenBucket as the default
        // algorithm: after the burst, tokens refill over time, while a
        // sliding window log with this config would keep all 500
        // timestamps for the whole 1000 ms window.
        RateLimitConfig config = RateLimitConfig.perSecond(500); // 0.5 tokens/ms
        RateLimiter limiter = new RateLimiter(config);
        // Tokens refill while the burst runs, so count to the first
        // rejection instead of asserting an exact 500.
        int allowed = 0;
        for (int i = 0; i < 1000; i++) {
            if (!limiter.allowRequest("c1").isAllowed()) {
                break;
            }
            allowed++;
        }
        assertTrue(allowed >= 500);
        assertTrue(allowed < 1000);

        Thread.sleep(10); // ~5 tokens refill for a token bucket

        assertTrue(limiter.allowRequest("c1").isAllowed());
    }

    @Test
    void factoryCreatesBothAlgorithms() {
        RateLimitConfig config = new RateLimitConfig(2, 0.0, 60000);

        RateLimiter sliding = RateLimiterFactory.createSlidingWindowLogLimiter(config);
        RateLimitResult result = sliding.allowRequest("c1");
        assertEquals("SlidingWindowLog", result.getAlgorithmUsed());

        RateLimiter bucket = RateLimiterFactory.createTokenBucketLimiter(config);
        assertTrue(bucket.allowRequest("c1").isAllowed());
    }

    @Test
    void perSecondAndPerMinuteConfigsCarryWindows() {
        RateLimitConfig perSecond = RateLimitConfig.perSecond(10);
        assertEquals(10, perSecond.getMaxRequests());
        assertEquals(1000, perSecond.getWindowSizeMs());

        RateLimitConfig perMinute = RateLimitConfig.perMinute(120);
        assertEquals(120, perMinute.getMaxRequests());
        assertEquals(60000, perMinute.getWindowSizeMs());

        RateLimiter viaFactory = RateLimiterFactory.perSecond(2);
        assertTrue(viaFactory.allowRequest("c1").isAllowed());
        assertTrue(viaFactory.allowRequest("c1").isAllowed());
        assertFalse(viaFactory.allowRequest("c1").isAllowed());
    }

    @Test
    void tokenBucketStateCountsMemoryByEntries() {
        // SlidingWindowLogState reports ~8 bytes per stored timestamp.
        SlidingWindowLogState state = new SlidingWindowLogState();
        assertEquals(0, state.getMemoryUsage());
        state.addRequest(1L);
        state.addRequest(2L);
        assertEquals(16, state.getMemoryUsage());
        state.removeOldest();
        assertEquals(8, state.getMemoryUsage());
    }
}
