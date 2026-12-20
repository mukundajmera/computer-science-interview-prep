import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LocationTest {

    @Test
    public void testDistanceCalculationNormalCase() {
        Location loc1 = new Location(0.0, 0.0);
        Location loc2 = new Location(3.0, 4.0);
        // Distance between (0,0) and (3,4) is sqrt(3^2 + 4^2) = 5.0
        double distance = loc1.distanceTo(loc2);
        Assertions.assertEquals(5.0, distance, 0.001, "Distance should be 5.0");
    }

    @Test
    public void testDistanceCalculationZeroDistance() {
        Location loc1 = new Location(10.5, -20.5, 1000L);
        Location loc2 = new Location(10.5, -20.5, 2000L);
        double distance = loc1.distanceTo(loc2);
        Assertions.assertEquals(0.0, distance, 0.0, "Distance between same coordinates should be 0.0");
    }

    @Test
    public void testLocationProperties() {
        Location loc = new Location(1.2, 3.4, 999L);
        Assertions.assertEquals(1.2, loc.getLat(), 0.001);
        Assertions.assertEquals(3.4, loc.getLon(), 0.001);
        Assertions.assertEquals(999L, loc.getTimestamp());
    }
}
