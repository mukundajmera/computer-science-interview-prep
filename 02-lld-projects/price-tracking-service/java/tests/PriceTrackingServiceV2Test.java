package v2_extended;

import org.junit.Assert;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tests for the v2-extended track of price-tracking-service (Java).
 *
 * v2 adds the SubscriptionService (threshold and percentage-drop alerts with
 * exactly-once-per-crossing state), the RateLimitedDispatcher over
 * ChannelAdapters, retention cleanup in InMemoryPriceHistoryStore and the
 * PriceCollectorV2 polling loop. This file lives in package v2_extended
 * because Channel, ChannelAdapter, RateLimitedDispatcher and
 * PriceAlertSubscription are package-private.
 */
public class PriceTrackingServiceV2Test {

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

    private MockClock clock;
    private List<String> sentMessages;
    private RateLimitedDispatcher dispatcher;
    private InMemoryPriceHistoryStore store;
    private SubscriptionService service;

    private void makeService(long retentionSeconds, int rateLimitWindowSec) {
        clock = new MockClock(Instant.ofEpochSecond(1000000));
        sentMessages = new ArrayList<>();
        Map<Channel, ChannelAdapter> adapters = new HashMap<>();
        adapters.put(Channel.EMAIL, (userId, message) -> sentMessages.add(message));
        dispatcher = new RateLimitedDispatcher(adapters, rateLimitWindowSec, clock);
        store = new InMemoryPriceHistoryStore(retentionSeconds, clock);
        service = new SubscriptionService(store, dispatcher);
    }

    private long now() {
        return clock.instant().getEpochSecond();
    }

    @Test
    public void testThresholdAlertCrossingAndUnsubscribe() {
        makeService(3600, 60);

        PriceAlertSubscription sub = new PriceAlertSubscription(
            "sub1", "u1", "p1", Optional.of(1000), Optional.empty(), Channel.EMAIL);
        service.subscribe(sub);

        // Initial price above threshold.
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1200, true));
        Assert.assertEquals(0, sentMessages.size());

        // Price drops below threshold - triggers an alert.
        clock.setInstant(clock.instant().plusSeconds(10));
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 900, true));
        Assert.assertEquals(1, sentMessages.size());

        // Price stays below threshold - no new alert (crossing logic).
        clock.setInstant(clock.instant().plusSeconds(70)); // past the rate limit
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 800, true));
        Assert.assertEquals(1, sentMessages.size());

        // Price goes above threshold.
        clock.setInstant(clock.instant().plusSeconds(10));
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1100, true));
        Assert.assertEquals(1, sentMessages.size());

        // Price drops below threshold again - second alert.
        clock.setInstant(clock.instant().plusSeconds(10));
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 950, true));
        Assert.assertEquals(2, sentMessages.size());

        // Unsubscribe: further drops send nothing.
        service.unsubscribe("sub1");
        clock.setInstant(clock.instant().plusSeconds(10));
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 850, true));
        Assert.assertEquals(2, sentMessages.size());
    }

    @Test
    public void testPriceExactlyAtTheThresholdDoesNotAlert() {
        // Pinned as current behavior: the threshold check is strictly <,
        // so a price equal to the threshold is not a crossing.
        makeService(3600, 60);
        PriceAlertSubscription sub = new PriceAlertSubscription(
            "sub6", "u6", "p6", Optional.of(1000), Optional.empty(), Channel.EMAIL);
        service.subscribe(sub);

        service.onPriceUpdate("p6", "m6", new PriceRecord(now(), 1000, true));
        Assert.assertEquals(0, sentMessages.size());
    }

    @Test
    public void testOutOfOrderTimestampsAndRetention() {
        makeService(3600, 60);

        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1200, true));

        // Out-of-order timestamp (earlier than the newest record).
        service.onPriceUpdate("p1", "m1", new PriceRecord(now() - 100, 900, true));
        Assert.assertEquals(Integer.valueOf(1200), store.getCurrentPrice("p1", "m1"));

        // Fast forward 2 hours, past the 1-hour retention.
        clock.setInstant(clock.instant().plusSeconds(7200));
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1100, true));

        Assert.assertEquals(1, store.getHistory("p1", "m1").size());
        Assert.assertEquals(Integer.valueOf(1100), store.getCurrentPrice("p1", "m1"));
    }

    @Test
    public void testRecordExactlyAtTheRetentionCutoffIsKept() {
        // Pinned as current behavior: cleanup removes records with
        // timestamp < cutoff, so a record exactly at the cutoff survives.
        makeService(3600, 60);
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1200, true));
        clock.setInstant(clock.instant().plusSeconds(3600)); // old record now exactly at the cutoff
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1100, true));
        Assert.assertEquals(2, store.getHistory("p1", "m1").size());
    }

    @Test
    public void testPriceCollectorFailedPollingAndMissingProduct() {
        makeService(3600, 60);

        Transport transport = new Transport() {
            @Override
            public Optional<Integer> fetchPrice(String productId, String merchantId) {
                if (productId.equals("missing")) return Optional.empty();
                return Optional.of(1500);
            }
        };

        List<String> products = new ArrayList<>();
        products.add("p1");
        products.add("missing");
        List<String> merchants = new ArrayList<>();
        merchants.add("m1");

        PriceCollectorV2 collector = new PriceCollectorV2(service, products, merchants, transport, clock);
        collector.poll();

        Assert.assertEquals(Integer.valueOf(1500), store.getCurrentPrice("p1", "m1"));
        Assert.assertNull(store.getCurrentPrice("missing", "m1"));
    }

    @Test
    public void testPercentageDropAlert() {
        makeService(48L * 3600, 60);

        PriceAlertSubscription sub = new PriceAlertSubscription(
            "sub2", "u2", "p2", Optional.empty(), Optional.of(20.0), Channel.EMAIL);
        service.subscribe(sub);

        long oldTime = now() - (25 * 60 * 60);
        service.onPriceUpdate("p2", "m2", new PriceRecord(oldTime, 1000, true));

        // 10% drop does not trigger.
        service.onPriceUpdate("p2", "m2", new PriceRecord(now(), 900, true));
        Assert.assertEquals(0, sentMessages.size());

        // 30% drop from the 25h-old record triggers.
        clock.setInstant(clock.instant().plusSeconds(1));
        service.onPriceUpdate("p2", "m2", new PriceRecord(now(), 700, true));
        Assert.assertEquals(1, sentMessages.size());
    }

    @Test
    public void testExactPercentageBoundaryTriggers() {
        // Pinned as current behavior: the drop check is >=, so a drop of
        // exactly percentageDrop triggers.
        makeService(48L * 3600, 60);
        PriceAlertSubscription sub = new PriceAlertSubscription(
            "sub5", "u5", "p5", Optional.empty(), Optional.of(50.0), Channel.EMAIL);
        service.subscribe(sub);

        long oldTime = now() - (25 * 60 * 60);
        service.onPriceUpdate("p5", "m5", new PriceRecord(oldTime, 1000, true));
        clock.setInstant(clock.instant().plusSeconds(1));
        service.onPriceUpdate("p5", "m5", new PriceRecord(now(), 500, true));
        Assert.assertEquals(1, sentMessages.size());
    }

    @Test
    public void testRateLimiting() {
        makeService(3600, 60);

        Assert.assertTrue(dispatcher.dispatch("sub3", "u3", Channel.EMAIL, "msg1"));
        Assert.assertEquals(1, sentMessages.size());

        Assert.assertFalse(dispatcher.dispatch("sub3", "u3", Channel.EMAIL, "msg2"));
        Assert.assertEquals(1, sentMessages.size());
    }

    @Test
    public void testDispatchAtExactlyTheWindowBoundaryIsAllowed() {
        // Pinned as current behavior: the rate-limit check is
        // (now - last) < window, so a send exactly window seconds after the
        // last one goes through.
        makeService(3600, 60);

        Assert.assertTrue(dispatcher.dispatch("sub3", "u3", Channel.EMAIL, "msg1"));
        clock.setInstant(clock.instant().plusSeconds(60));
        Assert.assertTrue(dispatcher.dispatch("sub3", "u3", Channel.EMAIL, "msg2"));
        Assert.assertEquals(2, sentMessages.size());
    }

    @Test
    public void testUnsupportedChannel() {
        makeService(3600, 60);

        // SMS has no registered adapter.
        Assert.assertFalse(dispatcher.dispatch("sub4", "u4", Channel.SMS, "msg"));
    }

    @Test
    public void testFailedDispatchDoesNotConsumeTheRateLimit() {
        // Pinned as current behavior: lastSent is only written after a
        // successful send, so an unsupported channel does not rate-limit a
        // later supported one on the same subscription id.
        makeService(3600, 60);

        Assert.assertFalse(dispatcher.dispatch("sub4", "u4", Channel.SMS, "msg"));
        Assert.assertTrue(dispatcher.dispatch("sub4", "u4", Channel.EMAIL, "msg"));
    }

    @Test
    public void testNoDeduplication() {
        // Pinned as current behavior: Java v2 appends every accepted tick;
        // deduplication only arrives in v3.
        makeService(3600, 60);
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1500, true));
        service.onPriceUpdate("p1", "m1", new PriceRecord(now(), 1500, true));
        Assert.assertEquals(2, store.getHistory("p1", "m1").size());
    }
}
