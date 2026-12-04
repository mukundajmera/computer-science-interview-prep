import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tests for the v2-scaled track: ProviderRateLimiter, DeduplicationService and
 * ProviderCircuitBreaker (RateLimitingAndDedup.java). Compile against the
 * v2-scaled folder.
 */
class RateLimitingAndDedupV2Test {

    @Test
    void testUnconfiguredProviderIsNeverLimited() {
        ProviderRateLimiter limiter = new ProviderRateLimiter();
        for (int i = 0; i < 50; i++) {
            assertTrue(limiter.allowRequest("unknown"));
        }
    }

    @Test
    void testBucketAllowsCapacityThenRejectsThenRefills() throws InterruptedException {
        ProviderRateLimiter limiter = new ProviderRateLimiter();
        limiter.configure("sendgrid", 2);

        assertTrue(limiter.allowRequest("sendgrid"));
        assertTrue(limiter.allowRequest("sendgrid"));
        assertFalse(limiter.allowRequest("sendgrid"));
        // Another provider is unaffected.
        assertTrue(limiter.allowRequest("twilio"));

        // 2 tokens per second: after 700ms at least one token is back.
        Thread.sleep(700);
        assertTrue(limiter.allowRequest("sendgrid"));
    }

    @Test
    void testRefillNeverRaisesTokensAboveCapacity() throws Exception {
        ProviderRateLimiter limiter = new ProviderRateLimiter();
        limiter.configure("capped", 2);
        Field bucketsField = ProviderRateLimiter.class.getDeclaredField("buckets");
        bucketsField.setAccessible(true);
        Object bucket = ((Map<?, ?>) bucketsField.get(limiter)).get("capped");
        Field lastRefill = bucket.getClass().getDeclaredField("lastRefill");
        lastRefill.setAccessible(true);
        Field tokens = bucket.getClass().getDeclaredField("tokens");
        tokens.setAccessible(true);

        // Bucket is full; pretend the last refill was 100 seconds ago.
        lastRefill.setLong(bucket, System.currentTimeMillis() - 100000L);
        assertTrue(limiter.allowRequest("capped"));

        // Capacity 2, one token consumed: refill is capped, so about 1 is left, not ~200.
        assertTrue(tokens.getDouble(bucket) <= 1.5);
        assertTrue(limiter.allowRequest("capped"));
        assertFalse(limiter.allowRequest("capped"));
    }

    @Test
    void testWaitForSlotReturnsOnceTokenIsAvailable() throws InterruptedException {
        ProviderRateLimiter limiter = new ProviderRateLimiter();
        limiter.configure("fast", 20);
        for (int i = 0; i < 20; i++) {
            assertTrue(limiter.allowRequest("fast"));
        }
        assertFalse(limiter.allowRequest("fast"));

        long start = System.currentTimeMillis();
        limiter.waitForSlot("fast");
        long waited = System.currentTimeMillis() - start;

        // One token needs about 50ms at 20 per second.
        assertTrue(waited >= 20 && waited < 2000);
    }

    @Test
    void testIdempotencyKeyRoundTripAndEmptyKeysIgnored() {
        DeduplicationService dedup = new DeduplicationService();

        assertNull(dedup.checkIdempotencyKey("k1"));
        dedup.storeIdempotencyKey("k1", "n-1");
        assertEquals("n-1", dedup.checkIdempotencyKey("k1"));
        assertNull(dedup.checkIdempotencyKey("k2"));

        dedup.storeIdempotencyKey(null, "n-2");
        dedup.storeIdempotencyKey("", "n-3");
        assertNull(dedup.checkIdempotencyKey(null));
        assertNull(dedup.checkIdempotencyKey(""));
    }

    @Test
    void testContentDuplicateWithinWindowIgnoresVariableOrder() {
        DeduplicationService dedup = new DeduplicationService();
        Map<String, String> ab = new LinkedHashMap<>();
        ab.put("a", "1");
        ab.put("b", "2");
        Map<String, String> ba = new LinkedHashMap<>();
        ba.put("b", "2");
        ba.put("a", "1");

        assertFalse(dedup.isContentDuplicate("u1", "t1", "EMAIL", ab));
        assertTrue(dedup.isContentDuplicate("u1", "t1", "EMAIL", ab));
        assertTrue(dedup.isContentDuplicate("u1", "t1", "EMAIL", ba));
    }

    @Test
    void testContentDuplicateKeyCoversUserTemplateChannelAndVariables() {
        DeduplicationService dedup = new DeduplicationService();
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("a", "1");
        Map<String, String> other = new LinkedHashMap<>();
        other.put("a", "2");

        assertFalse(dedup.isContentDuplicate("u1", "t1", "EMAIL", vars));
        assertFalse(dedup.isContentDuplicate("u2", "t1", "EMAIL", vars));
        assertFalse(dedup.isContentDuplicate("u1", "t2", "EMAIL", vars));
        assertFalse(dedup.isContentDuplicate("u1", "t1", "SMS", vars));
        assertFalse(dedup.isContentDuplicate("u1", "t1", "EMAIL", other));
        // Null variables are accepted and form their own key.
        assertFalse(dedup.isContentDuplicate("u1", "t1", "EMAIL", null));
        assertTrue(dedup.isContentDuplicate("u1", "t1", "EMAIL", null));
    }

    @SuppressWarnings("unchecked")
    @Test
    void testContentDuplicateWindowExpiresAfterOneHourAndCleanupDropsOldEntries() throws Exception {
        DeduplicationService dedup = new DeduplicationService();
        Map<String, String> vars = new LinkedHashMap<>();
        vars.put("a", "1");
        assertFalse(dedup.isContentDuplicate("u1", "t1", "EMAIL", vars));

        // No clock seam: age the stored timestamp by reflection.
        Field field = DeduplicationService.class.getDeclaredField("contentHashes");
        field.setAccessible(true);
        Map<String, Long> hashes = (Map<String, Long>) field.get(dedup);
        assertEquals(1, hashes.size());
        String key = hashes.keySet().iterator().next();

        hashes.put(key, System.currentTimeMillis() - 59L * 60 * 1000);
        assertTrue(dedup.isContentDuplicate("u1", "t1", "EMAIL", vars));

        hashes.put(key, System.currentTimeMillis() - 61L * 60 * 1000);
        dedup.cleanup();
        assertEquals(0, hashes.size());

        hashes.put(key, System.currentTimeMillis() - 61L * 60 * 1000);
        assertFalse(dedup.isContentDuplicate("u1", "t1", "EMAIL", vars));
    }

    @Test
    void testCleanupKeepsFreshEntries() {
        DeduplicationService dedup = new DeduplicationService();
        assertFalse(dedup.isContentDuplicate("u1", "t1", "EMAIL", null));

        dedup.cleanup();

        assertTrue(dedup.isContentDuplicate("u1", "t1", "EMAIL", null));
    }

    @Test
    void testCircuitBreakerOpensAtThresholdAndSuccessResets() {
        ProviderCircuitBreaker breaker = new ProviderCircuitBreaker(3, 60_000);

        assertFalse(breaker.isOpen());
        breaker.recordFailure();
        breaker.recordFailure();
        assertFalse(breaker.isOpen());
        breaker.recordFailure();
        assertTrue(breaker.isOpen());

        breaker.recordSuccess();
        assertFalse(breaker.isOpen());
        // Failure count was reset: two more failures do not reopen it.
        breaker.recordFailure();
        breaker.recordFailure();
        assertFalse(breaker.isOpen());
    }

    @Test
    void testCircuitBreakerClosesAfterResetTimeAndRestartsCount() throws InterruptedException {
        ProviderCircuitBreaker breaker = new ProviderCircuitBreaker(2, 60);
        breaker.recordFailure();
        breaker.recordFailure();
        assertTrue(breaker.isOpen());

        Thread.sleep(120);
        assertFalse(breaker.isOpen());

        // The count restarted from zero, so one failure is not enough.
        breaker.recordFailure();
        assertFalse(breaker.isOpen());
        breaker.recordFailure();
        assertTrue(breaker.isOpen());
    }
}
