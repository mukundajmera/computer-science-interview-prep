import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Set;

public class SpatialIndexTest {

    @Test
    public void testAddAndRetrieveDriver() {
        SpatialIndex index = new SpatialIndex();
        Location loc = new Location(10.0, 20.0);
        Driver driver = new Driver("d1", loc);
        
        index.addDriver(driver);
        String geohash = index.toGeohash(loc, 5);
        Set<String> drivers = index.getDriversInGeohash(geohash);
        
        Assertions.assertEquals(1, drivers.size());
        Assertions.assertTrue(drivers.contains("d1"));
    }

    @Test
    public void testGetDriversForEmptyGeohashReturnsEmptySet() {
        SpatialIndex index = new SpatialIndex();
        Set<String> drivers = index.getDriversInGeohash("non-existent");
        
        Assertions.assertNotNull(drivers);
        Assertions.assertEquals(0, drivers.size());
    }

    @Test
    public void testRemoveDriverCleansUpGrid() {
        SpatialIndex index = new SpatialIndex();
        Location loc = new Location(1.0, 1.0);
        Driver driver = new Driver("d1", loc);
        
        index.addDriver(driver);
        index.removeDriver(driver);
        
        String geohash = index.toGeohash(loc, 5);
        Set<String> drivers = index.getDriversInGeohash(geohash);
        
        Assertions.assertEquals(0, drivers.size());
    }
}
