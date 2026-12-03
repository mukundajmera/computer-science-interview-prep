import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-optimized track of rate-limiter (Java).
 *
 * v3 adds the thread-safe SlidingWindowCounter (weighted estimate over the
 * previous and current windows), the lock-based WeightedPermitGate, a
 * RateLimiter with local token-bucket and distributed modes, and a factory
 * that really returns SlidingWindowCounter limiters. All v3 classes are in
 * the default package, so this file is compiled against v3-optimized only.
 */
public class RateLimiterV3Test {

    private RateLimiter newCounterLimiter(int maxRequests, long windowSizeMs) {
        RateLimitConfig config = new RateLimitConfig(maxRequests, 0.0, windowSizeMs);
        return new RateLimiter(new SlidingWindowCounter(), config);
    }

    // ==================== SlidingWindowCounter ====================

    @Test
    void counterAllowsUpToMaxThenRejects() {
        RateLimiter limiter = newCounterLimiter(3, 60000);

        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertTrue(limiter.allowRequest("c1").isAllowed());

        RateLimitResult rejected = limiter.allowRequest("c1");
        assertFalse(rejected.isAllowed());
        assertEquals(0, rejected.getRemainingRequests());
        assertTrue(rejected.getRetryAfterMs() >= 0);
        assertEquals("SlidingWindowCounter", rejected.getAlgorithmUsed());
    }

    @Test
    void counterResetsAfterWindowsPass() throws InterruptedException {
        RateLimiter limiter = newCounterLimiter(2, 50);
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertFalse(limiter.allowRequest("c1").isAllowed());

        Thread.sleep(150); // more than two windows: everything resets

        // Pinned: after more than two windows both counters are zero, so
        // the remaining quota is the full max again.
        assertEquals(2, limiter.getRemainingRequests("c1"));
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertFalse(limiter.allowRequest("c1").isAllowed());
    }

    @Test
    void previousWindowCountIsWeightedDown() throws InterruptedException {
        // The defining behavior of the sliding window counter: one window
        // after a full window of 4, the previous count weighs about half,
        // so new requests are allowed again. A fixed-window counter (or a
        // weight of 1) would still reject here.
        RateLimiter limiter = newCounterLimiter(4, 60);
        for (int i = 0; i < 4; i++) {
            assertTrue(limiter.allowRequest("c1").isAllowed());
        }
        assertFalse(limiter.allowRequest("c1").isAllowed());

        Thread.sleep(90); // 1.5 windows: previous count weighs ~0.5

        assertTrue(limiter.allowRequest("c1").isAllowed());
    }

    @Test
    void counterNeverUnderServesTheLimit() throws InterruptedException {
        final RateLimiter limiter = newCounterLimiter(100, 60000);
        final int threads = 8;
        final int perThread = 50;
        final AtomicInteger allowed = new AtomicInteger();
        final CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        for (int t = 0; t < threads; t++) {
            pool.submit(() -> {
                try {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        if (limiter.allowRequest("same-client").isAllowed()) {
                            allowed.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);

        // Pinned as current behavior (DEFECT, reported in the PR body):
        // tryAcquire reads the snapshot and increments it in two separate
        // steps, so under concurrency a few requests over the limit slip
        // through (check-then-act race). Single-threaded runs are exact.
        // This test only pins the floor: the limit is never under-served.
        assertTrue(allowed.get() >= 100);
        if (allowed.get() > 100) {
            System.out.println("known race: allowed " + allowed.get() + " of 100");
        }
    }

    @Test
    void counterStateRejectsForeignTypes() {
        SlidingWindowCounter algorithm = new SlidingWindowCounter();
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
        // Pinned as current behavior: remaining for a foreign state is the
        // full quota, no exception.
        assertEquals(5, algorithm.getRemainingRequests(foreign, config));
    }

    @Test
    void unknownClientHasFullRemaining() {
        RateLimiter limiter = newCounterLimiter(4, 60000);
        // Pinned as current behavior: the distributed-mode limiter answers
        // from the config, not the algorithm.
        assertEquals(4, limiter.getRemainingRequests("never-seen"));
        assertEquals(0, limiter.getClientCount());
    }

    @Test
    void counterStateReportsFixedMemory() {
        // O(1) memory per client is the point of the counter: 32 bytes
        // regardless of request count.
        SlidingWindowCounterState state = new SlidingWindowCounterState();
        assertEquals(32, state.getMemoryUsage());
        state.incrementCurrentCount();
        state.incrementCurrentCount();
        assertEquals(32, state.getMemoryUsage());
    }

    // ==================== WeightedPermitGate ====================

    @Test
    void gateAcquiresAndReleasesWeightedPermits() throws InterruptedException {
        WeightedPermitGate gate = new WeightedPermitGate(5);
        assertTrue(gate.tryAcquire(3, 0));
        assertEquals(2, gate.availablePermits());
        assertTrue(gate.tryAcquire(2, 0));
        assertEquals(0, gate.availablePermits());

        gate.release(4);
        assertEquals(4, gate.availablePermits());
        assertEquals(5, gate.maxPermits());
    }

    @Test
    void gateTimesOutWhenThePoolIsFull() throws InterruptedException {
        WeightedPermitGate gate = new WeightedPermitGate(1);
        assertTrue(gate.tryAcquire(1, 0));
        // No permits left: the 20 ms timeout expires and returns false.
        assertFalse(gate.tryAcquire(1, 20));
    }

    @Test
    void gateReleaseWakesAWaitingAcquirer() throws InterruptedException {
        final WeightedPermitGate gate = new WeightedPermitGate(1);
        assertTrue(gate.tryAcquire(1, 0));

        final List<Boolean> acquired = new ArrayList<>();
        Thread waiter = new Thread(() -> {
            try {
                acquired.add(gate.tryAcquire(1, 5000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        waiter.start();
        Thread.sleep(50); // let the waiter block on the gate
        gate.release(1);
        waiter.join(5000);

        assertEquals(1, acquired.size());
        assertTrue(acquired.get(0));
    }

    @Test
    void gateReleaseIsFlooredAtZero() throws InterruptedException {
        // Pinned as current behavior: releasing more permits than are in
        // use clamps the used count at 0 instead of going negative.
        WeightedPermitGate gate = new WeightedPermitGate(5);
        assertTrue(gate.tryAcquire(2, 0));
        gate.release(3);
        assertEquals(5, gate.availablePermits());
    }

    @Test
    void gateValidatesWeights() {
        final WeightedPermitGate gate = new WeightedPermitGate(3);
        assertThrows(IllegalArgumentException.class, () -> gate.tryAcquire(0, 0));
        assertThrows(IllegalArgumentException.class, () -> gate.tryAcquire(4, 0));
        assertThrows(IllegalArgumentException.class, () -> gate.release(0));
        assertThrows(IllegalArgumentException.class, () -> new WeightedPermitGate(0));
    }

    // ==================== Local and distributed modes ====================

    @Test
    void localModeUsesTheTokenBucket() {
        // Refill 0 tokens/sec so the burst is deterministic (no token can
        // appear between back-to-back calls).
        RateLimitConfig config = new RateLimitConfig(2, 0);
        RateLimiter limiter = new RateLimiter(config);

        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertFalse(limiter.allowRequest("c1").isAllowed());
        assertEquals(2, limiter.getRemainingRequests("unknown"));

        limiter.resetClient("c1");
        assertTrue(limiter.allowRequest("c1").isAllowed());
    }

    @Test
    void emptyOrNullClientKeyThrows() {
        RateLimiter local = new RateLimiter(new RateLimitConfig(1, 1000));
        assertThrows(IllegalArgumentException.class, () -> local.allowRequest(""));
        assertThrows(IllegalArgumentException.class, () -> local.allowRequest(null));

        RateLimiter distributed = newCounterLimiter(1, 60000);
        assertThrows(IllegalArgumentException.class, () -> distributed.allowRequest(""));
    }

    /** Recording quota store for the distributed tests. */
    static class RecordingQuotaStore implements DistributedQuotaStore {
        final List<String> calls = new ArrayList<>();
        boolean allowed = true;
        int remaining = 7;

        @Override
        public QuotaDecision consume(String clientKey, int maxRequests, long windowSizeMs, long nowMs) {
            calls.add("consume:" + clientKey + ":" + maxRequests + ":" + windowSizeMs);
            return new QuotaDecision(allowed, remaining, nowMs + 1000, 0);
        }

        @Override
        public QuotaDecision peek(String clientKey, int maxRequests, long windowSizeMs, long nowMs) {
            calls.add("peek:" + clientKey + ":" + maxRequests + ":" + windowSizeMs);
            return new QuotaDecision(allowed, remaining, nowMs + 1000, 0);
        }
    }

    @Test
    void distributedStoreReceivesConsumeAndPeek() {
        RateLimitConfig config = RateLimitConfig.perSecond(5);
        RecordingQuotaStore store = new RecordingQuotaStore();
        RateLimiter limiter = new RateLimiter(
                new SlidingWindowCounter(), config, 60000, true, store);

        RateLimitResult result = limiter.allowRequest("c1");
        assertTrue(result.isAllowed());
        assertEquals(7, result.getRemainingRequests());

        // window = bucketCapacity / refillRatePerMs = 5 / 0.005 = 1000
        assertEquals("consume:c1:5:1000", store.calls.get(0));

        assertEquals(7, limiter.getRemainingRequests("c1"));
        assertEquals("peek:c1:5:1000", store.calls.get(1));
    }

    @Test
    void distributedWindowFallsBackTo1000WhenRefillIsZero() {
        // Pinned as current behavior: defaultWindowSizeMs returns 1000 when
        // refillRatePerMs <= 0.
        RateLimitConfig config = new RateLimitConfig(5, 0.0, 60000);
        RecordingQuotaStore store = new RecordingQuotaStore();
        RateLimiter limiter = new RateLimiter(
                new SlidingWindowCounter(), config, 60000, true, store);

        limiter.allowRequest("c1");
        assertEquals("consume:c1:5:1000", store.calls.get(0));
    }

    @Test
    void distributedRejectionIsPassedThrough() {
        RateLimitConfig config = RateLimitConfig.perSecond(1);
        RecordingQuotaStore store = new RecordingQuotaStore();
        store.allowed = false;
        store.remaining = 0;
        RateLimiter limiter = new RateLimiter(
                new SlidingWindowCounter(), config, 60000, true, store);

        assertFalse(limiter.allowRequest("c1").isAllowed());
    }

    // ==================== Factory ====================

    @Test
    void factoryCreatesSlidingWindowCounterLimiters() {
        RateLimitConfig config = new RateLimitConfig(2, 0.0, 60000);
        RateLimiter limiter = RateLimiterFactory.createSlidingWindowCounterLimiter(config);

        RateLimitResult result = limiter.allowRequest("c1");
        assertEquals("SlidingWindowCounter", result.getAlgorithmUsed());

        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertFalse(limiter.allowRequest("c1").isAllowed());
    }

    @Test
    void factoryCleanupFlagOverloadStillWorks() {
        // enableCleanup is accepted for API compatibility.
        RateLimitConfig config = new RateLimitConfig(1, 0.0, 60000);
        RateLimiter limiter = RateLimiterFactory.createSlidingWindowCounterLimiter(config, false);
        assertTrue(limiter.allowRequest("c1").isAllowed());
        assertFalse(limiter.allowRequest("c1").isAllowed());
    }

    @Test
    void factoryPerSecondAndPerMinute() {
        RateLimiter perSecond = RateLimiterFactory.perSecond(2);
        assertTrue(perSecond.allowRequest("c1").isAllowed());
        assertTrue(perSecond.allowRequest("c1").isAllowed());
        assertFalse(perSecond.allowRequest("c1").isAllowed());

        RateLimiter perMinute = RateLimiterFactory.perMinute(1);
        assertTrue(perMinute.allowRequest("c1").isAllowed());
        assertFalse(perMinute.allowRequest("c1").isAllowed());
    }
}
