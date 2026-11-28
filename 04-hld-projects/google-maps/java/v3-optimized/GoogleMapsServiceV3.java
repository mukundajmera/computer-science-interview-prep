import java.util.Collection;
import java.util.List;

/**
 * v3-optimized Google Maps service.
 *
 * Improvements over v2-extended (each has dedicated tests):
 *
 * 1. Landmark-accelerated routing (PITFALLS.md #1): calculateRoute
 *    answers through LandmarkRouterV3 (ALT) instead of v2's haversine A*.
 *    The triangle-inequality lower bound is provably admissible, so
 *    routes cost EXACTLY the same as v2's while expanding fewer nodes.
 *
 * 2. CRP-style dynamic weights (the "sudden closure" DESIGN probe): a
 *    TrafficOverlayV3 carries live penalties/closures for just the
 *    changed edges; the base graph is never mutated by a traffic event,
 *    and recalculateRouteOnBlockage routes around the blockage via a
 *    per-query exclusion set instead of flipping Edge.isBlocked or even
 *    touching the shared overlay (v2's approach mutates shared state,
 *    which races concurrent readers; a per-query exclusion races nobody).
 *
 * 3. Map matching (PITFALLS.md #4): MapMatcherV3 snaps noisy GPS samples
 *    to the road network with a continuity bonus before anything routes
 *    against them.
 *
 * v1/v2 behavior is preserved: tiles, offline corridors, closure-
 * confidence detection and telemetry batching come from the inherited v2
 * service and the unchanged RoadGraphV2/TelemetryBatcherV2, with parity
 * tests mirroring the v2 suite.
 *
 * Java API note: v2's RoadGraphV2 keeps its node/edge maps private and
 * GoogleMapsServiceV2 keeps its graph private, so the v3 service keeps
 * its own graph reference and takes the edge collection and landmark ids
 * explicitly (Python reads them off the graph object directly).
 */
public class GoogleMapsServiceV3 extends GoogleMapsServiceV2 {

    private final RoadGraphV2 graph;
    private final TrafficOverlayV3 overlay;
    private final LandmarkRouterV3 landmarkRouter;
    private final MapMatcherV3 mapMatcher;

    public GoogleMapsServiceV3(RoadGraphV2 graph, Collection<RoadGraphV2.Edge> allEdges,
                               List<String> landmarkIds) {
        super(graph);
        this.graph = graph;
        this.overlay = new TrafficOverlayV3();
        this.landmarkRouter = new LandmarkRouterV3(graph, allEdges, landmarkIds, overlay);
        this.mapMatcher = new MapMatcherV3(graph, allEdges, 50.0, 5.0);
    }

    public TrafficOverlayV3 getOverlay() {
        return overlay;
    }

    public LandmarkRouterV3 getLandmarkRouter() {
        return landmarkRouter;
    }

    public MapMatcherV3 getMapMatcher() {
        return mapMatcher;
    }

    /** v3: landmark A* over the overlay's live weights. Same optimality
     * contract as v2 (identical minimum cost). */
    @Override
    public RouteOptimizerV2.RouteResult calculateRoute(String startNodeId, String endNodeId) {
        return landmarkRouter.findShortestPath(startNodeId, endNodeId);
    }

    /** v3: the blockage is a PER-QUERY exclusion passed to the router.
     * Neither the base graph's Edge.isBlocked (v2's approach, which races
     * concurrent readers) nor the shared overlay is touched: a
     * pre-existing overlay closure survives, overlapping recalcs don't
     * affect each other, and concurrent calculateRoute calls see no
     * transient state. */
    @Override
    public RouteOptimizerV2.RouteResult recalculateRouteOnBlockage(String startNodeId, String endNodeId, String blockedEdgeId) {
        return landmarkRouter.findShortestPath(startNodeId, endNodeId,
                java.util.Collections.singleton(blockedEdgeId));
    }
}
