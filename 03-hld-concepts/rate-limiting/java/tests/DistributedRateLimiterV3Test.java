import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tests for the v3 DistributedRateLimiter: tiers, per-user and per-endpoint
 * limits, HTTP headers, metrics and the in-memory store. Plain main() test in
 * the default package, matching the existing RateLimiterTest style.
 *
 * Counters are keyed by the current fixed window, so a test that straddles a
 * window boundary would see a fresh counter. awaitMidWindow() sleeps past a
 * boundary that is about to happen, which keeps the counting tests
 * deterministic without a clock seam. The header test uses a scripted store
 * so the ttl values are exact.
 */
public class DistributedRateLimiterV3Test {

    private static final long WINDOW_MS = 60000L;

    public static void main(String[] args) throws Exception {
        System.out.println("Running DistributedRateLimiterV3Test...");
        userLimitCountsDownThenRejects();
        usersAndTiersAreCountedSeparately();
        defaultTiersCarryExpectedLimits();
        unknownTierUsesFreeLimitsUnderItsOwnName();
        addTierOverridesAnExistingTier();
        endpointLimitIsTenTimesTheTierAndSharedByUsers();
        headersForAllowedAndRejectedDecisions();
        remainingHeaderNeverGoesNegative();
        metricsCountRequestsAndRejections();
        inMemoryStoreCountsAndExpires();
        System.out.println("DistributedRateLimiterV3Test passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + " got " + actual);
        }
    }

    /** Waits out a fixed-window boundary that is within 1.5s. */
    private static void awaitMidWindow() throws InterruptedException {
        long intoWindow = System.currentTimeMillis() % WINDOW_MS;
        if (intoWindow > WINDOW_MS - 1500) {
            Thread.sleep(WINDOW_MS - intoWindow + 50);
        }
    }

    private static DistributedRateLimiter newLimiter() {
        return new DistributedRateLimiter(new DistributedRateLimiter.InMemoryRateLimitStore());
    }

    private static void userLimitCountsDownThenRejects() throws Exception {
        awaitMidWindow();
        DistributedRateLimiter limiter = newLimiter();
        limiter.addTier(new DistributedRateLimiter.TierConfig("tiny", 3, 60, 0));
        List<DistributedRateLimiter.RateLimitDecision> decisions = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            decisions.add(limiter.checkRateLimit("u", "tiny"));
        }
        check(decisions.get(0).isAllowed() && decisions.get(1).isAllowed()
                && decisions.get(2).isAllowed(), "first three allowed");
        check(!decisions.get(3).isAllowed(), "fourth rejected");
        checkEquals(2L, decisions.get(0).getRemaining(), "remaining after 1st");
        checkEquals(1L, decisions.get(1).getRemaining(), "remaining after 2nd");
        checkEquals(0L, decisions.get(2).getRemaining(), "remaining after 3rd");
        DistributedRateLimiter.RateLimitDecision rejected = decisions.get(3);
        checkEquals("user", rejected.getLimitedBy(), "limitedBy");
        checkEquals(3L, rejected.getLimit(), "limit");
        checkEquals(0L, rejected.getRemaining(), "remaining when rejected");
        checkEquals(rejected.getResetMs(), rejected.getRetryAfterMs(), "retryAfter == reset");
        check(rejected.getResetMs() > 0 && rejected.getResetMs() <= WINDOW_MS,
                "resetMs within the window: " + rejected.getResetMs());
        check(decisions.get(0).getLimitedBy() == null, "allowed has no limitedBy");
        checkEquals(0L, decisions.get(0).getRetryAfterMs(), "allowed retryAfter");
        limiter.shutdown();
    }

    private static void usersAndTiersAreCountedSeparately() throws Exception {
        awaitMidWindow();
        DistributedRateLimiter limiter = newLimiter();
        // Both tiers allow five requests per window, so a user counter key
        // that dropped the tier would reject alice's sixth request overall.
        limiter.addTier(new DistributedRateLimiter.TierConfig("a", 5, 60, 0));
        limiter.addTier(new DistributedRateLimiter.TierConfig("b", 5, 60, 0));
        for (int i = 0; i < 3; i++) {
            check(limiter.checkRateLimit("alice", "a").isAllowed(), "alice on a " + i);
        }
        check(limiter.checkRateLimit("bob", "a").isAllowed(), "bob has his own counter");
        for (int i = 0; i < 3; i++) {
            check(limiter.checkRateLimit("alice", "b").isAllowed(),
                    "same user on another tier uses a different key " + i);
        }
        limiter.shutdown();
    }

    private static void defaultTiersCarryExpectedLimits() throws Exception {
        awaitMidWindow();
        DistributedRateLimiter limiter = newLimiter();
        checkEquals(100L, limiter.checkRateLimit("u", "free").getLimit(), "free");
        checkEquals(500L, limiter.checkRateLimit("u", "basic").getLimit(), "basic");
        checkEquals(2000L, limiter.checkRateLimit("u", "premium").getLimit(), "premium");
        checkEquals(10000L, limiter.checkRateLimit("u", "enterprise").getLimit(), "enterprise");
        limiter.shutdown();
    }

    private static void unknownTierUsesFreeLimitsUnderItsOwnName() throws Exception {
        // Pinned as current behavior: an unknown tier name falls back to the
        // free limits, but the decision keeps the requested name.
        awaitMidWindow();
        DistributedRateLimiter limiter = newLimiter();
        DistributedRateLimiter.RateLimitDecision decision = limiter.checkRateLimit("u", "platinum");
        check(decision.isAllowed(), "allowed");
        checkEquals(100L, decision.getLimit(), "free limit");
        checkEquals("platinum", decision.getTier(), "requested tier name kept");
        limiter.shutdown();
    }

    private static void addTierOverridesAnExistingTier() throws Exception {
        awaitMidWindow();
        DistributedRateLimiter limiter = newLimiter();
        limiter.addTier(new DistributedRateLimiter.TierConfig("free", 1, 60, 0));
        check(limiter.checkRateLimit("u", "free").isAllowed(), "first allowed");
        check(!limiter.checkRateLimit("u", "free").isAllowed(), "second rejected by override");
        limiter.shutdown();
    }

    private static void endpointLimitIsTenTimesTheTierAndSharedByUsers() throws Exception {
        awaitMidWindow();
        DistributedRateLimiter limiter = newLimiter();
        limiter.addTier(new DistributedRateLimiter.TierConfig("tiny", 2, 60, 0)); // endpoint limit 20
        int allowed = 0;
        DistributedRateLimiter.RateLimitDecision last = null;
        for (int i = 0; i < 11; i++) { // 11 users x 2 requests = 22 endpoint hits
            for (int j = 0; j < 2; j++) {
                last = limiter.checkRateLimit("user-" + i, "tiny", "/search");
                if (last.isAllowed()) {
                    allowed++;
                }
            }
        }
        checkEquals(20, allowed, "allowed requests");
        check(!last.isAllowed(), "last request rejected");
        checkEquals("endpoint", last.getLimitedBy(), "limitedBy");
        checkEquals(20L, last.getLimit(), "endpoint limit");
        checkEquals(2L, limiter.getMetrics().getRejectedRequests(), "rejected count");
        limiter.shutdown();
    }

    /** Store whose increment results are scripted: count grows, ttl is fixed. */
    private static class ScriptedStore implements DistributedRateLimiter.RateLimitStore {
        private final long ttlMs;
        private final Map<String, Long> counts = new HashMap<>();

        ScriptedStore(long ttlMs) {
            this.ttlMs = ttlMs;
        }

        @Override
        public DistributedRateLimiter.IncrementResult increment(String key, long windowMs) {
            long count = counts.merge(key, 1L, Long::sum);
            return new DistributedRateLimiter.IncrementResult(count, ttlMs);
        }

        @Override
        public long getCount(String key) {
            return counts.getOrDefault(key, 0L);
        }
    }

    private static void headersForAllowedAndRejectedDecisions() {
        DistributedRateLimiter limiter = new DistributedRateLimiter(new ScriptedStore(59500));
        limiter.addTier(new DistributedRateLimiter.TierConfig("tiny", 1, 60, 0));
        DistributedRateLimiter.RateLimitDecision ok = limiter.checkRateLimit("u", "tiny");
        long before = System.currentTimeMillis();
        Map<String, String> headers = ok.getHeaders();
        long after = System.currentTimeMillis();
        checkEquals("[X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset]",
                headers.keySet().toString(), "allowed header names, in order");
        checkEquals("1", headers.get("X-RateLimit-Limit"), "limit header");
        checkEquals("0", headers.get("X-RateLimit-Remaining"), "remaining header");
        long reset = Long.parseLong(headers.get("X-RateLimit-Reset"));
        check(reset >= before + 59500 && reset <= after + 59500, "reset header is now + ttl");

        DistributedRateLimiter.RateLimitDecision rejected = limiter.checkRateLimit("u", "tiny");
        Map<String, String> rejectedHeaders = rejected.getHeaders();
        // 59500ms truncates to 59 whole seconds.
        checkEquals("59", rejectedHeaders.get("Retry-After"), "Retry-After seconds");
        checkEquals("0", rejectedHeaders.get("X-RateLimit-Remaining"), "remaining header");
        check(!headers.containsKey("Retry-After"), "allowed decision has no Retry-After");
        limiter.shutdown();
    }

    private static void remainingHeaderNeverGoesNegative() {
        DistributedRateLimiter.RateLimitDecision decision =
                new DistributedRateLimiter.RateLimitDecision(true, "t", 5, -3, 0, 0, null);
        checkEquals("0", decision.getHeaders().get("X-RateLimit-Remaining"), "clamped remaining");
    }

    private static void metricsCountRequestsAndRejections() throws Exception {
        awaitMidWindow();
        DistributedRateLimiter limiter = newLimiter();
        limiter.addTier(new DistributedRateLimiter.TierConfig("tiny", 1, 60, 0));
        check(limiter.getMetrics().getAcceptanceRate() == 100.0, "no traffic means 100%");
        limiter.checkRateLimit("alice", "tiny");
        limiter.checkRateLimit("alice", "tiny");
        limiter.checkRateLimit("alice", "tiny");
        DistributedRateLimiter.Metrics metrics = limiter.getMetrics();
        checkEquals(3L, metrics.getTotalRequests(), "total");
        checkEquals(1L, metrics.getAllowedRequests(), "allowed");
        checkEquals(2L, metrics.getRejectedRequests(), "rejected");
        checkEquals(2L, metrics.getRejectionsByTier().get("tiny"), "rejections by tier");
        check(Math.abs(metrics.getAcceptanceRate() - 100.0 / 3) < 1e-9, "acceptance rate");
        limiter.shutdown();
    }

    private static void inMemoryStoreCountsAndExpires() throws Exception {
        DistributedRateLimiter.InMemoryRateLimitStore store =
                new DistributedRateLimiter.InMemoryRateLimitStore();
        checkEquals(0L, store.getCount("k"), "unknown key");
        DistributedRateLimiter.IncrementResult first = store.increment("k", 100);
        checkEquals(1L, first.count, "first increment");
        check(first.ttlMs > 0 && first.ttlMs <= 100, "ttl within the window: " + first.ttlMs);
        DistributedRateLimiter.IncrementResult second = store.increment("k", 100);
        checkEquals(2L, second.count, "second increment");
        check(second.ttlMs <= 100, "ttl never exceeds the window: " + second.ttlMs);
        Thread.sleep(25); // ttl must shrink by roughly the elapsed time
        check(store.increment("k", 100).ttlMs <= 80, "ttl decreases as the window ages");
        checkEquals(1L, store.increment("other", 100).count, "keys are independent");
        checkEquals(3L, store.getCount("k"), "getCount");
        Thread.sleep(250); // well past the 100ms window
        checkEquals(1L, store.increment("k", 100).count, "expired key restarts at 1");
    }
}
