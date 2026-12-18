import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class DriverManagerTest {

    @Test
    public void testAddAndGetDrivers() {
        DriverManager manager = new DriverManager(new NearestDriverStrategy());
        Driver d1 = new Driver("D1", new Location(0, 0));
        manager.addDriver(d1);
        
        List<Driver> drivers = manager.getDrivers();
        Assertions.assertEquals(1, drivers.size());
        Assertions.assertEquals("D1", drivers.get(0).getId());
    }

    @Test
    public void testAssignDriverReturnsNullWhenNoDriversAvailable() {
        DriverManager manager = new DriverManager(new NearestDriverStrategy());
        Restaurant restaurant = new Restaurant("R1", new Location(10, 10));
        
        // No drivers added, should return null
        Driver assigned = manager.assignDriver(restaurant);
        Assertions.assertNull(assigned);
    }

    @Test
    public void testAssignDriverSuccessfullyClaimsDriver() {
        DriverManager manager = new DriverManager(new NearestDriverStrategy());
        Driver d1 = new Driver("D1", new Location(0, 0));
        manager.addDriver(d1);
        Restaurant restaurant = new Restaurant("R1", new Location(1, 1));
        
        Driver assigned = manager.assignDriver(restaurant);
        
        Assertions.assertNotNull(assigned);
        Assertions.assertEquals("D1", assigned.getId());
        Assertions.assertFalse(assigned.isAvailable(), "Driver should be claimed");
    }
}
