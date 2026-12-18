import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class DriverTest {

    @Test
    public void testDriverInitializationAndAvailability() {
        Location loc = new Location(0.0, 0.0);
        Driver driver = new Driver("D1", loc);

        Assertions.assertEquals("D1", driver.getId());
        Assertions.assertEquals(loc, driver.getLocation());
        Assertions.assertTrue(driver.isAvailable(), "Driver should be available upon initialization");
    }

    @Test
    public void testTryClaimAndReleaseFlow() {
        Driver driver = new Driver("D1", new Location(1.0, 1.0));

        boolean claimed = driver.tryClaim();
        Assertions.assertTrue(claimed, "First claim should succeed");
        Assertions.assertFalse(driver.isAvailable(), "Driver should not be available after claim");

        boolean secondClaim = driver.tryClaim();
        Assertions.assertFalse(secondClaim, "Second claim should fail while driver is busy");

        driver.release();
        Assertions.assertTrue(driver.isAvailable(), "Driver should be available after release");
        
        boolean thirdClaim = driver.tryClaim();
        Assertions.assertTrue(thirdClaim, "Claim should succeed again after release");
    }

    @Test
    public void testSetLocationUpdatesCorrectly() {
        Driver driver = new Driver("D1", new Location(0.0, 0.0));
        Location newLoc = new Location(5.0, 5.0);
        
        driver.setLocation(newLoc);
        
        Assertions.assertEquals(5.0, driver.getLocation().getLatitude());
        Assertions.assertEquals(5.0, driver.getLocation().getLongitude());
    }
}
