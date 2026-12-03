import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests for the v2-extended track of the ride sharing system.
 *
 * V2 adds strategy-based driver matching (nearest and priority),
 * strategy-based pricing (standard and surge) and a Fare value object.
 */
public class RideSharingV2Test {

    private static Driver carDriver(String id, double lat, double lon) {
        Driver driver = new Driver(id, "Driver " + id, "555-000" + id,
                new Vehicle("V" + id, VehicleType.CAR, "KA-01-" + id, "Sedan", "White"));
        driver.updateLocation(new Location(lat, lon));
        driver.setAvailable();
        return driver;
    }

    @Test
    @DisplayName("Nearest strategy picks the closest driver")
    void nearestStrategyPicksTheClosestDriver() {
        Driver near = carDriver("1", 12.9, 77.6);
        Driver far = carDriver("2", 12.91, 77.61);
        Location pickup = new Location(12.9, 77.6);

        Driver match = new NearestDriverStrategy()
                .findDriver(pickup, VehicleType.CAR, Arrays.asList(far, near));

        assertEquals("1", match.getId());
    }

    @Test
    @DisplayName("Nearest strategy skips other vehicle types")
    void nearestStrategySkipsOtherVehicleTypes() {
        Driver auto = new Driver("1", "Driver 1", "555-0001",
                new Vehicle("V1", VehicleType.AUTO, "KA-01-1", "Auto", "Yellow"));
        auto.updateLocation(new Location(12.9, 77.6));
        auto.setAvailable();
        Driver car = carDriver("2", 12.95, 77.65);

        Driver match = new NearestDriverStrategy()
                .findDriver(new Location(12.9, 77.6), VehicleType.CAR, Arrays.asList(auto, car));

        assertEquals("2", match.getId());
    }

    @Test
    @DisplayName("Nearest strategy returns null when nothing matches")
    void nearestStrategyReturnsNullWhenNothingMatches() {
        // Edge case: no driver of the requested type at all.
        Driver auto = new Driver("1", "Driver 1", "555-0001",
                new Vehicle("V1", VehicleType.AUTO, "KA-01-1", "Auto", "Yellow"));
        auto.updateLocation(new Location(12.9, 77.6));
        auto.setAvailable();

        Driver match = new NearestDriverStrategy()
                .findDriver(new Location(12.9, 77.6), VehicleType.CAR, Arrays.asList(auto));

        assertNull(match);
    }

    @Test
    @DisplayName("Nearest strategy does not check availability")
    void nearestStrategyDoesNotCheckAvailability() {
        // Pins current behaviour: the Java v2 strategy filters on vehicle type
        // only, so a BUSY driver still matches when the strategy is called
        // directly. The Python v2 strategy skips unavailable drivers instead.
        // The service is expected to pre-filter with getAvailableDrivers().
        Driver busy = carDriver("1", 12.9, 77.6);
        busy.setBusy();

        Driver match = new NearestDriverStrategy()
                .findDriver(new Location(12.9, 77.6), VehicleType.CAR, Arrays.asList(busy));

        assertEquals("1", match.getId());
    }

    @Test
    @DisplayName("Priority strategy can prefer rating over distance")
    void priorityStrategyCanPreferRatingOverDistance() {
        Driver nearLowRated = carDriver("1", 12.9, 77.6);
        nearLowRated.addRating(1); // rating 1.0, distance 0 -> score 10
        Driver farHighRated = carDriver("2", 12.91, 77.61); // rating 5.0
        // far score: 50 / (1.57 + 1) = 19.5, so the far driver wins.
        Location pickup = new Location(12.9, 77.6);

        Driver match = new PriorityDriverStrategy()
                .findDriver(pickup, VehicleType.CAR, Arrays.asList(nearLowRated, farHighRated));

        assertEquals("2", match.getId());
    }

    @Test
    @DisplayName("Priority strategy breaks rating ties by distance")
    void priorityStrategyBreaksRatingTiesByDistance() {
        // Same rating for both: the score must still prefer the nearer driver.
        // (A multiply instead of the divide would prefer the farther one.)
        Driver near = carDriver("1", 12.91, 77.61); // ~1.57 km
        Driver far = carDriver("2", 12.92, 77.62);  // ~3.1 km
        Location pickup = new Location(12.9, 77.6);

        Driver match = new PriorityDriverStrategy()
                .findDriver(pickup, VehicleType.CAR, Arrays.asList(far, near));

        assertEquals("1", match.getId());
    }

    @Test
    @DisplayName("Standard pricing scales with distance, duration and vehicle")
    void standardPricingScalesWithDistanceDurationAndVehicle() {
        StandardPricing pricing = new StandardPricing();

        Fare car = pricing.calculateFare(10.0, 20, VehicleType.CAR);
        // (5.0 + 10 * 1.0 + 20 * 0.15) * 2.0 = 36.0
        assertEquals(36.0, car.getTotal(), 0.001);

        Fare bike = pricing.calculateFare(10.0, 20, VehicleType.BIKE);
        // (5.0 + 10.0 + 3.0) * 1.0 = 18.0
        assertEquals(18.0, bike.getTotal(), 0.001);
    }

    @Test
    @DisplayName("Surge pricing multiplies the standard total")
    void surgePricingMultipliesTheStandardTotal() {
        Fare fare = new SurgePricing(1.5).calculateFare(10.0, 20, VehicleType.CAR);
        // 36.0 * 1.5 = 54.0
        assertEquals(54.0, fare.getTotal(), 0.001);

        Fare discounted = new SurgePricing(0.5).calculateFare(10.0, 20, VehicleType.CAR);
        // A multiplier below 1.0 discounts the ride: 36.0 * 0.5 = 18.0
        assertEquals(18.0, discounted.getTotal(), 0.001);
    }
}
