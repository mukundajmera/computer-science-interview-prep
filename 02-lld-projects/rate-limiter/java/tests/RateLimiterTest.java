import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v1-basic track of rate-limiter (Java).
 *
 * v1 is the token-bucket RateLimiter: per-client buckets, burst up to
 * capacity, constant refill, reset and client isolation.
 *
 * The previous version of this file never touched the production code - it
 * simulated bucket arithmetic in local variables ("Would call
 * limiter.allowRequest()"), so it tested nothing. This rewrite exercises
 * the real v1 classes. All v1 classes are in the default package, so this
 * file is compiled against v1-basic only.
 */
public class RateLimiterTest {

    private RateLimitConfig config;
    private RateLimiter limiter;

    @BeforeEach
    void setUp() {
        // Refill 0 tokens/sec so bursts are deterministic (no token can
        // appear between back-to-back calls).
        config = new RateLimitConfig(3, 0);
        limiter = new RateLimiter(config);
    }

    @Test
    void burstUpToCapacityThenRejected() {
        RateLimitResult r1 = limiter.allowRequest("c1");
        RateLimitResult r2 = limiter.allowRequest("c1");
        RateLimitResult r3 = limiter.allowRequest("c1");
        RateLimitResult r4 = limiter.allowRequest("c1");

        assertTrue(r1.isAllowed());
        assertTrue(r2.isAllowed());
        assertTrue(r3.isAllowed());
        assertFalse(r4.isAllowed());

        assertEquals(2, r1.getRemainingTokens());
        assertEquals(1, r2.getRemainingTokens());
        assertEquals(0, r3.getRemainingTokens());
        assertEquals(0, r4.getRemainingTokens());
    }

    @Test
    void rejectedResultPointsAtAFutureReset() {
        RateLimitConfig onePerSec = new RateLimitConfig(1, 1);
        RateLimiter slow = new RateLimiter(onePerSec);
        assertTrue(slow.allowRequest("c1").isAllowed());
        RateLimitResult rejected = slow.allowRequest("c1");
        assertFalse(rejected.isAllowed());
        // One token short at 1 token/second means about a 1000 ms wait.
        assertTrue(rejected.getResetTimeMs() > System.currentTimeMillis());
    }

    @Test
    void tokensRefillWithElapsedTime() {
        // Algorithm-level test so the clock can be moved deterministically:
        // 0.001 tokens/ms (1/sec), so a whole token needs 1000 ms of real
        // time and wall-clock jitter between calls cannot add one.
        RateLimitConfig cfg = new RateLimitConfig(10, 1);
        TokenBucket bucket = new TokenBucket(cfg);
        TokenBucketState state = bucket.createInitialState();

        for (int i = 0; i < 5; i++) {
            assertTrue(bucket.tryAcquire(state).isAllowed());
        }
        assertEquals(5, bucket.getRemainingTokens(state));

        state.setLastRefillTimeMs(state.getLastRefillTimeMs() - 2000);

        // 5 + 2 due = 7, well below the cap so the exact refill math shows.
        assertEquals(7, bucket.getRemainingTokens(state));
        RateLimitResult refilled = bucket.tryAcquire(state);
        assertTrue(refilled.isAllowed());
        assertEquals(6, refilled.getRemainingTokens());
    }

    @Test
    void refillIsCappedAtCapacity() {
        RateLimitConfig cfg = new RateLimitConfig(2, 500);
        TokenBucket bucket = new TokenBucket(cfg);
        TokenBucketState state = bucket.createInitialState();

        bucket.tryAcquire(state);
        state.setLastRefillTimeMs(state.getLastRefillTimeMs() - 100000);
        // A huge due amount still caps at the capacity of 2.
        assertEquals(2, bucket.getRemainingTokens(state));
    }

    @Test
    void emptyOrNullClientKeyThrows() {
        assertThrows(IllegalArgumentException.class, () -> limiter.allowRequest(""));
        assertThrows(IllegalArgumentException.class, () -> limiter.allowRequest(null));
    }

    @Test
    void clientsAreIsolated() {
        RateLimitConfig cfg = new RateLimitConfig(1, 0);
        RateLimiter one = new RateLimiter(cfg);
        assertTrue(one.allowRequest("a").isAllowed());
        assertFalse(one.allowRequest("a").isAllowed());
        // A different client still has a full bucket.
        assertTrue(one.allowRequest("b").isAllowed());
        assertEquals(2, one.getClientCount());
    }

    @Test
    void resetClientRestoresQuota() {
        RateLimitConfig cfg = new RateLimitConfig(1, 0);
        RateLimiter one = new RateLimiter(cfg);
        assertTrue(one.allowRequest("a").isAllowed());
        assertFalse(one.allowRequest("a").isAllowed());
        one.resetClient("a");
        assertTrue(one.allowRequest("a").isAllowed());
    }

    @Test
    void unknownClientHasFullRemaining() {
        RateLimitConfig cfg = new RateLimitConfig(4, 0);
        RateLimiter four = new RateLimiter(cfg);
        assertEquals(4, four.getRemainingRequests("never-seen"));
        // Peeking does not create state.
        assertEquals(0, four.getClientCount());
    }

    @Test
    void perSecondFactory() {
        RateLimitConfig cfg = RateLimitConfig.perSecond(10);
        assertEquals(10, cfg.getBucketCapacity());
        assertEquals(0.01, cfg.getRefillRatePerMs(), 0.0001);
    }

    @Test
    void perMinuteFactoryUsesIntegerDivision() {
        // Pinned as current behavior: perMinute passes
        // requestsPerMinute / 60 in INT arithmetic as refillPerSecond, so
        // 30/min refills 0 tokens per second (burst of 1, then never again).
        RateLimitConfig cfg30 = RateLimitConfig.perMinute(30);
        assertEquals(1, cfg30.getBucketCapacity());
        assertEquals(0.0, cfg30.getRefillRatePerMs(), 0.0000001);

        RateLimitConfig cfg120 = RateLimitConfig.perMinute(120);
        assertEquals(2, cfg120.getBucketCapacity());
        assertEquals(0.002, cfg120.getRefillRatePerMs(), 0.0000001);
    }
}
