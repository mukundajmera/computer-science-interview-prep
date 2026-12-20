import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TripTest {

    @Test
    public void testTripInitialization() {
        Location origin = new Location(10.0, 20.0);
        Location dest = new Location(30.0, 40.0);
        Rider rider = new Rider("r1", origin);
        Trip trip = new Trip("t1", rider, origin, dest, 15.50);

        Assertions.assertEquals("t1", trip.getTripId());
        Assertions.assertEquals(TripState.REQUESTED, trip.getState());
        Assertions.assertEquals(origin, trip.getOrigin());
    }

    @Test
    public void testAssignDriverSuccess() {
        Location loc = new Location(0, 0);
        Rider rider = new Rider("r1", loc);
        Driver driver = new Driver("d1", loc);
        Trip trip = new Trip("t1", rider, loc, loc, 10.0);

        boolean assigned = trip.assignDriver(driver);

        Assertions.assertTrue(assigned);
        Assertions.assertEquals(driver, trip.getDriver());
        Assertions.assertEquals(TripState.ACCEPTED, trip.getState());
    }

    @Test
    public void testAssignDriverFailsWhenAlreadyAccepted() {
        Location loc = new Location(0, 0);
        Rider rider = new Rider("r1", loc);
        Driver driver1 = new Driver("d1", loc);
        Driver driver2 = new Driver("d2", loc);
        Trip trip = new Trip("t1", rider, loc, loc, 10.0);

        trip.assignDriver(driver1);
        boolean assignedAgain = trip.assignDriver(driver2);

        Assertions.assertFalse(assignedAgain);
        Assertions.assertEquals(driver1, trip.getDriver());
        Assertions.assertEquals(TripState.ACCEPTED, trip.getState());
    }
}
