"""v3-optimized Google Maps service.

Improvements over v2-extended (each has dedicated tests):

1. Landmark-accelerated routing (PITFALLS.md #1): calculate_route answers
   through LandmarkRouterV3 (ALT) instead of v2's haversine A*. The
   triangle-inequality lower bound is provably admissible, so routes cost
   EXACTLY the same as v2's while expanding fewer nodes; expansions is
   exposed so the speedup is measurable. Admissibility holds while live
   traffic only slows edges (penalty >= 1), which is the congestion case.

2. CRP-style dynamic weights (the "sudden closure" DESIGN probe): a
   TrafficOverlay carries live penalties/closures for just the changed
   edges; the base graph is never mutated by a traffic event, an update is
   O(k) in the changed edges, and recalculate_route_on_blockage routes
   around it via a per-query exclusion set instead of flipping
   Edge.is_blocked or even touching the shared overlay (v2's approach
   mutates shared state, which races concurrent readers; a per-query
   exclusion races nobody).

3. Map matching (PITFALLS.md #4): MapMatcherV3 snaps noisy GPS samples to
   the road network with a continuity bonus before anything routes
   against them.

v1/v2 behavior is preserved: tiles, offline corridors, closure-confidence
detection and telemetry batching come from the inherited v2 service and
the unchanged RoadGraphV2/TelemetryBatcher, with parity tests mirroring
the v2 suite.
"""
from typing import List, Optional

from road_graph_v2 import RoadGraphV2
from google_maps_service_v2 import GoogleMapsServiceV2, RouteResult
from routing_v3 import LandmarkRouterV3, TrafficOverlay
from map_matching_v3 import MapMatcherV3, MatchedPoint


class GoogleMapsServiceV3(GoogleMapsServiceV2):
    def __init__(self, graph: RoadGraphV2, landmark_count: int = 4,
                 landmark_ids: Optional[List[str]] = None):
        super().__init__(graph)
        self.overlay = TrafficOverlay()
        self.landmark_router = LandmarkRouterV3(
            graph, landmark_ids=landmark_ids, landmark_count=landmark_count,
            overlay=self.overlay)
        self.map_matcher = MapMatcherV3(graph)

    def calculate_route(self, start_node_id: str, end_node_id: str) -> Optional[RouteResult]:
        """v3: landmark A* over the overlay's live weights. Same optimality
        contract as v2 (identical minimum cost)."""
        return self.landmark_router.find_shortest_path(start_node_id, end_node_id)

    def recalculate_route_on_blockage(self, start_node_id: str, end_node_id: str,
                                      blocked_edge_id: str) -> Optional[RouteResult]:
        """v3: the blockage is a PER-QUERY exclusion passed to the router.
        Neither the base graph's Edge.is_blocked (v2's approach, which
        races concurrent readers) nor the shared overlay is touched: a
        pre-existing overlay closure survives, overlapping recalcs don't
        affect each other, and concurrent calculate_route calls see no
        transient state."""
        return self.landmark_router.find_shortest_path(
            start_node_id, end_node_id, extra_closed=frozenset({blocked_edge_id}))
