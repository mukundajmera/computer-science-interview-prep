import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.TreeSet;

/**
 * Tests for the v2-scaled TokenBucketRateLimiter and SlidingWindowRateLimiter
 * (RateLimiter.java). Compile against the v2-scaled folder. The existing
 * multi-version UrlShortenerTest.java is left as is.
 */
class RateLimiterV2Test {

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void testTokenBucketAllowsCapacityThenDenies() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(3, 0);

        assertTrue(limiter.allowRequest("ip1"));
        assertTrue(limiter.allowRequest("ip1"));
        assertTrue(limiter.allowRequest("ip1"));
        assertFalse(limiter.allowRequest("ip1"));
        assertEquals(0, limiter.getRemainingTokens("ip1"));
    }

    @Test
    void testTokenBucketKeysAreIndependentAndUnknownKeyHasFullCapacity() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 0);
        assertEquals(2, limiter.getRemainingTokens("fresh"));

        assertTrue(limiter.allowRequest("a"));
        assertTrue(limiter.allowRequest("a"));
        assertFalse(limiter.allowRequest("a"));
        assertTrue(limiter.allowRequest("b"));
        assertEquals(1, limiter.getRemainingTokens("b"));
        // querying never creates or consumes a bucket
        assertEquals(2, limiter.getRemainingTokens("fresh"));
    }

    @Test
    void testTokenBucketRefillsOverTimeButNeverAboveCapacity() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 1000);
        assertTrue(limiter.allowRequest("k"));
        assertTrue(limiter.allowRequest("k"));
        sleep(50);
        assertTrue(limiter.allowRequest("k"));
        sleep(100);
        assertTrue(limiter.getRemainingTokens("k") <= 2);
        assertEquals(2, limiter.getRemainingTokens("k"));
    }

    @Test
    void testTokenBucketRefillMathUsesSecondsAndTruncatesPartialTokens() {
        // 1 token per second, capacity 5: drain the bucket, then wait about 0.55 s
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(5, 1);
        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.allowRequest("k"));
        }
        sleep(550);

        // roughly 0.55 of a token has come back: not enough to allow a request,
        // and the partial token is truncated, not rounded up
        assertEquals(0, limiter.getRemainingTokens("k"));
        assertFalse(limiter.allowRequest("k"));
    }

    @Test
    void testSlidingWindowAllowsMaxRequestsThenDenies() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(2, 60000);
        assertEquals(2, limiter.getRemainingTokens("u"));

        assertTrue(limiter.allowRequest("u"));
        assertEquals(1, limiter.getRemainingTokens("u"));
        assertTrue(limiter.allowRequest("u"));
        assertFalse(limiter.allowRequest("u"));
        assertEquals(0, limiter.getRemainingTokens("u"));
        assertTrue(limiter.allowRequest("other"));
    }

    @Test
    void testSlidingWindowForgetsRequestsOutsideTheWindow() {
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1, 300);
        assertTrue(limiter.allowRequest("u"));
        assertFalse(limiter.allowRequest("u"));
        sleep(600);
        assertEquals(1, limiter.getRemainingTokens("u"));
        assertTrue(limiter.allowRequest("u"));
    }

    @Test
    void testZeroCapacityLimitersDenyEverything() {
        assertFalse(new TokenBucketRateLimiter(0, 0).allowRequest("x"));
        assertFalse(new SlidingWindowRateLimiter(0, 1000).allowRequest("x"));
        assertEquals(0, new SlidingWindowRateLimiter(0, 1000).getRemainingTokens("x"));
    }

    @Test
    void testBothLimitersSatisfyTheSameInterface() {
        RateLimiter[] limiters = {new TokenBucketRateLimiter(1, 0), new SlidingWindowRateLimiter(1, 60000)};
        for (RateLimiter l : limiters) {
            assertTrue(l.allowRequest("k"));
            assertFalse(l.allowRequest("k"));
        }
        TreeSet<String> names = new TreeSet<>();
        for (Method m : RateLimiter.class.getDeclaredMethods()) {
            names.add(m.getName());
            assertFalse(m.isDefault());
        }
        assertTrue(RateLimiter.class.isInterface());
        assertEquals(0, RateLimiter.class.getTypeParameters().length);
        assertEquals(new TreeSet<>(Arrays.asList("allowRequest", "getRemainingTokens")), names);
    }
}
