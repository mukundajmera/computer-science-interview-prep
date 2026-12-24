import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RouteOptimizerV2Test {

    @Test
    public void testFindShortestPathNormalCase() {
        RoadGraphV2 graph = new RoadGraphV2();
        graph.addNode(new RoadGraphV2.Node("A", 0.0, 0.0));
        graph.addNode(new RoadGraphV2.Node("B", 0.0, 0.1));
        graph.addEdge(new RoadGraphV2.Edge("E1", "A", "B", 1000.0, 60.0, "Main St"));
        
        RouteOptimizerV2 optimizer = new RouteOptimizerV2(graph);
        RouteOptimizerV2.RouteResult result = optimizer.findShortestPath("A", "B");
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals(1, result.pathEdges.size());
        Assertions.assertEquals(60.0, result.totalTimeSeconds, 0.001);
    }

    @Test
    public void testFindShortestPathEdgeCaseMissingNodes() {
        RoadGraphV2 graph = new RoadGraphV2();
        RouteOptimizerV2 optimizer = new RouteOptimizerV2(graph);
        
        // Searching for nodes that do not exist in the graph
        RouteOptimizerV2.RouteResult result = optimizer.findShortestPath("NonExistent", "AlsoNonExistent");
        
        Assertions.assertNull(result);
    }

    @Test
    public void testFindShortestPathRejectionOnBlockedEdge() {
        RoadGraphV2 graph = new RoadGraphV2();
        graph.addNode(new RoadGraphV2.Node("A", 0.0, 0.0));
        graph.addNode(new RoadGraphV2.Node("B", 0.0, 0.1));
        RoadGraphV2.Edge edge = new RoadGraphV2.Edge("E1", "A", "B", 1000.0, 60.0, "Main St");
        graph.addEdge(edge);
        
        // Block the only path
        graph.setRoadBlocked("E1", true);
        
        RouteOptimizerV2 optimizer = new RouteOptimizerV2(graph);
        RouteOptimizerV2.RouteResult result = optimizer.findShortestPath("A", "B");
        
        Assertions.assertNull(result);
    }
}
