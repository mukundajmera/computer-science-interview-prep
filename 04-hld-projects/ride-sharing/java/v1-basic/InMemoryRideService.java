package ridesharing.v1;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory v1 core for ride sharing: rider requests, nearest-driver
 * matching with a simple distance scan, and the trip state machine.
 * Same semantics as the Python v1.
 *
 * - requestRide is idempotent per idempotency key; it matches the nearest
 *   available driver within the search radius (MATCHED) or leaves the
 *   ride MATCH_PENDING when nobody is close enough.
 * - acceptRide confirms the matched driver and starts DRIVER_EN_ROUTE.
 * - updateRideState enforces legal transitions; completing or cancelling
 *   a ride frees its driver.
 */
public final class InMemoryRideService implements RideService {

    /** Simple distance-scan location index over registered drivers. */
    public static final class DriverLocationIndex implements LocationIndex {
        static final class DriverRecord {
            final String driverId;
            double lat;
            double lng;
            boolean available = true;

            DriverRecord(String driverId, double lat, double lng) {
                this.driverId = driverId;
                this.lat = lat;
                this.lng = lng;
            }
        }

        private final Map<String, DriverRecord> drivers = new HashMap<>();

        public synchronized void addDriver(String driverId, double lat, double lng) {
            drivers.put(driverId, new DriverRecord(driverId, lat, lng));
        }

        public synchronized void updateLocation(String driverId, double lat, double lng) {
            DriverRecord d = drivers.get(driverId);
            if (d != null) { d.lat = lat; d.lng = lng; }
        }

        synchronized void setAvailable(String driverId, boolean available) {
            DriverRecord d = drivers.get(driverId);
            if (d != null) d.available = available;
        }

        static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
            double r = 6371.0;
            double dLat = Math.toRadians(lat2 - lat1);
            double dLng = Math.toRadians(lng2 - lng1);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                    + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                    * Math.sin(dLng / 2) * Math.sin(dLng / 2);
            return 2 * r * Math.asin(Math.sqrt(a));
        }

        /** ETA in minutes at an assumed 30 km/h, minimum 1. */
        static double etaMinutes(double distanceKm) {
            return Math.max(1, Math.round(distanceKm / 30.0 * 60.0));
        }

        /** Available drivers within radiusKm, nearest first, capped at limit. */
        @Override
        public synchronized List<DriverCandidate> findNearby(double lat, double lng,
                                                             double radiusKm, int limit) {
            List<DriverCandidate> out = new ArrayList<>();
            for (DriverRecord d : drivers.values()) {
                double dist = distanceKm(lat, lng, d.lat, d.lng);
                if (d.available && dist <= radiusKm) {
                    out.add(new DriverCandidate(d.driverId, etaMinutes(dist)));
                }
            }
            out.sort(Comparator.comparingDouble((DriverCandidate c) -> c.etaMinutes)
                    .thenComparing(c -> c.driverId));
            return out.size() > Math.max(limit, 0) ? new ArrayList<>(out.subList(0, limit)) : out;
        }
    }

    private static final double MATCH_RADIUS_KM = 5.0;

    private final DriverLocationIndex locationIndex;
    private final Map<String, Ride> rides = new HashMap<>();
    private final Map<String, String> requestByIdempotencyKey = new HashMap<>();
    private final Map<String, String> acceptByIdempotencyKey = new HashMap<>();

    public InMemoryRideService(DriverLocationIndex locationIndex) {
        this.locationIndex = locationIndex;
    }

    @Override
    public synchronized Ride requestRide(RequestRideCommand command, String idempotencyKey) {
        String prior = requestByIdempotencyKey.get(idempotencyKey);
        if (prior != null) return rides.get(prior);

        List<DriverCandidate> nearby = locationIndex.findNearby(
                command.pickupLat, command.pickupLng, MATCH_RADIUS_KM, 1);
        Ride ride;
        if (nearby.isEmpty()) {
            ride = new Ride(UUID.randomUUID().toString(), command.riderId, null,
                    RideState.MATCH_PENDING);
        } else {
            DriverCandidate driver = nearby.get(0);
            ride = new Ride(UUID.randomUUID().toString(), command.riderId, driver.driverId,
                    RideState.MATCHED);
            locationIndex.setAvailable(driver.driverId, false);
        }
        rides.put(ride.rideId, ride);
        requestByIdempotencyKey.put(idempotencyKey, ride.rideId);
        return ride;
    }

    @Override
    public synchronized Ride acceptRide(String rideId, String driverId, String idempotencyKey) {
        String prior = acceptByIdempotencyKey.get(idempotencyKey);
        if (prior != null) return rides.get(prior);
        Ride ride = rides.get(rideId);
        if (ride == null) throw new IllegalArgumentException("unknown ride: " + rideId);
        if (ride.state != RideState.MATCHED || !driverId.equals(ride.driverId)) {
            throw new IllegalStateException(
                    "ride " + rideId + " is not MATCHED to driver " + driverId);
        }
        Ride updated = new Ride(ride.rideId, ride.riderId, ride.driverId, RideState.DRIVER_EN_ROUTE);
        rides.put(rideId, updated);
        acceptByIdempotencyKey.put(idempotencyKey, rideId);
        return updated;
    }

    /** Legal transitions: DRIVER_EN_ROUTE -> IN_PROGRESS -> COMPLETED; anything active -> CANCELLED. */
    @Override
    public synchronized Ride updateRideState(String rideId, RideState nextState) {
        Ride ride = rides.get(rideId);
        if (ride == null) throw new IllegalArgumentException("unknown ride: " + rideId);
        boolean legal;
        switch (nextState) {
            case IN_PROGRESS:
                legal = ride.state == RideState.DRIVER_EN_ROUTE;
                break;
            case COMPLETED:
                legal = ride.state == RideState.IN_PROGRESS;
                break;
            case CANCELLED:
                legal = ride.state != RideState.COMPLETED && ride.state != RideState.CANCELLED;
                break;
            default:
                legal = false;
        }
        if (!legal) {
            throw new IllegalStateException("illegal transition " + ride.state + " -> " + nextState);
        }
        Ride updated = new Ride(ride.rideId, ride.riderId, ride.driverId, nextState);
        rides.put(rideId, updated);
        if ((nextState == RideState.COMPLETED || nextState == RideState.CANCELLED)
                && ride.driverId != null) {
            locationIndex.setAvailable(ride.driverId, true);  // driver is free again
        }
        return updated;
    }

    @Override
    public synchronized Optional<Ride> getRide(String rideId) {
        return Optional.ofNullable(rides.get(rideId));
    }
}
