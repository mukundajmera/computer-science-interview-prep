import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LocationUpdateV2Test {

    @Test
    public void testLocationUpdateFieldsAreCorrectlyStored() {
        String userId = "user123";
        double lat = 45.0;
        double lon = -90.0;
        long ts = 1000L;

        LocationUpdateV2 update = new LocationUpdateV2(userId, lat, lon, ts);

        Assertions.assertEquals(userId, update.getUserId());
        Assertions.assertEquals(lat, update.getLatitude());
        Assertions.assertEquals(lon, update.getLongitude());
        Assertions.assertEquals(ts, update.getTimestamp());
    }

    @Test
    public void testLocationUpdateHandlesBoundaryCoordinates() {
        // Testing extreme valid boundaries
        LocationUpdateV2 update = new LocationUpdateV2("user1", 90.0, 180.0, 500L);
        
        Assertions.assertEquals(90.0, update.getLatitude());
        Assertions.assertEquals(180.0, update.getLongitude());
    }

    @Test
    public void testLocationUpdateDoesNotHaveValidationLogic() {
        // The class is a simple POJO data holder, it does not perform validation itself.
        // This test confirms that it accepts values that would be invalid in the Service layer.
        LocationUpdateV2 update = new LocationUpdateV2("user1", 999.0, 999.0, 0L);
        
        Assertions.assertEquals(999.0, update.getLatitude());
        Assertions.assertEquals(999.0, update.getLongitude());
    }
}
