import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RoadGraphV2Test {

    @Test
    public void testAddAndRetrieveNode() {
        RoadGraphV2 graph = new RoadGraphV2();
        RoadGraphV2.Node node = new RoadGraphV2.Node("n1", 45.0, -90.0);
        graph.addNode(node);
        
        Assertions.assertEquals(node, graph.getNode("n1"));
        Assertions.assertNull(graph.getNode("nonexistent"));
    }

    @Test
    public void testClosureConfidenceThresholdBoundary() {
        // Threshold 1 means any single avoidance should trigger a closure
        RoadGraphV2 graph = new RoadGraphV2(1);
        RoadGraphV2.Edge edge = new RoadGraphV2.Edge("e1", "n1", "n2", 100.0, 50.0, "Main St");
        graph.addNode(new RoadGraphV2.Node("n1", 0, 0));
        graph.addNode(new RoadGraphV2.Node("n2", 0, 1));
        graph.addEdge(edge);

        graph.recordRerouteAvoidance("e1");
        graph.evaluateClosures();
        
        Assertions.assertTrue(graph.getEdge("e1").isBlocked());
    }

    @Test
    public void testInvalidThresholdRejection() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new RoadGraphV2(0);
        });
    }
}
