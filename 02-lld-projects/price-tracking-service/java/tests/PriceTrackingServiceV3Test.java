package v3_optimized;

import org.junit.Assert;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tests for the v3-optimized track of price-tracking-service (Java).
 *
 * Java v3 is the ring-buffer layer only: RingBuffer.OptimizedPriceTracker
 * (bloom-filter plus exact-scan dedup against the whole window), the bounded
 * moving average, the all-time low that survives eviction, and
 * RingBuffer.OptimizedPriceHistoryStore (dedup plus retention cleanup).
 * Unlike Python v3, Java v3 has no SubscriptionService / dispatcher /
 * collector layer - pinned below.
 */
public class PriceTrackingServiceV3Test {

    static class MockClock extends Clock {
        private Instant instant;

        MockClock(Instant instant) {
            this.instant = instant;
        }

        void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @Test
    public void testIdenticalConsecutiveTickRejected() {
        RingBuffer.OptimizedPriceTracker tracker = new RingBuffer.OptimizedPriceTracker(10);
        Assert.assertTrue(tracker.addTick("p1", "m1", new PriceRecord(1000, 500, true)));
        Assert.assertFalse(tracker.addTick("p1", "m1", new PriceRecord(1000, 500, true))); // duplicate

        Map<String, Object> stats = tracker.getStats("p1", "m1");
        Assert.assertEquals(500.0, (Double) stats.get("moving_average"), 0.001);
    }

    @Test
    public void testDuplicateOfAnOlderInWindowTickRejected() {
        // Pinned as current behavior: Java v3 dedups against every record in
        // the current window (bloom filter plus exact scan), not only the
        // last one - unlike Python v3, which dedups consecutive ticks only.
        RingBuffer.OptimizedPriceTracker tracker = new RingBuffer.OptimizedPriceTracker(10);
        Assert.assertTrue(tracker.addTick("p1", "m1", new PriceRecord(1000, 500, true)));
        Assert.assertTrue(tracker.addTick("p1", "m1", new PriceRecord(1001, 700, true)));
        Assert.assertFalse(tracker.addTick("p1", "m1", new PriceRecord(1000, 500, true))); // repeat of the first tick

        Map<String, Object> stats = tracker.getStats("p1", "m1");
        Assert.assertEquals(600.0, (Double) stats.get("moving_average"), 0.001);
    }

    @Test
    public void testSamePriceAtANewTimestampIsNotADuplicate() {
        RingBuffer.OptimizedPriceTracker tracker = new RingBuffer.OptimizedPriceTracker(10);
        Assert.assertTrue(tracker.addTick("p1", "m1", new PriceRecord(1000, 500, true)));
        Assert.assertTrue(tracker.addTick("p1", "m1", new PriceRecord(1001, 500, true)));
        Map<String, Object> stats = tracker.getStats("p1", "m1");
        Assert.assertEquals(500.0, (Double) stats.get("moving_average"), 0.001);
    }

    @Test
    public void testWindowEvictionUpdatesTheMovingAverage() {
        RingBuffer.OptimizedPriceTracker tracker = new RingBuffer.OptimizedPriceTracker(2);
        tracker.addTick("p1", "m1", new PriceRecord(1000, 100, true));
        tracker.addTick("p1", "m1", new PriceRecord(1001, 200, true));

        Map<String, Object> stats = tracker.getStats("p1", "m1");
        Assert.assertEquals(150.0, (Double) stats.get("moving_average"), 0.01);

        // Push out the oldest.
        tracker.addTick("p1", "m1", new PriceRecord(1002, 300, true));
        stats = tracker.getStats("p1", "m1");
        Assert.assertEquals(250.0, (Double) stats.get("moving_average"), 0.01); // (200 + 300) / 2
        Assert.assertEquals(Integer.valueOf(100), (Integer) stats.get("all_time_low"));
    }

    @Test
    public void testAllTimeLowSurvivesWindowEviction() {
        RingBuffer.OptimizedPriceTracker tracker = new RingBuffer.OptimizedPriceTracker(2);
        tracker.addTick("p1", "m1", new PriceRecord(1000, 500, true));
        tracker.addTick("p1", "m1", new PriceRecord(1001, 200, true));
        tracker.addTick("p1", "m1", new PriceRecord(1002, 800, true));

        Map<String, Object> stats = tracker.getStats("p1", "m1");
        Assert.assertEquals(Integer.valueOf(200), (Integer) stats.get("all_time_low"));
    }

    @Test
    public void testStatsForAnUnknownProductAreNull() {
        RingBuffer.OptimizedPriceTracker tracker = new RingBuffer.OptimizedPriceTracker(10);
        Map<String, Object> stats = tracker.getStats("p9", "m9");
        Assert.assertNull(stats.get("moving_average"));
        Assert.assertNull(stats.get("all_time_low"));
        Assert.assertNull(stats.get("current_price"));
    }

    @Test
    public void testStoreDoesNotAppendADuplicateTick() {
        // Pinned as current behavior: the v3 store gates history appends on
        // the tracker accepting the tick (Java v2 stores duplicates).
        MockClock clock = new MockClock(Instant.ofEpochSecond(1000000));
        RingBuffer.OptimizedPriceHistoryStore store = new RingBuffer.OptimizedPriceHistoryStore(3600, clock);

        store.addPriceTick("p1", "m1", new PriceRecord(clock.instant().getEpochSecond(), 1500, true));
        store.addPriceTick("p1", "m1", new PriceRecord(clock.instant().getEpochSecond(), 1500, true));

        Assert.assertEquals(1, store.getHistory("p1", "m1").size());
        Assert.assertEquals(Integer.valueOf(1500), store.getCurrentPrice("p1", "m1"));
    }

    @Test
    public void testStoreRetentionKeepsTheCutoffBoundary() {
        // Pinned as current behavior: cleanup removes records with
        // timestamp < cutoff, so a record exactly at the cutoff survives.
        MockClock clock = new MockClock(Instant.ofEpochSecond(1000000));
        RingBuffer.OptimizedPriceHistoryStore store = new RingBuffer.OptimizedPriceHistoryStore(3600, clock);

        store.addPriceTick("p1", "m1", new PriceRecord(clock.instant().getEpochSecond(), 1200, true));
        clock.setInstant(clock.instant().plusSeconds(3600)); // old record now exactly at the cutoff
        store.addPriceTick("p1", "m1", new PriceRecord(clock.instant().getEpochSecond(), 1100, true));

        Assert.assertEquals(2, store.getHistory("p1", "m1").size());
        Assert.assertEquals(Integer.valueOf(1100), store.getCurrentPrice("p1", "m1"));
    }

    @Test
    public void testConcurrentAddsKeepTheAllTimeLow() throws InterruptedException {
        final RingBuffer.OptimizedPriceTracker tracker = new RingBuffer.OptimizedPriceTracker(1000);

        Runnable worker = () -> {
            for (int i = 0; i < 100; i++) {
                tracker.addTick("p1", "m1", new PriceRecord(i, i * 10, true));
            }
        };

        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            threads.add(new Thread(worker));
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        Map<String, Object> stats = tracker.getStats("p1", "m1");
        Assert.assertEquals(Integer.valueOf(0), (Integer) stats.get("all_time_low"));
    }

    @Test
    public void testV3HasNoServiceDispatcherOrCollectorLayer() {
        // Pinned as current behavior: Java v3 ships only the ring-buffer
        // store layer (PriceHistoryStore, PriceRecord, RingBuffer) - the
        // SubscriptionService, RateLimitedDispatcher and PriceCollectorV2
        // that Python v3 carries over from v2 do not exist here.
        for (String name : new String[] {
                "v3_optimized.SubscriptionService",
                "v3_optimized.RateLimitedDispatcher",
                "v3_optimized.PriceCollectorV2",
                "v3_optimized.Channel"}) {
            try {
                Class.forName(name);
                Assert.fail(name + " should not exist in v3_optimized");
            } catch (ClassNotFoundException expected) {
                // pinned
            }
        }
    }
}
