import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class GeohashUtilV2Test {

    @Test
    public void testEncodeAndDecodeConsistency() {
        double lat = 37.7749;
        double lon = -122.4194;
        int precision = 6;
        
        String geohash = GeohashUtilV2.encode(lat, lon, precision);
        double[] decoded = GeohashUtilV2.decode(geohash);
        
        // Verify that decoding the encoded string returns coordinates close to original
        // Precision 6 is roughly 1.2km, so we expect reasonable proximity
        Assertions.assertEquals(37.7, decoded[0], 0.1);
        Assertions.assertEquals(-122.4, decoded[1], 0.1);
    }

    @Test
    public void testGetNeighborsWithEmptyInput() {
        List<String> neighbors = GeohashUtilV2.getNeighbors("");
        Assertions.assertNotNull(neighbors);
        Assertions.assertEquals(0, neighbors.size());
    }

    @Test
    public void testHaversineDistanceZero() {
        double lat = 45.0;
        double lon = 90.0;
        double distance = GeohashUtilV2.haversineDistance(lat, lon, lat, lon);
        Assertions.assertEquals(0.0, distance, 0.001);
    }
}
