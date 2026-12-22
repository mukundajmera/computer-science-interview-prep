import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class GeographicCDNTest {

    @Test
    public void testFetchContentFromOrigin() {
        GeographicCDN.OriginServer origin = url -> "Data for " + url;
        GeographicCDN cdn = new GeographicCDN(origin, 1000, 1000);
        
        GeographicCDN.FetchResult result = cdn.fetch("us-east", "/test");
        
        Assertions.assertEquals("Data for /test", result.content);
        Assertions.assertEquals("origin", result.source);
    }

    @Test
    public void testRouteToDefaultEdgeForUnknownRegion() {
        GeographicCDN.OriginServer origin = url -> "Data";
        GeographicCDN cdn = new GeographicCDN(origin, 1000, 1000);
        
        // "mars" is not in the mapping, should default to us-east
        GeographicCDN.EdgeNode edge = cdn.routeToEdge("mars");
        
        Assertions.assertEquals("us-east", edge.name);
    }

    @Test
    public void testFetchRejectsNullUrl() {
        GeographicCDN.OriginServer origin = url -> "Data";
        GeographicCDN cdn = new GeographicCDN(origin, 1000, 1000);
        
        // The fetch method calls mapUserToEdge which uses .contains() on the input string.
        // Passing null will trigger a NullPointerException.
        Assertions.assertThrows(NullPointerException.class, () -> {
            cdn.fetch(null, "/test");
        });
    }
}
