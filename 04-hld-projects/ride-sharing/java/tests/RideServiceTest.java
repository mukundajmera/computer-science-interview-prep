package ridesharing.v1;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the REAL v1 core in java/v1-basic (no local fakes). */
public class RideServiceTest {

    private InMemoryRideService.DriverLocationIndex indexWithDrivers() {
        InMemoryRideService.DriverLocationIndex index = new InMemoryRideService.DriverLocationIndex();
        index.addDriver("d-near", 12.972, 77.595);   // ~0.05 km from pickup
        index.addDriver("d-mid", 12.981, 77.600);    // ~1.2 km
        index.addDriver("d-far", 13.083, 80.271);    // ~290 km (Chennai)
        return index;
    }

    private static final double LAT = 12.9716, LNG = 77.5946;  // Bengaluru pickup

    @Test
    public void testFindNearbyNearestFirstWithinRadius() {
        InMemoryRideService.DriverLocationIndex index = indexWithDrivers();
        List<DriverCandidate> nearby = index.findNearby(LAT, LNG, 5.0, 10);
        assertEquals(2, nearby.size());  // d-far is outside 5 km
        assertEquals("d-near", nearby.get(0).driverId);
        assertEquals("d-mid", nearby.get(1).driverId);
        assertTrue(nearby.get(0).etaMinutes <= nearby.get(1).etaMinutes);
        assertEquals(1, index.findNearby(LAT, LNG, 5.0, 1).size());
    }

    @Test
    public void testRequestMatchesNearestAndMarksDriverBusy() {
        InMemoryRideService.DriverLocationIndex index = indexWithDrivers();
        InMemoryRideService svc = new InMemoryRideService(index);
        Ride ride = svc.requestRide(new RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1");
        assertEquals(RideState.MATCHED, ride.state);
        assertEquals("d-near", ride.driverId);
        // d-near is busy now: the next request matches d-mid
        Ride second = svc.requestRide(new RequestRideCommand("rider2", LAT, LNG, 12.98, 77.60), "req-2");
        assertEquals("d-mid", second.driverId);
    }

    @Test
    public void testRequestIdempotentPerKey() {
        InMemoryRideService svc = new InMemoryRideService(indexWithDrivers());
        Ride first = svc.requestRide(new RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1");
        Ride replay = svc.requestRide(new RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1");
        assertEquals(first.rideId, replay.rideId);
    }

    @Test
    public void testNoDriverLeavesMatchPending() {
        InMemoryRideService svc = new InMemoryRideService(new InMemoryRideService.DriverLocationIndex());
        Ride ride = svc.requestRide(new RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1");
        assertEquals(RideState.MATCH_PENDING, ride.state);
        assertNull(ride.driverId);
    }

    @Test
    public void testFullTripStateMachine() {
        InMemoryRideService.DriverLocationIndex index = indexWithDrivers();
        InMemoryRideService svc = new InMemoryRideService(index);
        Ride ride = svc.requestRide(new RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1");

        Ride accepted = svc.acceptRide(ride.rideId, ride.driverId, "acc-1");
        assertEquals(RideState.DRIVER_EN_ROUTE, accepted.state);
        assertEquals(accepted.rideId, svc.acceptRide(ride.rideId, ride.driverId, "acc-1").rideId);  // replay

        assertEquals(RideState.IN_PROGRESS, svc.updateRideState(ride.rideId, RideState.IN_PROGRESS).state);
        assertEquals(RideState.COMPLETED, svc.updateRideState(ride.rideId, RideState.COMPLETED).state);
        // driver freed: matchable again
        assertEquals("d-near", index.findNearby(LAT, LNG, 5.0, 1).get(0).driverId);
    }

    @Test
    public void testIllegalTransitionsRejected() {
        InMemoryRideService svc = new InMemoryRideService(indexWithDrivers());
        Ride ride = svc.requestRide(new RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1");
        assertThrows(IllegalStateException.class,
                () -> svc.updateRideState(ride.rideId, RideState.IN_PROGRESS));  // not en route yet
        assertThrows(IllegalStateException.class,
                () -> svc.acceptRide(ride.rideId, "someone-else", "acc-x"));      // wrong driver
        svc.acceptRide(ride.rideId, ride.driverId, "acc-1");
        svc.updateRideState(ride.rideId, RideState.IN_PROGRESS);
        svc.updateRideState(ride.rideId, RideState.COMPLETED);
        assertThrows(IllegalStateException.class,
                () -> svc.updateRideState(ride.rideId, RideState.CANCELLED));    // terminal
    }

    @Test
    public void testCancelFreesDriver() {
        InMemoryRideService.DriverLocationIndex index = indexWithDrivers();
        InMemoryRideService svc = new InMemoryRideService(index);
        Ride ride = svc.requestRide(new RequestRideCommand("rider1", LAT, LNG, 12.98, 77.60), "req-1");
        svc.updateRideState(ride.rideId, RideState.CANCELLED);
        assertEquals(RideState.CANCELLED, svc.getRide(ride.rideId).get().state);
        Ride next = svc.requestRide(new RequestRideCommand("rider2", LAT, LNG, 12.98, 77.60), "req-2");
        assertEquals("d-near", next.driverId);  // freed driver matches again
    }
}
