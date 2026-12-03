import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests for the v3-optimized track of the ride sharing system.
 *
 * V3 adds a driver filter pipeline, geospatial dynamic surge pricing,
 * shared pool pricing, corridor matching for pooled rides and a
 * thread-safe service with sequential trip ids.
 */
public class RideSharingV3Test {

    private static Driver carDriver(String id, double lat, double lon) {
        Driver driver = new Driver(id, "Driver " + id, "555-000" + id,
                new Vehicle("V" + id, VehicleType.CAR, "KA-01-" + id, "Sedan", "White"));
        driver.updateLocation(new Location(lat, lon));
        driver.setAvailable();
        return driver;
    }

    @Test
    @DisplayName("Min-rating filter excludes low-rated drivers")
    void minRatingFilterExcludesLowRatedDrivers() {
        Driver low = carDriver("1", 12.9, 77.6);
        low.addRating(2); // rating 2.0, below the threshold
        Driver boundary = carDriver("2", 12.91, 77.61);
        boundary.addRating(4); // rating exactly 4.0, the threshold passes (>=)
        Driver high = carDriver("3", 12.95, 77.65);
        high.addRating(5); // rating 5.0

        List<DriverFilter> filters = Collections.singletonList(new MinRatingDriverFilter(4.0));
        Driver match = new NearestDriverStrategy()
                .findDriver(new Location(12.9, 77.6), VehicleType.CAR, Arrays.asList(low, boundary, high), filters);

        // The nearest driver fails the filter; the boundary driver passes it.
        assertEquals("2", match.getId());
    }

    @Test
    @DisplayName("Vehicle-type filter excludes the wrong type")
    void vehicleTypeFilterExcludesTheWrongType() {
        Driver auto = new Driver("1", "Driver 1", "555-0001",
                new Vehicle("V1", VehicleType.AUTO, "KA-01-1", "Auto", "Yellow"));
        auto.updateLocation(new Location(12.9, 77.6));
        auto.setAvailable();

        // Edge/failure case: the driver matches the requested type but the
        // filter requires a CAR, so nobody is left.
        List<DriverFilter> filters = Collections.singletonList(new VehicleTypeDriverFilter(VehicleType.CAR));
        Driver match = new NearestDriverStrategy()
                .findDriver(new Location(12.9, 77.6), VehicleType.AUTO, Arrays.asList(auto), filters);

        assertNull(match);
    }

    @Test
    @DisplayName("Geospatial surge follows the demand/supply ratio")
    void geospatialSurgeFollowsTheDemandSupplyRatio() {
        // ratio 1.0 or less -> no surge
        assertEquals(1.0, new GeospatialDynamicSurgePricing(5, 5).computeMultiplier(), 0.001);
        // ratio 3.0 -> 1.0 + (3.0 - 1.0) * 0.5 = 2.0
        assertEquals(2.0, new GeospatialDynamicSurgePricing(15, 5).computeMultiplier(), 0.001);
        // ratio 10.0 -> 5.5, capped at 3.5
        assertEquals(3.5, new GeospatialDynamicSurgePricing(50, 5).computeMultiplier(), 0.001);
    }

    @Test
    @DisplayName("Geospatial surge with zero supply uses the maximum")
    void geospatialSurgeWithZeroSupplyUsesTheMaximum() {
        // Edge case: no available supply at all -> straight to the cap.
        assertEquals(3.5, new GeospatialDynamicSurgePricing(1, 0).computeMultiplier(), 0.001);
    }

    @Test
    @DisplayName("Shared pool pricing discounts 25 percent")
    void sharedPoolPricingDiscounts25Percent() {
        Fare fare = new SharedPoolPricingStrategy().calculateFare(10.0, 20, VehicleType.CAR);
        // subtotal (5.0 + 10.0 + 3.0) * 2.0 = 36.0; discount 9.0; total 27.0
        assertEquals(9.0, fare.getDiscount(), 0.001);
        assertEquals(27.0, fare.getTotal(), 0.001);
        assertEquals(1.0, fare.getSurgeMultiplier(), 0.001);
    }

    @Test
    @DisplayName("Pool matcher accepts a corridor within the detour limit")
    void poolMatcherAcceptsACorridorWithinTheDetourLimit() {
        // Both riders travel the same straight road: P1 -> P2 -> D1 -> D2.
        Location p1 = new Location(0.0, 0.0);
        Location d1 = new Location(0.1, 0.0);
        Location p2 = new Location(0.01, 0.0);
        Location d2 = new Location(0.11, 0.0);
        // detour for rider 1: (12.21 - 11.1) / 11.1 = 0.1, under the 0.35 cap.
        assertTrue(UberPoolRouteMatcher.isMatchable(p1, d1, p2, d2));
    }

    @Test
    @DisplayName("Pool matcher rejects a corridor beyond the detour limit")
    void poolMatcherRejectsACorridorBeyondTheDetourLimit() {
        // Failure case: the second rider's pickup is far off the corridor.
        Location p1 = new Location(0.0, 0.0);
        Location d1 = new Location(0.1, 0.0);
        Location p2 = new Location(0.1, 0.1);
        Location d2 = new Location(0.11, 0.1);
        // detour for rider 1: (37.95 - 11.1) / 11.1 = 2.42, over the 0.35 cap.
        assertFalse(UberPoolRouteMatcher.isMatchable(p1, d1, p2, d2));
    }

    @Test
    @DisplayName("Pooled ride pairs both riders into POOL trips")
    void pooledRidePairsBothRidersIntoPoolTrips() {
        RideSharingService service = new RideSharingService();
        Rider r1 = service.registerRider("Alice", "1", "alice@example.com");
        Rider r2 = service.registerRider("Bob", "2", "bob@example.com");
        Driver driver = service.registerDriver("Carol", "3",
                new Vehicle("V1", VehicleType.CAR, "KA-01-1", "Sedan", "White"));
        driver.updateLocation(new Location(0.0, 0.0));
        driver.setAvailable();

        List<Trip> pooled = service.requestPooledRide(r1, new Location(0.0, 0.0), new Location(0.1, 0.0),
                r2, new Location(0.01, 0.0), new Location(0.11, 0.0), VehicleType.CAR);

        assertEquals(2, pooled.size());
        assertEquals(RideMode.POOL, pooled.get(0).getMode());
        assertEquals(RideMode.POOL, pooled.get(1).getMode());
    }

    @Test
    @DisplayName("Requested trips get sequential unique ids")
    void requestedTripsGetSequentialUniqueIds() {
        RideSharingService service = new RideSharingService();
        Rider rider = service.registerRider("Alice", "1", "alice@example.com");

        // No drivers registered: both trips stay REQUESTED with distinct ids.
        Trip t1 = service.requestRide(rider, new Location(0.0, 0.0), new Location(1.0, 1.0), VehicleType.CAR);
        Trip t2 = service.requestRide(rider, new Location(0.0, 0.0), new Location(1.0, 1.0), VehicleType.CAR);

        assertEquals("T1", t1.getId());
        assertEquals("T2", t2.getId());
        assertEquals(TripStatus.REQUESTED, t1.getStatus());
        assertEquals(TripStatus.REQUESTED, t2.getStatus());
    }
}
