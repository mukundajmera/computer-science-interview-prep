import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class GeohashUtilV3Test {

    @Test
    public void testEncodeAndDecodeConsistency() {
        double lat = 37.7749;
        double lon = -122.4194;
        int precision = 6;
        
        String geohash = GeohashUtilV3.encode(lat, lon, precision);
        double[] decoded = GeohashUtilV3.decode(geohash);
        
        // Verify that decoding the encoded string returns coordinates within the cell bounds
        double[] dims = GeohashUtilV3.getDimensions(precision);
        Assertions.assertEquals(lat, decoded[0], dims[0], "Latitude out of bounds");
        Assertions.assertEquals(lon, decoded[1], dims[1], "Longitude out of bounds");
    }

    @Test
    public void testGetNeighborsEmptyInput() {
        // Edge case: empty string should return empty list
        java.util.List<String> neighbors = GeohashUtilV3.getNeighbors("");
        Assertions.assertNotNull(neighbors);
        Assertions.assertEquals(0, neighbors.size(), "Neighbors of empty string should be empty");
    }

    @Test
    public void testHaversineDistanceZero() {
        // Normal case: distance between same point is zero
        double lat = 45.0;
        double lon = 90.0;
        double distance = GeohashUtilV3.haversineDistance(lat, lon, lat, lon);
        Assertions.assertEquals(0.0, distance, 0.0001, "Distance to self must be zero");
    }
}
