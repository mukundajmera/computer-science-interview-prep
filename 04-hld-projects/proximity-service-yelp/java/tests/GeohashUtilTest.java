import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class GeohashUtilTest {

    @Test
    public void testEncodeAndDecodeConsistency() {
        double lat = 37.7749;
        double lon = -122.4194;
        int precision = 6;
        
        String geohash = GeohashUtil.encode(lat, lon, precision);
        double[] decoded = GeohashUtil.decode(geohash);
        
        // Verify that decoding the encoded geohash returns coordinates within a reasonable range
        // The precision 6 geohash has a cell size of roughly 1.2km x 0.6km
        Assertions.assertEquals(lat, decoded[0], 0.01);
        Assertions.assertEquals(lon, decoded[1], 0.01);
    }

    @Test
    public void testGetNeighborsWithEmptyInput() {
        List<String> neighbors = GeohashUtil.getNeighbors("");
        Assertions.assertNotNull(neighbors);
        Assertions.assertEquals(0, neighbors.size());
    }

    @Test
    public void testHaversineDistanceZero() {
        double lat = 45.0;
        double lon = 90.0;
        double distance = GeohashUtil.haversineDistance(lat, lon, lat, lon);
        Assertions.assertEquals(0.0, distance, 0.0001);
    }
}
