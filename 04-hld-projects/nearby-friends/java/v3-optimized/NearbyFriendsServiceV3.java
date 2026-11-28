import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * v3-optimized nearby friends service.
 *
 * Improvements over v2-extended (each has dedicated tests):
 *
 * 1. Movement-threshold publish suppression (DESIGN.md "Battery Saver"
 *    variant; DESIGN.md sizing names the 1.33M/s fan-out - not ingest -
 *    as the bottleneck): an accepted update whose displacement from the
 *    user's last PUBLISHED position is below minPublishDistanceMiles
 *    refreshes the stored location (TTL stays fresh and reconnect
 *    snapshots stay accurate) and is persisted to history, but is NOT
 *    fanned out. Comparing against the last published position - not
 *    the last stored one - keeps subscriber-visible staleness bounded
 *    by the threshold even when the user creeps in small steps. A
 *    last-published position older than the TTL counts as absent: the
 *    first update after a quiet gap always publishes, because a
 *    subscriber's view of the user has expired by then (v2 would fan
 *    out too). The saved pushes are counted in suppressedPublishes.
 *    Default null: v2 behavior, every accepted update publishes.
 *
 * 2. Bounded location cache (bounded memory; the 10-minute TTL of
 *    FR3): when maxActiveUsers is set, the active-user table evicts
 *    entries whose update is older than the TTL (via an injectable
 *    clock) and, when more distinct users than the cap are active,
 *    evicts the least recently updated ones, so the table stays within
 *    the cap under both an idle build-up of stale entries and a
 *    fresh-user spray. The suppression side-state (lastPublished) is
 *    trimmed alongside, so every per-user map stays within the cap; a
 *    user whose entry was evicted re-publishes as fresh on their next
 *    update (bounded staleness is the trade-off for a hard bound).
 *    Eviction is lazy (on writes), Redis-style, and each scan is
 *    O(cap) because the table is capped. evictedEntries counts both
 *    paths. Default null: v2 behavior, unbounded.
 *
 * 3. Bounded history sink with back-pressure (FR4 historical
 *    persistence, PITFALLS.md #4's async durable path): see
 *    LocationHistorySinkV3. Every accepted update is recorded;
 *    out-of-order and invalid updates never reach history.
 *
 * Implementation note: v2's store and bus fields are private, so this
 * class is standalone rather than a subclass; the v2 logic is
 * re-stated with the three additions interposed (validation and the
 * out-of-order guard are v2's, unchanged), and all wall-clock reads go
 * through the injectable clock.
 */
public class NearbyFriendsServiceV3 {

    private final PubSubBusV2 pubSubBus;
    private final ConcurrentHashMap<String, LocationUpdateV2> activeUserLocations;
    private final long throttleIntervalMillis; // 0 means no throttle (v1 behavior)
    private final LongSupplier clock;
    private final Double minPublishDistanceMiles;
    private final Integer maxActiveUsers;
    private final LocationHistorySinkV3 historySink;
    private final ConcurrentHashMap<String, LocationUpdateV2> lastPublished;
    private final Object writeLock = new Object();
    private final AtomicLong suppressedPublishes = new AtomicLong();
    private final AtomicLong evictedEntries = new AtomicLong();

    private static final double EARTH_RADIUS_MILES = 3958.8;
    private static final double MAX_DISTANCE_MILES = 5.0;
    private static final long TTL_MILLIS = 10 * 60 * 1000; // 10 minutes

    public NearbyFriendsServiceV3(PubSubBusV2 pubSubBus) {
        this(pubSubBus, 0);
    }

    public NearbyFriendsServiceV3(PubSubBusV2 pubSubBus, long throttleIntervalMillis) {
        this(pubSubBus, throttleIntervalMillis, System::currentTimeMillis, null, null, null);
    }

    public NearbyFriendsServiceV3(PubSubBusV2 pubSubBus, long throttleIntervalMillis,
                                  LongSupplier clock, Double minPublishDistanceMiles,
                                  Integer maxActiveUsers, LocationHistorySinkV3 historySink) {
        if (maxActiveUsers != null && maxActiveUsers < 1) {
            throw new IllegalArgumentException("maxActiveUsers must be at least 1");
        }
        if (minPublishDistanceMiles != null && minPublishDistanceMiles <= 0) {
            throw new IllegalArgumentException("minPublishDistanceMiles must be positive");
        }
        this.pubSubBus = pubSubBus;
        this.throttleIntervalMillis = throttleIntervalMillis;
        this.clock = clock;
        this.minPublishDistanceMiles = minPublishDistanceMiles;
        this.maxActiveUsers = maxActiveUsers;
        this.historySink = historySink;
        this.activeUserLocations = new ConcurrentHashMap<>();
        this.lastPublished = new ConcurrentHashMap<>();
    }

    /**
     * Updates location for a user and dispatches it to their channel.
     * Out-of-order updates are ignored and invalid coordinates rejected
     * (v2 hardening); sub-threshold moves are stored and persisted but
     * not fanned out (improvement #1).
     */
    public void updateLocation(String userId, double latitude, double longitude, long timestamp) {
        validateCoordinates(latitude, longitude);
        LocationUpdateV2 update = new LocationUpdateV3(userId, latitude, longitude, timestamp);
        synchronized (writeLock) {
            LocationUpdateV2 existing = activeUserLocations.get(userId);
            if (existing != null && timestamp < existing.getTimestamp()) {
                return; // delayed reconnect-storm duplicate must not regress
            }
            activeUserLocations.put(userId, update);
            evictLocked();
        }
        if (historySink != null) {
            historySink.record(update);
        }
        synchronized (writeLock) {
            LocationUpdateV2 lastPub = lastPublished.get(userId);
            if (lastPub != null && timestamp - lastPub.getTimestamp() >= TTL_MILLIS) {
                // The subscriber-side view has expired: publish as if
                // there were no prior published position.
                lastPub = null;
            }
            if (minPublishDistanceMiles != null
                    && lastPub != null
                    && calculateHaversineDistance(
                            lastPub.getLatitude(), lastPub.getLongitude(),
                            latitude, longitude) < minPublishDistanceMiles) {
                // Improvement #1: stored and persisted, just not fanned out.
                suppressedPublishes.incrementAndGet();
                return;
            }
            lastPublished.put(userId, update);
        }
        pubSubBus.publish(userId, update);
    }

    /**
     * Improvement #2: keep the active table within maxActiveUsers. Path
     * 1 removes entries older than the TTL (idle build-up); path 2
     * evicts the least recently updated entries while over the cap
     * (fresh-user spray). Caller must hold writeLock.
     */
    private void evictLocked() {
        if (maxActiveUsers == null) {
            return;
        }
        long now = clock.getAsLong();
        List<String> stale = new ArrayList<>();
        for (Map.Entry<String, LocationUpdateV2> entry : activeUserLocations.entrySet()) {
            if (entry.getValue().getTimestamp() < now - TTL_MILLIS) {
                stale.add(entry.getKey());
            }
        }
        for (String userId : stale) {
            activeUserLocations.remove(userId);
            lastPublished.remove(userId); // keep side-state bounded too
            evictedEntries.incrementAndGet();
        }
        while (activeUserLocations.size() > maxActiveUsers) {
            String oldestUserId = null;
            long oldestTimestamp = Long.MAX_VALUE;
            for (Map.Entry<String, LocationUpdateV2> entry : activeUserLocations.entrySet()) {
                if (entry.getValue().getTimestamp() < oldestTimestamp) {
                    oldestTimestamp = entry.getValue().getTimestamp();
                    oldestUserId = entry.getKey();
                }
            }
            activeUserLocations.remove(oldestUserId);
            lastPublished.remove(oldestUserId); // keep side-state bounded too
            evictedEntries.incrementAndGet();
        }
    }

    private static void validateCoordinates(double latitude, double longitude) {
        if (Double.isNaN(latitude) || Double.isNaN(longitude)) {
            throw new IllegalArgumentException("coordinates must not be NaN");
        }
        if (latitude < -90.0 || latitude > 90.0) {
            throw new IllegalArgumentException("latitude out of range: " + latitude);
        }
        if (longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("longitude out of range: " + longitude);
        }
    }

    /**
     * Subscribe to a friend's location updates. v2 semantics unchanged:
     * only fresh in-range updates are delivered, the friend's last
     * known location is delivered immediately when fresh and in range,
     * and bursts are throttled when a throttle interval is configured.
     * Returns the wrapper consumer so the client can unsubscribe later.
     */
    public Consumer<LocationUpdateV2> subscribeToFriend(String userId, String friendId, Consumer<LocationUpdateV2> clientCallback) {
        final AtomicLong lastDelivery = new AtomicLong(Long.MIN_VALUE);

        Consumer<LocationUpdateV2> handler = friendUpdate -> {
            LocationUpdateV2 userLocation = activeUserLocations.get(userId);
            if (userLocation != null) {
                long currentTime = clock.getAsLong();
                if (friendUpdate.getTimestamp() >= currentTime - TTL_MILLIS) {
                    double distance = calculateHaversineDistance(
                        userLocation.getLatitude(), userLocation.getLongitude(),
                        friendUpdate.getLatitude(), friendUpdate.getLongitude()
                    );
                    if (distance <= MAX_DISTANCE_MILES) {
                        long now = clock.getAsLong();
                        long previous = lastDelivery.get();
                        if (throttleIntervalMillis > 0
                                && previous != Long.MIN_VALUE
                                && now - previous < throttleIntervalMillis) {
                            return; // throttled burst (v2 improvement #2)
                        }
                        lastDelivery.set(now);
                        clientCallback.accept(friendUpdate);
                    }
                }
            }
        };
        pubSubBus.subscribe(friendId, handler);

        // v2 improvement #1: offline-to-online catch-up snapshot.
        LocationUpdateV2 friendLocation = activeUserLocations.get(friendId);
        LocationUpdateV2 userLocation = activeUserLocations.get(userId);
        if (friendLocation != null && userLocation != null) {
            long currentTime = clock.getAsLong();
            if (friendLocation.getTimestamp() >= currentTime - TTL_MILLIS) {
                double distance = calculateHaversineDistance(
                    userLocation.getLatitude(), userLocation.getLongitude(),
                    friendLocation.getLatitude(), friendLocation.getLongitude()
                );
                if (distance <= MAX_DISTANCE_MILES) {
                    lastDelivery.set(clock.getAsLong());
                    clientCallback.accept(friendLocation);
                }
            }
        }

        return handler;
    }

    /**
     * Unsubscribe from a friend's updates using the handler returned by subscribeToFriend.
     */
    public void unsubscribeFromFriend(String friendId, Consumer<LocationUpdateV2> handler) {
        pubSubBus.unsubscribe(friendId, handler);
    }

    /**
     * Calculates distance between two coordinates using Haversine formula in miles.
     */
    public static double calculateHaversineDistance(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        lat1 = Math.toRadians(lat1);
        lat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.sin(dLon / 2) * Math.sin(dLon / 2) * Math.cos(lat1) * Math.cos(lat2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_MILES * c;
    }

    public LocationUpdateV2 getUserLocation(String userId) {
        return activeUserLocations.get(userId);
    }

    /** Improvement #1 metric: accepted updates not fanned out. */
    public long getSuppressedPublishes() {
        return suppressedPublishes.get();
    }

    /** Improvement #2 metric: entries evicted from the bounded cache. */
    public long getEvictedEntries() {
        return evictedEntries.get();
    }

    /** Test and metrics visibility into the cache size. */
    public int activeUserCount() {
        return activeUserLocations.size();
    }

    /** Test and metrics visibility into the suppression side-state size. */
    public int lastPublishedCount() {
        return lastPublished.size();
    }
}
