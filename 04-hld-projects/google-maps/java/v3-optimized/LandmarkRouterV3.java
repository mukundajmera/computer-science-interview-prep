import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * v3 landmark-accelerated routing (PITFALLS.md #1: plain Dijkstra/A* is
 * too slow at continental scale; the doc's fix is hierarchical
 * preprocessing). This is the ALT variant (A* + Landmarks + Triangle
 * inequality): landmark nodes are preprocessed with full forward and
 * reverse Dijkstras, and the query-time heuristic
 * h(n) = max_L max(d(L,end) - d(L,n), d(n,L) - d(end,L)) is a provable
 * lower bound on the remaining travel time, so the answer is EXACTLY as
 * optimal as v2's A* while expanding far fewer nodes (expansions is
 * exposed so the speedup is measurable). The bounds are computed on
 * free-flow times and stay admissible while live traffic only SLOWS
 * edges, which is the congestion case the overlay exists for.
 * Precondition: v2's RoadGraphV2.updateTraffic multiplier must stay
 * <= 1 (slower or equal) as well - v2's setter accepts values above 1
 * (faster than free flow), which would invalidate the lower bound; this
 * router does not clamp it.
 *
 * Java API note: v2's RoadGraphV2 keeps its node/edge maps private, so
 * the caller passes the landmark ids and the edge collection explicitly
 * (Python reads graph.nodes/graph.edges directly). The edge collection is
 * only used to build the reverse adjacency for the landmark Dijkstras.
 */
public class LandmarkRouterV3 {

    private final RoadGraphV2 graph;
    private final TrafficOverlayV3 overlay;
    private final List<String> landmarkIds;
    private final List<Map<String, Double>> dFrom = new ArrayList<>(); // d(landmark, n)
    private final List<Map<String, Double>> dTo = new ArrayList<>();   // d(n, landmark)
    private final Map<String, List<RoadGraphV2.Edge>> incoming = new HashMap<>();
    private int expansions;

    public LandmarkRouterV3(RoadGraphV2 graph, Collection<RoadGraphV2.Edge> allEdges,
                            List<String> landmarkIds, TrafficOverlayV3 overlay) {
        this.graph = graph;
        this.overlay = overlay;
        this.landmarkIds = new ArrayList<>(landmarkIds);
        for (RoadGraphV2.Edge edge : allEdges) {
            incoming.computeIfAbsent(edge.targetId, k -> new ArrayList<>()).add(edge);
        }
        for (String landmarkId : this.landmarkIds) {
            dFrom.add(dijkstra(landmarkId, false));
            dTo.add(dijkstra(landmarkId, true));
        }
    }

    public int getExpansions() {
        return expansions;
    }

    /** Free-flow time from the stored base values: the landmark bounds
     * must not move when live traffic (a v2 traffic multiplier, a block
     * flag, or the overlay) changes, so preprocessing never consults
     * them. This is what keeps the bounds admissible: live weights may
     * only be SLOWER than free flow. */
    private static double freeFlowSeconds(RoadGraphV2.Edge edge) {
        double speedMps = edge.baseSpeedLimitKmph * 1000.0 / 3600.0;
        if (speedMps <= 0) {
            return Double.POSITIVE_INFINITY;
        }
        return edge.baseDistanceMeters / speedMps;
    }

    /** Static-topology Dijkstra at free-flow times (never the overlay). */
    private Map<String, Double> dijkstra(String sourceId, boolean reverse) {
        Map<String, Double> dist = new HashMap<>();
        dist.put(sourceId, 0.0);
        PriorityQueue<Map.Entry<Double, String>> queue =
                new PriorityQueue<>(Map.Entry.comparingByKey());
        queue.offer(new java.util.AbstractMap.SimpleEntry<>(0.0, sourceId));
        while (!queue.isEmpty()) {
            Map.Entry<Double, String> entry = queue.poll();
            double cost = entry.getKey();
            String nid = entry.getValue();
            if (cost > dist.getOrDefault(nid, Double.POSITIVE_INFINITY)) {
                continue;
            }
            List<RoadGraphV2.Edge> edges = reverse
                    ? incoming.getOrDefault(nid, Collections.emptyList())
                    : graph.getOutgoingEdges(nid);
            for (RoadGraphV2.Edge edge : edges) {
                String neighborId = reverse ? edge.sourceId : edge.targetId;
                double tt = freeFlowSeconds(edge);
                if (Double.isInfinite(tt)) {
                    continue;
                }
                double newCost = cost + tt;
                if (newCost < dist.getOrDefault(neighborId, Double.POSITIVE_INFINITY)) {
                    dist.put(neighborId, newCost);
                    queue.offer(new java.util.AbstractMap.SimpleEntry<>(newCost, neighborId));
                }
            }
        }
        return dist;
    }

    private double heuristic(String nodeId, String endId) {
        double best = 0.0;
        for (int i = 0; i < dFrom.size(); i++) {
            double dLEnd = dFrom.get(i).getOrDefault(endId, Double.POSITIVE_INFINITY);
            double dLN = dFrom.get(i).getOrDefault(nodeId, Double.POSITIVE_INFINITY);
            double dNL = dTo.get(i).getOrDefault(nodeId, Double.POSITIVE_INFINITY);
            double dEndL = dTo.get(i).getOrDefault(endId, Double.POSITIVE_INFINITY);
            // Each triangle-inequality term needs both sides reachable.
            if (Double.isFinite(dLEnd) && Double.isFinite(dLN)) {
                best = Math.max(best, dLEnd - dLN);
            }
            if (Double.isFinite(dNL) && Double.isFinite(dEndL)) {
                best = Math.max(best, dNL - dEndL);
            }
        }
        return best;
    }

    private static class QueueEntry {
        final double f;
        final double g;
        final String nodeId;
        final String parentId;
        final RoadGraphV2.Edge edgeFromParent;

        QueueEntry(double f, double g, String nodeId, String parentId, RoadGraphV2.Edge edgeFromParent) {
            this.f = f;
            this.g = g;
            this.nodeId = nodeId;
            this.parentId = parentId;
            this.edgeFromParent = edgeFromParent;
        }
    }

    /**
     * Same optimality contract as v2's A*: identical minimum cost. The
     * live weight of an edge comes from the overlay, plus the per-query
     * extraClosed exclusion set (used for "route around this blockage"
     * queries without touching shared state). Unknown endpoints
     * return null, exactly like v2. Note: expansions is a per-query
     * diagnostic counter (reset here); concurrent queries return correct
     * routes but race on the diagnostic.
     */
    public RouteOptimizerV2.RouteResult findShortestPath(String startNodeId, String endNodeId) {
        return findShortestPath(startNodeId, endNodeId, java.util.Collections.emptySet());
    }

    public RouteOptimizerV2.RouteResult findShortestPath(String startNodeId, String endNodeId,
                                                         java.util.Set<String> extraClosed) {
        if (graph.getNode(startNodeId) == null || graph.getNode(endNodeId) == null) {
            return null;
        }
        expansions = 0;
        PriorityQueue<QueueEntry> open = new PriorityQueue<>(
                Comparator.comparingDouble((QueueEntry e) -> e.f)
                        .thenComparingDouble(e -> e.g)
                        .thenComparing(e -> e.nodeId));
        Map<String, Double> bestG = new HashMap<>();
        Map<String, QueueEntry> settled = new HashMap<>();
        Set<String> closed = new HashSet<>();
        bestG.put(startNodeId, 0.0);
        open.offer(new QueueEntry(heuristic(startNodeId, endNodeId), 0.0, startNodeId, null, null));

        while (!open.isEmpty()) {
            QueueEntry current = open.poll();
            if (closed.contains(current.nodeId)) {
                continue;
            }
            closed.add(current.nodeId);
            settled.put(current.nodeId, current);
            expansions++;

            if (current.nodeId.equals(endNodeId)) {
                return constructPath(current, settled);
            }

            for (RoadGraphV2.Edge edge : graph.getOutgoingEdges(current.nodeId)) {
                if (closed.contains(edge.targetId) || extraClosed.contains(edge.id)) {
                    continue;
                }
                double travelTime = overlay.travelTimeSeconds(edge);
                if (Double.isInfinite(travelTime)) {
                    continue;
                }
                double tentative = current.g + travelTime;
                if (tentative < bestG.getOrDefault(edge.targetId, Double.POSITIVE_INFINITY)) {
                    bestG.put(edge.targetId, tentative);
                    open.offer(new QueueEntry(tentative + heuristic(edge.targetId, endNodeId),
                            tentative, edge.targetId, current.nodeId, edge));
                }
            }
        }
        return null;
    }

    private RouteOptimizerV2.RouteResult constructPath(QueueEntry end, Map<String, QueueEntry> settled) {
        List<RoadGraphV2.Edge> pathEdges = new ArrayList<>();
        QueueEntry node = end;
        while (node.parentId != null) {
            pathEdges.add(node.edgeFromParent);
            node = settled.get(node.parentId);
        }
        Collections.reverse(pathEdges);
        List<RoadGraphV2.Node> pathNodes = new ArrayList<>();
        for (RoadGraphV2.Edge edge : pathEdges) {
            pathNodes.add(graph.getNode(edge.sourceId));
        }
        pathNodes.add(graph.getNode(end.nodeId));
        // v2's turn-by-turn generation, mirrored unchanged.
        return new RouteOptimizerV2.RouteResult(pathNodes, pathEdges, end.g, generateTurnByTurn(pathEdges));
    }

    private static List<String> generateTurnByTurn(List<RoadGraphV2.Edge> pathEdges) {
        List<String> instructions = new ArrayList<>();
        if (pathEdges.isEmpty()) {
            return instructions;
        }
        String currentStreet = pathEdges.get(0).streetName;
        double currentLength = pathEdges.get(0).baseDistanceMeters;
        for (int i = 1; i < pathEdges.size(); i++) {
            RoadGraphV2.Edge edge = pathEdges.get(i);
            if (edge.streetName.equals(currentStreet)) {
                currentLength += edge.baseDistanceMeters;
            } else {
                instructions.add("Continue on " + currentStreet + " for " + (int) currentLength + " meters");
                instructions.add("Turn onto " + edge.streetName);
                currentStreet = edge.streetName;
                currentLength = edge.baseDistanceMeters;
            }
        }
        instructions.add("Continue on " + currentStreet + " for " + (int) currentLength + " meters");
        instructions.add("You have reached your destination");
        return instructions;
    }
}
