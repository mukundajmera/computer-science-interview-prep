import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.*;

public class BatchAuctionMatcherTest {

    @Test
    public void testMatchNormalCase() {
        Location loc1 = new Location(0.0, 0.0);
        Location loc2 = new Location(10.0, 10.0);
        
        Driver d1 = new Driver("d1", loc1);
        Driver d2 = new Driver("d2", loc2);
        
        Rider r1 = new Rider("r1", new Location(0.1, 0.1));
        Rider r2 = new Rider("r2", new Location(10.1, 10.1));
        
        Trip t1 = new Trip("t1", r1, r1.getLocation(), new Location(1, 1), 10.0);
        Trip t2 = new Trip("t2", r2, r2.getLocation(), new Location(11, 11), 10.0);
        
        List<Driver> drivers = Arrays.asList(d1, d2);
        List<Trip> trips = Arrays.asList(t1, t2);
        
        Map<Trip, Driver> matches = BatchAuctionMatcher.match(drivers, trips);
        
        Assertions.assertEquals(2, matches.size());
        Assertions.assertTrue(matches.containsKey(t1));
        Assertions.assertTrue(matches.containsKey(t2));
    }

    @Test
    public void testMatchEmptyInputReturnsEmptyMap() {
        List<Driver> drivers = new ArrayList<>();
        List<Trip> trips = new ArrayList<>();
        
        Map<Trip, Driver> matches = BatchAuctionMatcher.match(drivers, trips);
        
        Assertions.assertTrue(matches.isEmpty());
    }

    @Test
    public void testMatchWithMoreTripsThanDrivers() {
        Driver d1 = new Driver("d1", new Location(0, 0));
        Rider r1 = new Rider("r1", new Location(1, 1));
        Rider r2 = new Rider("r2", new Location(2, 2));
        
        Trip t1 = new Trip("t1", r1, r1.getLocation(), new Location(5, 5), 10.0);
        Trip t2 = new Trip("t2", r2, r2.getLocation(), new Location(6, 6), 10.0);
        
        List<Driver> drivers = Collections.singletonList(d1);
        List<Trip> trips = Arrays.asList(t1, t2);
        
        Map<Trip, Driver> matches = BatchAuctionMatcher.match(drivers, trips);
        
        // Should only match one trip
        Assertions.assertEquals(1, matches.size());
    }
}
