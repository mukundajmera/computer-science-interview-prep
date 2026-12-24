import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class MapMatcherV3Test {

    @Test
    public void testMatchNormalCase() {
        RoadGraphV2 graph = new RoadGraphV2();
        graph.addNode(new RoadGraphV2.Node("n1", 0.0, 0.0));
        graph.addNode(new RoadGraphV2.Node("n2", 0.0, 0.01));
        RoadGraphV2.Edge edge = new RoadGraphV2.Edge("e1", "n1", "n2", 1000.0, 60.0, "Main St");
        graph.addEdge(edge);

        List<RoadGraphV2.Edge> edges = new ArrayList<>();
        edges.add(edge);

        MapMatcherV3 matcher = new MapMatcherV3(graph, edges, 50.0, 5.0);
        List<double[]> samples = new ArrayList<>();
        samples.add(new double[]{0.0, 0.005});

        List<MapMatcherV3.MatchedPoint> results = matcher.match(samples);
        Assertions.assertEquals(1, results.size());
        Assertions.assertNotNull(results.get(0));
        Assertions.assertEquals("e1", results.get(0).edge.id);
    }

    @Test
    public void testMatchEdgeCaseEmptySamples() {
        RoadGraphV2 graph = new RoadGraphV2();
        List<RoadGraphV2.Edge> edges = new ArrayList<>();
        MapMatcherV3 matcher = new MapMatcherV3(graph, edges, 10.0, 0.0);
        
        List<double[]> samples = new ArrayList<>();
        List<MapMatcherV3.MatchedPoint> results = matcher.match(samples);
        
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testConstructorRejectsInvalidRadius() {
        RoadGraphV2 graph = new RoadGraphV2();
        List<RoadGraphV2.Edge> edges = new ArrayList<>();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new MapMatcherV3(graph, edges, 0.0, 5.0);
        });
    }
}
