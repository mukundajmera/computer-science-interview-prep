import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LocationUpdateTest {

    @Test
    public void testLocationUpdateStoresCorrectValues() {
        String userId = "user123";
        double lat = 45.0;
        double lon = -90.0;
        long timestamp = 1625097600000L;

        LocationUpdate update = new LocationUpdate(userId, lat, lon, timestamp);

        Assertions.assertEquals(userId, update.getUserId());
        Assertions.assertEquals(lat, update.getLatitude());
        Assertions.assertEquals(lon, update.getLongitude());
        Assertions.assertEquals(timestamp, update.getTimestamp());
    }

    @Test
    public void testLocationUpdateWithZeroCoordinates() {
        LocationUpdate update = new LocationUpdate("zero-user", 0.0, 0.0, 0L);

        Assertions.assertEquals(0.0, update.getLatitude());
        Assertions.assertEquals(0.0, update.getLongitude());
        Assertions.assertEquals(0L, update.getTimestamp());
    }

    @Test
    public void testLocationUpdateWithNegativeValues() {
        LocationUpdate update = new LocationUpdate("neg-user", -90.0, -180.0, -1000L);

        Assertions.assertEquals(-90.0, update.getLatitude());
        Assertions.assertEquals(-180.0, update.getLongitude());
        Assertions.assertEquals(-1000L, update.getTimestamp());
    }
}
