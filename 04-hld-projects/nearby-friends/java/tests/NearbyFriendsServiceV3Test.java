import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NearbyFriendsServiceV3Test {

    /** Deterministic clock for TTL/eviction tests (millis). */
    static class FakeClock implements java.util.function.LongSupplier {
        final AtomicLong now;

        FakeClock(long startMillis) {
            this.now = new AtomicLong(startMillis);
        }

        public long getAsLong() {
            return now.get();
        }

        void advance(long millis) {
            now.addAndGet(millis);
        }
    }

    // ------------------------------------------------------------------
    // v2 parity tests: same scenarios as NearbyFriendsServiceV2Test
    // (which includes the v1 scenarios), run against v3 with defaults.
    // ------------------------------------------------------------------

    @Test
    public void testLocationUpdateDispatched() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now);

        assertEquals(1, received.size());
        assertEquals("FriendB", received.get(0).getUserId());
    }

    @Test
    public void testDistanceCutoff() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        // LA coordinates (very far from NY)
        service.updateLocation("FriendB", 34.0522, -118.2437, now);

        assertEquals(0, received.size());
    }

    @Test
    public void testUserTtlExpiry() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        // Update is 11 minutes old
        service.updateLocation("FriendB", 40.7150, -74.0050, now - 11 * 60 * 1000L);

        assertEquals(0, received.size());
    }

    @Test
    public void testSubscribeUnsubscribeFriend() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        Consumer<LocationUpdateV2> handler = service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now);
        assertEquals(1, received.size());

        service.unsubscribeFromFriend("FriendB", handler);
        service.updateLocation("FriendB", 40.7150, -74.0050, now);
        assertEquals(1, received.size()); // Should not increase
    }

    @Test
    public void testOfflineFriendNotNotified() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        // User A doesn't have an active location in cache

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now);

        assertEquals(0, received.size());
    }

    @Test
    public void testInitialStateDeliveredOnSubscribe() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);
        service.updateLocation("FriendB", 40.7150, -74.0050, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        // FriendB already has a fresh in-range location before UserA subscribes.
        service.subscribeToFriend("UserA", "FriendB", received::add);

        assertEquals(1, received.size(), "subscriber gets the last known location immediately");
        assertEquals("FriendB", received.get(0).getUserId());

        service.updateLocation("FriendB", 40.7152, -74.0052, System.currentTimeMillis());
        assertEquals(2, received.size(), "live updates keep flowing after the snapshot");
    }

    @Test
    public void testInitialStateNotDeliveredWhenOutOfRange() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);
        service.updateLocation("FriendB", 34.0522, -118.2437, now); // LA

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        assertEquals(0, received.size());
    }

    @Test
    public void testInitialStateNotDeliveredWhenStale() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);
        service.updateLocation("FriendB", 40.7150, -74.0050, now - 11 * 60 * 1000L); // 11 min old

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        assertEquals(0, received.size());
    }

    @Test
    public void testPublishCountMetric() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("FriendB", 40.7150, -74.0050, now);
        service.updateLocation("FriendB", 40.7151, -74.0051, now + 1000);
        service.updateLocation("FriendB", 40.7152, -74.0052, now + 2000);
        service.updateLocation("FriendC", 40.7150, -74.0050, now);

        assertEquals(3, bus.getPublishCount("FriendB"));
        assertEquals(1, bus.getPublishCount("FriendC"));
        assertEquals(0, bus.getPublishCount("Nobody"));
    }

    @Test
    public void testThrottleDropsBurstUpdates() throws InterruptedException {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus, 250);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now + 1000);  // delivered (first)
        service.updateLocation("FriendB", 40.7151, -74.0051, now + 2000);  // dropped (inside interval)
        Thread.sleep(300);
        service.updateLocation("FriendB", 40.7152, -74.0052, now + 3000);  // delivered (interval passed)

        assertEquals(2, received.size());
        assertEquals(40.7150, received.get(0).getLatitude(), 0.000001);
        assertEquals(40.7152, received.get(1).getLatitude(), 0.000001);
    }

    @Test
    public void testNoThrottleByDefault() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now + 1000);
        service.updateLocation("FriendB", 40.7151, -74.0051, now + 2000);

        assertEquals(2, received.size(), "v1 behavior: every update is delivered");
    }

    @Test
    public void testOutOfOrderUpdateIgnored() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now);
        // A delayed duplicate from before the reconnect storm must not regress.
        service.updateLocation("FriendB", 34.0522, -118.2437, now - 30_000);

        LocationUpdateV2 stored = service.getUserLocation("FriendB");
        assertEquals(40.7150, stored.getLatitude(), 0.000001, "newer position is kept");
        assertEquals(1, received.size(), "stale update is not fanned out");
    }

    @Test
    public void testInvalidCoordinatesRejected() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(bus);

        long now = System.currentTimeMillis();
        assertThrows(IllegalArgumentException.class,
                () -> service.updateLocation("UserA", 91.0, -74.0060, now));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateLocation("UserA", 40.7128, -181.0, now));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateLocation("UserA", Double.NaN, -74.0060, now));

        assertNull(service.getUserLocation("UserA"), "invalid updates never stored");
    }

    // ------------------------------------------------------------------
    // v3-only tests: one or more per improvement.
    // ------------------------------------------------------------------

    // Improvement #1: movement-threshold publish suppression (Battery
    // Saver variant; fan-out is the bottleneck).

    @Test
    public void testFirstUpdateAlwaysPublished() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                bus, 0, System::currentTimeMillis, 0.5, null, null);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now + 1000);

        assertEquals(1, received.size(), "no prior published position -> publish");
        assertEquals(0, service.getSuppressedPublishes());
    }

    @Test
    public void testSmallMoveSuppressedButStoredAndPersisted() {
        PubSubBusV3 bus = new PubSubBusV3();
        LocationHistorySinkV3 sink = new LocationHistorySinkV3(10);
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                bus, 0, System::currentTimeMillis, 0.5, null, sink);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        service.updateLocation("FriendB", 40.7150, -74.0050, now + 1000);
        assertEquals(1, received.size());

        // A ~35-meter move: accepted and stored, but not fanned out.
        service.updateLocation("FriendB", 40.71501, -74.00501, now + 2000);

        assertEquals(1, received.size(), "sub-threshold move not published");
        assertEquals(1, bus.getPublishCount("FriendB"));
        assertEquals(1, service.getSuppressedPublishes());
        LocationUpdateV2 stored = service.getUserLocation("FriendB");
        assertEquals(40.71501, stored.getLatitude(), 0.000001,
                "stored location still refreshed (TTL/snapshot accuracy)");
        // UserA's update + FriendB's published + FriendB's suppressed update.
        assertEquals(3, sink.getRecorded(), "suppressed update still persisted to history");
    }

    @Test
    public void testCreepAccumulatesUntilThresholdThenPublishes() {
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                bus, 0, System::currentTimeMillis, 0.05, null, null);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);

        List<LocationUpdateV2> received = new ArrayList<>();
        service.subscribeToFriend("UserA", "FriendB", received::add);

        // One latitude degree is ~69 miles; each step is ~0.035 miles
        // (below the 0.05 threshold), two steps cumulate to ~0.069 (above).
        service.updateLocation("FriendB", 40.7150, -74.0050, now + 1000);  // published (first)
        service.updateLocation("FriendB", 40.7155, -74.0050, now + 2000);  // suppressed (+0.035 mi)
        service.updateLocation("FriendB", 40.7160, -74.0050, now + 3000);  // published (cumulative 0.069 mi)

        assertEquals(2, received.size());
        assertEquals(40.7160, received.get(1).getLatitude(), 0.000001);
        assertEquals(1, service.getSuppressedPublishes(),
                "staleness bounded vs last PUBLISHED position");
    }

    @Test
    public void testSuppressionSideStateTrimmedWithBoundedCache() {
        // Round-2 review fix: with suppression AND the bounded cache
        // both enabled, a fresh-user spray must keep EVERY per-user
        // map capped.
        FakeClock clock = new FakeClock(1_000_000_000L);
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                new PubSubBusV3(), 0, clock, 0.05, 3, null);
        for (int i = 0; i < 200; i++) {
            service.updateLocation("user" + i, 40.7128, -74.0060, clock.getAsLong() + i);
        }
        assertEquals(3, service.activeUserCount());
        assertTrue(service.lastPublishedCount() <= 3, "suppression side-state stays bounded too");
    }

    @Test
    public void testFirstUpdateAfterTtlGapPublishes() {
        // Round-2 review fix: a last-published position older than the
        // TTL counts as absent, so a user re-appears after a quiet gap
        // instead of staying invisible until they move far enough.
        FakeClock clock = new FakeClock(1_000_000_000L);
        PubSubBusV3 bus = new PubSubBusV3();
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                bus, 0, clock, 0.5, null, null);

        service.updateLocation("alice", 40.7128, -74.0060, clock.getAsLong());
        assertEquals(1, bus.getPublishCount("alice"));

        clock.advance(25 * 60 * 1000L); // TTL is 10 minutes: subscribers' view expired
        service.updateLocation("alice", 40.7128, -74.0060, clock.getAsLong()); // same spot
        assertEquals(2, bus.getPublishCount("alice"), "gap past TTL always publishes");
        assertEquals(0, service.getSuppressedPublishes());

        clock.advance(30_000L); // a quick sub-threshold update right after is still suppressed
        service.updateLocation("alice", 40.7128, -74.0060, clock.getAsLong());
        assertEquals(2, bus.getPublishCount("alice"));
        assertEquals(1, service.getSuppressedPublishes());
    }

    // Improvement #2: bounded location cache (TTL + least-recently-
    // updated eviction, injectable clock).

    @Test
    public void testTtlEvictionOnIdleBuildup() {
        FakeClock clock = new FakeClock(1_000_000_000L);
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                new PubSubBusV3(), 0, clock, null, 10, null);

        service.updateLocation("UserA", 40.7128, -74.0060, clock.getAsLong());
        service.updateLocation("UserB", 40.7150, -74.0050, clock.getAsLong());
        assertEquals(2, service.activeUserCount());

        clock.advance(11 * 60 * 1000L); // past the 10-minute TTL
        service.updateLocation("UserC", 34.0522, -118.2437, clock.getAsLong()); // write triggers the sweep

        assertNull(service.getUserLocation("UserA"));
        assertNull(service.getUserLocation("UserB"));
        assertNotNull(service.getUserLocation("UserC"));
        assertEquals(2, service.getEvictedEntries());
        assertEquals(1, service.activeUserCount());
    }

    @Test
    public void testCapSprayEvictsLeastRecentlyUpdated() {
        FakeClock clock = new FakeClock(1_000_000_000L);
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                new PubSubBusV3(), 0, clock, null, 3, null);

        for (int i = 0; i < 5; i++) { // fresh-user spray beyond the cap
            service.updateLocation("user" + i, 40.7128, -74.0060, clock.getAsLong() + i);
        }

        assertEquals(3, service.activeUserCount());
        assertNull(service.getUserLocation("user0"));
        assertNull(service.getUserLocation("user1"));
        assertNotNull(service.getUserLocation("user4"));
        assertEquals(2, service.getEvictedEntries());
    }

    @Test
    public void testUnboundedCacheByDefault() {
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(new PubSubBusV3());
        long now = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) {
            service.updateLocation("user" + i, 40.7128, -74.0060, now + i);
        }
        assertEquals(5, service.activeUserCount(), "v2 behavior: no cap, no eviction");
        assertEquals(0, service.getEvictedEntries());
    }

    // Improvement #3: bounded history sink with back-pressure (FR4).

    @Test
    public void testOutOfOrderAndInvalidUpdatesNotRecorded() {
        LocationHistorySinkV3 sink = new LocationHistorySinkV3(10);
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                new PubSubBusV3(), 0, System::currentTimeMillis, null, null, sink);

        long now = System.currentTimeMillis();
        service.updateLocation("UserA", 40.7128, -74.0060, now);
        service.updateLocation("UserA", 40.7150, -74.0050, now - 30_000); // out-of-order: ignored
        assertThrows(IllegalArgumentException.class,
                () -> service.updateLocation("UserA", 91.0, -74.0060, now + 1000));

        assertEquals(1, sink.getRecorded(), "only accepted updates reach history");
    }

    @Test
    public void testBackpressureDropsOldestAndCounts() {
        LocationHistorySinkV3 sink = new LocationHistorySinkV3(3);
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                new PubSubBusV3(), 0, System::currentTimeMillis, null, null, sink);

        long now = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) {
            service.updateLocation("user" + i, 40.7128, -74.0060, now + i);
        }

        assertEquals(5, sink.getRecorded());
        assertEquals(2, sink.getDroppedRecords());
        assertEquals(3, sink.pendingCount());
        List<LocationUpdateV2> remaining = sink.flush(10);
        assertEquals("user2", remaining.get(0).getUserId());
        assertEquals("user4", remaining.get(2).getUserId());
        assertEquals(sink.getRecorded(),
                sink.getFlushed() + sink.pendingCount() + sink.getDroppedRecords(),
                "recorded == flushed + pending + dropped");
    }

    @Test
    public void testFlushDrainsInBatches() {
        LocationHistorySinkV3 sink = new LocationHistorySinkV3(10);
        NearbyFriendsServiceV3 service = new NearbyFriendsServiceV3(
                new PubSubBusV3(), 0, System::currentTimeMillis, null, null, sink);

        long now = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) {
            service.updateLocation("user" + i, 40.7128, -74.0060, now + i);
        }

        List<LocationUpdateV2> first = sink.flush(2);
        assertEquals(2, first.size());
        assertEquals("user0", first.get(0).getUserId());
        List<LocationUpdateV2> rest = sink.flush(10);
        assertEquals(3, rest.size());
        assertEquals(5, sink.getFlushed());
        assertEquals(0, sink.pendingCount());
        assertEquals(2, sink.getBatches().size());
        assertTrue(sink.flush(10).isEmpty(), "empty flush is a no-op");
    }

    @Test
    public void testConstructorGuards() {
        assertThrows(IllegalArgumentException.class, () -> new LocationHistorySinkV3(0));
        assertThrows(IllegalArgumentException.class,
                () -> new NearbyFriendsServiceV3(new PubSubBusV3(), 0, System::currentTimeMillis, null, 0, null));
        assertThrows(IllegalArgumentException.class,
                () -> new NearbyFriendsServiceV3(new PubSubBusV3(), 0, System::currentTimeMillis, 0.0, null, null));
    }
}
