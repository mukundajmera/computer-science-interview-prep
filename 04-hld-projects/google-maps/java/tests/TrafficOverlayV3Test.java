import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TrafficOverlayV3Test {

    @Test
    public void testPenaltyIncreasesTravelTime() {
        TrafficOverlayV3 overlay = new TrafficOverlayV3();
        RoadGraphV2.Edge edge = new RoadGraphV2.Edge("e1", "n1", "n2", 1000.0, 60.0, "Main St");
        
        // 1000m at 60km/h (16.66 m/s) = 60 seconds
        double baseTime = edge.getTravelTimeSeconds();
        Assertions.assertEquals(60.0, baseTime, 0.001);
        
        overlay.setPenalty("e1", 2.0);
        double penalizedTime = overlay.travelTimeSeconds(edge);
        
        Assertions.assertEquals(120.0, penalizedTime, 0.001);
    }

    @Test
    public void testClosedEdgeReturnsInfinity() {
        TrafficOverlayV3 overlay = new TrafficOverlayV3();
        RoadGraphV2.Edge edge = new RoadGraphV2.Edge("e1", "n1", "n2", 1000.0, 60.0, "Main St");
        
        overlay.setClosed("e1", true);
        double time = overlay.travelTimeSeconds(edge);
        
        Assertions.assertEquals(Double.POSITIVE_INFINITY, time);
        
        overlay.setClosed("e1", false);
        Assertions.assertEquals(60.0, overlay.travelTimeSeconds(edge), 0.001);
    }

    @Test
    public void testInvalidPenaltyMultiplierThrowsException() {
        TrafficOverlayV3 overlay = new TrafficOverlayV3();
        
        // Penalty must be >= 1.0
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            overlay.setPenalty("e1", 0.5);
        });
    }
}
