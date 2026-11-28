import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public class GoogleMapsServiceV3Test {

    private RoadGraphV2 graph;
    private List<RoadGraphV2.Edge> allEdges;
    private GoogleMapsServiceV3 service;

    private RoadGraphV2.Edge addEdge(String id, String from, String to, double dist, double speed, String street) {
        RoadGraphV2.Edge edge = new RoadGraphV2.Edge(id, from, to, dist, speed, street);
        graph.addEdge(edge);
        allEdges.add(edge);
        return edge;
    }

    @BeforeEach
    public void setup() {
        // The same A-F grid as the v1/v2 suites.
        graph = new RoadGraphV2();
        allEdges = new ArrayList<>();
        graph.addNode(new RoadGraphV2.Node("A", 37.7749, -122.4194));
        graph.addNode(new RoadGraphV2.Node("B", 37.7750, -122.4180));
        graph.addNode(new RoadGraphV2.Node("C", 37.7751, -122.4160));
        graph.addNode(new RoadGraphV2.Node("D", 37.7740, -122.4194));
        graph.addNode(new RoadGraphV2.Node("E", 37.7740, -122.4180));
        graph.addNode(new RoadGraphV2.Node("F", 37.7740, -122.4160));
        addEdge("e1", "A", "B", 150, 50, "Main St");
        addEdge("e2", "B", "C", 200, 50, "Main St");
        addEdge("e3", "A", "D", 100, 40, "1st Ave");
        addEdge("e4", "B", "E", 100, 40, "2nd Ave");
        addEdge("e5", "C", "F", 100, 40, "3rd Ave");
        addEdge("e6", "D", "E", 150, 50, "South St");
        addEdge("e7", "E", "F", 200, 50, "South St");
        service = new GoogleMapsServiceV3(graph, allEdges, Arrays.asList("A", "C", "D", "F"));
    }

    private static double freeFlow(RoadGraphV2.Edge edge) {
        return edge.baseDistanceMeters / (edge.baseSpeedLimitKmph * 1000.0 / 3600.0);
    }

    /** P -> Q -> R in 20s is the winner; P -> S -> R in 24s is the detour. */
    private static class DetourGraph {
        RoadGraphV2 graph = new RoadGraphV2();
        List<RoadGraphV2.Edge> edges = new ArrayList<>();
        GoogleMapsServiceV3 service;

        DetourGraph() {
            graph.addNode(new RoadGraphV2.Node("P", 37.7749, -122.4194));
            graph.addNode(new RoadGraphV2.Node("Q", 37.7750, -122.4180));
            graph.addNode(new RoadGraphV2.Node("R", 37.7751, -122.4160));
            graph.addNode(new RoadGraphV2.Node("S", 37.7740, -122.4175));
            add("p1", "P", "Q", 100, 36, "Fast Rd");
            add("p2", "Q", "R", 100, 36, "Fast Rd");
            add("p3", "P", "S", 120, 36, "Slow Rd");
            add("p4", "S", "R", 120, 36, "Slow Rd");
            service = new GoogleMapsServiceV3(graph, edges, Arrays.asList("P", "R"));
        }

        private void add(String id, String from, String to, double dist, double speed, String street) {
            RoadGraphV2.Edge edge = new RoadGraphV2.Edge(id, from, to, dist, speed, street);
            graph.addEdge(edge);
            edges.add(edge);
        }

        List<String> edgeIds(RouteOptimizerV2.RouteResult result) {
            List<String> ids = new ArrayList<>();
            for (RoadGraphV2.Edge edge : result.pathEdges) {
                ids.add(edge.id);
            }
            return ids;
        }
    }

    // --- Item 1: landmark-accelerated routing ---

    @Test
    public void testLandmarkRouteMatchesV2OptimalCostOnEveryPair() {
        GoogleMapsServiceV2 v2 = new GoogleMapsServiceV2(graph);
        String[] ids = {"A", "B", "C", "D", "E", "F"};
        for (String start : ids) {
            for (String end : ids) {
                if (start.equals(end)) {
                    continue;
                }
                RouteOptimizerV2.RouteResult r3 = service.calculateRoute(start, end);
                RouteOptimizerV2.RouteResult r2 = v2.calculateRoute(start, end);
                assertEquals(r2 == null, r3 == null, start + "->" + end);
                if (r3 != null) {
                    assertEquals(r2.totalTimeSeconds, r3.totalTimeSeconds, 0.001, start + "->" + end);
                    assertEquals(start, r3.pathNodes.get(0).id);
                    assertEquals(end, r3.pathNodes.get(r3.pathNodes.size() - 1).id);
                }
            }
        }
    }

    @Test
    public void testLandmarkRouteExpandsFewerNodesThanDijkstra() {
        // S -> A -> B -> T plus a longer reconverging chain
        // S -> X -> Y -> Z -> T, all 10s free-flow. Landmarks at S and T
        // make the heuristic exact, so the long chain is never settled.
        RoadGraphV2 g = new RoadGraphV2();
        List<RoadGraphV2.Edge> edges = new ArrayList<>();
        for (String nid : new String[]{"S", "A", "B", "T", "X", "Y", "Z"}) {
            g.addNode(new RoadGraphV2.Node(nid, 0.0, 0.0));
        }
        String[][] specs = {{"sa", "S", "A"}, {"ab", "A", "B"}, {"bt", "B", "T"},
                {"sx", "S", "X"}, {"xy", "X", "Y"}, {"yz", "Y", "Z"}, {"zt", "Z", "T"}};
        for (String[] spec : specs) {
            RoadGraphV2.Edge edge = new RoadGraphV2.Edge(spec[0], spec[1], spec[2], 100, 36, "W");
            g.addEdge(edge);
            edges.add(edge);
        }
        LandmarkRouterV3 router = new LandmarkRouterV3(g, edges, Arrays.asList("S", "T"), new TrafficOverlayV3());
        RouteOptimizerV2.RouteResult result = router.findShortestPath("S", "T");
        assertNotNull(result);
        List<String> path = new ArrayList<>();
        for (RoadGraphV2.Node node : result.pathNodes) {
            path.add(node.id);
        }
        assertEquals(Arrays.asList("S", "A", "B", "T"), path);
        assertEquals(30.0, result.totalTimeSeconds, 0.001);
        assertEquals(4, router.getExpansions()); // S, A, B, T only

        // Reference Dijkstra over the same graph settles the long chain too.
        Map<String, Double> dist = new HashMap<>();
        dist.put("S", 0.0);
        Set<String> closed = new HashSet<>();
        PriorityQueue<Map.Entry<Double, String>> queue = new PriorityQueue<>(Map.Entry.comparingByKey());
        queue.offer(new java.util.AbstractMap.SimpleEntry<>(0.0, "S"));
        int dijkstraExpansions = 0;
        while (!queue.isEmpty()) {
            Map.Entry<Double, String> entry = queue.poll();
            if (!closed.add(entry.getValue())) {
                continue;
            }
            dijkstraExpansions++;
            if (entry.getValue().equals("T")) {
                break;
            }
            for (RoadGraphV2.Edge edge : g.getOutgoingEdges(entry.getValue())) {
                double newCost = entry.getKey() + edge.getTravelTimeSeconds();
                if (newCost < dist.getOrDefault(edge.targetId, Double.POSITIVE_INFINITY)) {
                    dist.put(edge.targetId, newCost);
                    queue.offer(new java.util.AbstractMap.SimpleEntry<>(newCost, edge.targetId));
                }
            }
        }
        assertTrue(dijkstraExpansions > router.getExpansions());
    }

    @Test
    public void testLandmarkRouteUnknownNodeReturnsNull() {
        assertNull(service.calculateRoute("A", "NOWHERE"));
        assertNull(service.calculateRoute("NOWHERE", "A"));
    }

    // --- Item 2: CRP-style dynamic overlay ---

    @Test
    public void testOverlayClosureReroutesWithoutMutatingGraph() {
        DetourGraph d = new DetourGraph();
        assertEquals(Arrays.asList("p1", "p2"), d.edgeIds(d.service.calculateRoute("P", "R")));
        assertEquals(20.0, d.service.calculateRoute("P", "R").totalTimeSeconds, 0.001);

        d.service.getOverlay().setClosed("p2", true);
        RouteOptimizerV2.RouteResult rerouted = d.service.calculateRoute("P", "R");
        assertEquals(Arrays.asList("p3", "p4"), d.edgeIds(rerouted));
        assertEquals(24.0, rerouted.totalTimeSeconds, 0.001);
        // The base graph was never touched.
        assertFalse(d.graph.getEdge("p2").isBlocked());

        d.service.getOverlay().clear();
        assertEquals(Arrays.asList("p1", "p2"), d.edgeIds(d.service.calculateRoute("P", "R")));
    }

    @Test
    public void testOverlayPenaltyBeyondDetourCostReroutes() {
        DetourGraph d = new DetourGraph();
        d.service.getOverlay().setPenalty("p2", 3.0); // P->Q->R now costs 40s
        RouteOptimizerV2.RouteResult rerouted = d.service.calculateRoute("P", "R");
        assertEquals(Arrays.asList("p3", "p4"), d.edgeIds(rerouted));
        assertEquals(24.0, rerouted.totalTimeSeconds, 0.001);
    }

    @Test
    public void testOverlayPenaltySlowsEdgeByExactFactor() {
        RouteOptimizerV2.RouteResult base = service.calculateRoute("A", "C");
        double expectedBase = freeFlow(graph.getEdge("e1")) + freeFlow(graph.getEdge("e2"));
        assertEquals(expectedBase, base.totalTimeSeconds, 0.001);

        service.getOverlay().setPenalty("e2", 3.0);
        RouteOptimizerV2.RouteResult penalized = service.calculateRoute("A", "C");
        double expected = freeFlow(graph.getEdge("e1")) + 3.0 * freeFlow(graph.getEdge("e2"));
        assertEquals(expected, penalized.totalTimeSeconds, 0.001);
        // The edge's stored free-flow values are unchanged.
        assertEquals(200, graph.getEdge("e2").baseDistanceMeters);
    }

    @Test
    public void testOverlayPenaltyMustNotSpeedUp() {
        // Faster-than-free-flow would break the landmark lower bound's
        // admissibility, so the overlay rejects it.
        assertThrows(IllegalArgumentException.class, () -> service.getOverlay().setPenalty("e2", 0.5));
    }

    @Test
    public void testRecalculateOnBlockageUsesPerQueryExclusion() {
        DetourGraph d = new DetourGraph();
        RouteOptimizerV2.RouteResult result = d.service.recalculateRouteOnBlockage("P", "R", "p2");
        assertEquals(Arrays.asList("p3", "p4"), d.edgeIds(result));
        assertFalse(d.graph.getEdge("p2").isBlocked());
        // Neither the graph nor the shared overlay was touched, before or after.
        assertEquals(freeFlow(d.graph.getEdge("p2")), d.service.getOverlay().travelTimeSeconds(d.graph.getEdge("p2")));
        assertEquals(Arrays.asList("p1", "p2"), d.edgeIds(d.service.calculateRoute("P", "R")));
    }

    @Test
    public void testRecalculatePreservesPreExistingOverlayClosure() {
        // Review round 2 (B finding 1): a closure the operator already set
        // in the overlay must survive an unrelated recalculate call - the
        // old implementation reopened it in its finally block.
        DetourGraph d = new DetourGraph();
        d.service.getOverlay().setClosed("p3", true); // the detour is already closed
        assertTrue(Double.isInfinite(d.service.getOverlay().travelTimeSeconds(d.graph.getEdge("p3"))));
        RouteOptimizerV2.RouteResult result = d.service.recalculateRouteOnBlockage("P", "R", "p2");
        assertNull(result); // both paths closed -> genuinely unreachable
        // p3 is still closed in the overlay afterwards.
        assertTrue(Double.isInfinite(d.service.getOverlay().travelTimeSeconds(d.graph.getEdge("p3"))));

        // B's exact probe: the pre-existing closure is on the SAME edge
        // the recalc is asked to avoid; it must stay closed afterwards.
        DetourGraph d2 = new DetourGraph();
        d2.service.getOverlay().setClosed("p2", true);
        d2.service.recalculateRouteOnBlockage("P", "R", "p2");
        assertTrue(Double.isInfinite(d2.service.getOverlay().travelTimeSeconds(d2.graph.getEdge("p2"))));
    }

    @Test
    public void testRecalculateDoesNotMutateOverlayForOtherQueries() {
        // The recalc's exclusion is per-query: a concurrent plain
        // calculateRoute must NOT see the transient blockage.
        DetourGraph d = new DetourGraph();
        d.service.recalculateRouteOnBlockage("P", "R", "p2");
        assertEquals(Arrays.asList("p1", "p2"), d.edgeIds(d.service.calculateRoute("P", "R")));
    }

    @Test
    public void testGraphBlockedEdgeStillExcluded() {
        // v2 semantics preserved through the overlay: an edge blocked on
        // the graph itself reports infinite live time.
        DetourGraph d = new DetourGraph();
        d.graph.setRoadBlocked("p2", true);
        try {
            assertTrue(Double.isInfinite(d.service.getOverlay().travelTimeSeconds(d.graph.getEdge("p2"))));
            assertEquals(Arrays.asList("p3", "p4"), d.edgeIds(d.service.calculateRoute("P", "R")));
        } finally {
            d.graph.setRoadBlocked("p2", false);
        }
    }

    // --- Item 3: map matching ---

    @Test
    public void testMapMatchingSnapsSampleToNearestEdge() {
        // 5.5m north of e1's midpoint.
        List<MapMatcherV3.MatchedPoint> matched = service.getMapMatcher()
                .match(Arrays.asList(new double[]{37.7750, -122.4187}));
        assertNotNull(matched.get(0));
        assertEquals("e1", matched.get(0).edge.id);
        assertTrue(matched.get(0).distanceMeters < 15.0);
    }

    @Test
    public void testMapMatchingContinuityBonusPreventsStreetFlip() {
        // Track comes east along e2, then sits just north-west of node B
        // where e1 is geometrically a hair closer; continuity keeps it on e2.
        MapMatcherV3 withBonus = new MapMatcherV3(graph, allEdges, 50.0, 1.0);
        List<double[]> track = Arrays.asList(
                new double[]{37.7751, -122.4170},
                new double[]{37.7750543, -122.4180227});
        List<MapMatcherV3.MatchedPoint> matched = withBonus.match(track);
        assertEquals("e2", matched.get(0).edge.id);
        assertEquals("e2", matched.get(1).edge.id);
        // Without the bonus the second sample flips onto e1: the bonus is
        // what holds the street, not the geometry.
        MapMatcherV3 withoutBonus = new MapMatcherV3(graph, allEdges, 50.0, 0.0);
        assertEquals("e1", withoutBonus.match(track).get(1).edge.id);
    }

    @Test
    public void testMapMatchingOutOfRadiusReturnsNull() {
        List<MapMatcherV3.MatchedPoint> matched = service.getMapMatcher()
                .match(Arrays.asList(new double[]{38.0, -122.4187}));
        assertNull(matched.get(0));
    }

    @Test
    public void testMapMatchingRadiusMustBePositive() {
        assertThrows(IllegalArgumentException.class,
                () -> new MapMatcherV3(graph, allEdges, 0.0, 5.0));
    }

    // --- Parity with the v1/v2 scenarios through the v3 service ---

    @Test
    public void testV2ParityAStarPathfinding() {
        RouteOptimizerV2.RouteResult result = service.calculateRoute("A", "C");
        List<String> path = new ArrayList<>();
        for (RoadGraphV2.Node node : result.pathNodes) {
            path.add(node.id);
        }
        assertEquals(Arrays.asList("A", "B", "C"), path);
        double expected = (150.0 / (50.0 * 1000.0 / 3600.0)) + (200.0 / (50.0 * 1000.0 / 3600.0));
        assertEquals(expected, result.totalTimeSeconds, 0.001);
    }

    @Test
    public void testV2ParityTrafficMultiplierSlowsRoute() {
        // v2's live traffic multiplier still applies through the v3
        // router: the overlay multiplies the base time, which already
        // includes it.
        graph.updateTraffic("e2", 0.1); // 10x slower
        RouteOptimizerV2.RouteResult result = service.calculateRoute("A", "C");
        double expected = freeFlow(graph.getEdge("e1")) + 10.0 * freeFlow(graph.getEdge("e2"));
        assertEquals(expected, result.totalTimeSeconds, 0.001);
        graph.updateTraffic("e2", 1.0);
    }

    @Test
    public void testV2ParityTurnByTurn() {
        RouteOptimizerV2.RouteResult result = service.calculateRoute("A", "F");
        List<String> instructions = result.turnByTurnInstructions;
        assertTrue(instructions.get(0).startsWith("Continue on Main St"));
        assertEquals("You have reached your destination", instructions.get(instructions.size() - 1));
    }

    @Test
    public void testV2ParitySlippyMapTile() {
        GoogleMapsServiceV2.TileCoordinate tile = service.getSlippyMapTile(37.7749, -122.4194, 16);
        assertEquals(16, tile.z);
        assertTrue(tile.x >= 0 && tile.x < (1 << 16));
        assertTrue(tile.y >= 0 && tile.y < (1 << 16));
    }

    @Test
    public void testV2ParityOfflineCorridor() {
        RoadGraphV2 corridor = service.downloadOfflineCorridor("A", "C", 1);
        assertNotNull(corridor);
        for (String nodeId : new String[]{"A", "B", "C"}) {
            assertNotNull(corridor.getNode(nodeId));
        }
        assertNotNull(corridor.getEdge("e1"));
        assertNotNull(corridor.getEdge("e2"));
    }

    @Test
    public void testV2ParityClosureConfidence() {
        graph.recordRerouteAvoidance("e1");
        graph.recordRerouteAvoidance("e1");
        assertTrue(graph.evaluateClosures().isEmpty());
        graph.recordRerouteAvoidance("e1");
        assertEquals(Arrays.asList("e1"), graph.evaluateClosures());
        assertTrue(graph.getEdge("e1").isBlocked());
        graph.recordTraversal("e1");
        assertEquals(0, graph.avoidanceConfidence("e1"));
    }

    @Test
    public void testV2ParityTelemetryBatcher() {
        TelemetryBatcherV2 batcher = new TelemetryBatcherV2(60.0, () -> 0.0);
        batcher.recordPing(37.7749, -122.4194, 0.0);
        batcher.recordPing(37.7750, -122.4180, 30.0);
        assertEquals(2, batcher.pendingCount());
        List<TelemetryBatcherV2.Ping> payload = batcher.flush(61.0);
        assertNotNull(payload);
        assertEquals(2, payload.size());
        assertEquals(0, batcher.pendingCount());
    }
}
