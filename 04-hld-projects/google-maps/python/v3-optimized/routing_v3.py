"""v3 routing: landmark-accelerated queries + dynamic weight overlay.

Two of the v3 optimizations (the third is map_matching_v3.py):

1. Landmark-accelerated routing (PITFALLS.md #1: plain Dijkstra/A* is too
   slow at continental scale; the fix the doc names is hierarchical
   preprocessing). This is the ALT variant (A* + Landmarks + Triangle
   inequality): a handful of landmark nodes are preprocessed with full
   forward and reverse Dijkstras, and the query-time heuristic
   h(n) = max_L max(d(L,end) - d(L,n), d(n,L) - d(end,L)) is a provable
   lower bound on the remaining travel time, so the answer is EXACTLY as
   optimal as v2's A* while expanding far fewer nodes. The heuristic is
   computed on free-flow (speed-limit) times; it stays admissible while
   live traffic only SLOWS edges, which is the congestion case the
   overlay below exists for. Precondition: v2's
   RoadGraphV2.update_traffic multiplier must stay <= 1 (slower or equal)
   as well - v2's setter accepts values above 1 (faster than free flow),
   which would invalidate the lower bound; this router does not clamp it.

2. CRP-style dynamic weights (the DESIGN probe "how does CH handle a
   sudden road closure?": separate the static topology from the dynamic
   edge weights). TrafficOverlay carries the live metric (penalty
   multiplier or closure) for just the changed edges; the router consults
   it at query time and the base graph is NEVER mutated, so a metric
   update is O(k) in the changed edges with no preprocessing redo.
   Landmark lower bounds are computed on the static topology and remain
   valid: the overlay only ever makes edges slower or closed.
"""
import heapq
import math
from typing import Dict, List, Optional

from road_graph_v2 import RoadGraphV2, Node, Edge
from google_maps_service_v2 import RouteOptimizerV2, RouteResult


class TrafficOverlay:
    """The dynamic-metric layer (CRP): live penalties/closures for changed
    edges only. The base graph's edges keep their free-flow values."""

    def __init__(self):
        self._penalties: Dict[str, float] = {}  # edge_id -> travel-time multiplier >= 1
        self._closed: set = set()

    def set_penalty(self, edge_id: str, multiplier: float) -> None:
        """Slows an edge: travel time *= multiplier (1.0 = free flow)."""
        if multiplier < 1.0:
            raise ValueError("penalty multiplier must be >= 1.0 (overlay may only slow traffic)")
        self._penalties[edge_id] = multiplier

    def set_closed(self, edge_id: str, closed: bool = True) -> None:
        if closed:
            self._closed.add(edge_id)
        else:
            self._closed.discard(edge_id)

    def clear(self) -> None:
        self._penalties.clear()
        self._closed.clear()

    def travel_time_seconds(self, edge: Edge) -> float:
        """The edge's LIVE travel time: base free-flow time penalized or
        closed by the overlay. Always >= the free-flow time."""
        if edge.id in self._closed:
            return float("inf")
        base = edge.get_travel_time_seconds()
        if math.isinf(base):
            return base
        return base * self._penalties.get(edge.id, 1.0)


class LandmarkRouterV3:
    """ALT query engine over a RoadGraphV2: optimal answers (identical cost
    to v2's A*) with a landmark lower bound instead of the haversine
    heuristic. expansions counts settled nodes, so tests can prove the
    speedup."""

    def __init__(self, graph: RoadGraphV2, landmark_ids: Optional[List[str]] = None,
                 landmark_count: int = 4, overlay: Optional[TrafficOverlay] = None):
        self.graph = graph
        self.overlay = overlay if overlay is not None else TrafficOverlay()
        self.expansions = 0
        self.landmark_ids = (landmark_ids if landmark_ids is not None
                             else self._pick_landmarks(landmark_count))
        # d_from[l][n] = d(landmark, n); d_to[l][n] = d(n, landmark).
        self._d_from: List[Dict[str, float]] = []
        self._d_to: List[Dict[str, float]] = []
        for landmark_id in self.landmark_ids:
            self._d_from.append(self._dijkstra(landmark_id, reverse=False))
            self._d_to.append(self._dijkstra(landmark_id, reverse=True))

    # --- preprocessing ---

    def _pick_landmarks(self, count: int) -> List[str]:
        """Farthest-point sampling over the static topology: landmarks
        spread across the graph give tight lower bounds everywhere."""
        ids = sorted(self.graph.nodes.keys())
        if not ids or count < 1:
            return []
        chosen = [ids[0]]
        best = {nid: 0.0 if nid == ids[0] else float("inf") for nid in ids}
        while len(chosen) < min(count, len(ids)):
            dist = self._dijkstra(chosen[-1], reverse=False)
            for nid in ids:
                best[nid] = min(best[nid], dist.get(nid, float("inf")))
            farthest = max(ids, key=lambda n: (best[n], n))
            if best[farthest] == 0.0:
                break  # every reachable node already covered
            chosen.append(farthest)
        return chosen

    @staticmethod
    def _free_flow_seconds(edge: Edge) -> float:
        """Free-flow time from the stored base values: the landmark bounds
        must not move when live traffic (a v2 traffic multiplier, a block
        flag, or the overlay) changes, so preprocessing never consults
        them. This is what keeps the bounds admissible: live weights may
        only be SLOWER than free flow."""
        speed_mps = edge.base_speed_limit_kmph * 1000.0 / 3600.0
        if speed_mps <= 0:
            return float("inf")
        return edge.base_distance_meters / speed_mps

    def _dijkstra(self, source_id: str, reverse: bool) -> Dict[str, float]:
        """Static-topology Dijkstra at free-flow times (never the overlay):
        the landmark bounds must not move when live traffic changes."""
        dist: Dict[str, float] = {source_id: 0.0}
        heap = [(0.0, source_id)]
        while heap:
            cost, nid = heapq.heappop(heap)
            if cost > dist.get(nid, float("inf")):
                continue
            if reverse:
                edges = [e for e in self.graph.edges.values() if e.target_id == nid]
                neighbors = [(e.source_id, e) for e in edges]
            else:
                neighbors = [(e.target_id, e) for e in self.graph.get_outgoing_edges(nid)]
            for neighbor_id, edge in neighbors:
                tt = self._free_flow_seconds(edge)
                if math.isinf(tt):
                    continue
                new_cost = cost + tt
                if new_cost < dist.get(neighbor_id, float("inf")):
                    dist[neighbor_id] = new_cost
                    heapq.heappush(heap, (new_cost, neighbor_id))
        return dist

    # --- query ---

    def _heuristic(self, node_id: str, end_id: str) -> float:
        best = 0.0
        for d_from, d_to in zip(self._d_from, self._d_to):
            d_l_end = d_from.get(end_id, float("inf"))
            d_l_n = d_from.get(node_id, float("inf"))
            d_n_l = d_to.get(node_id, float("inf"))
            d_end_l = d_to.get(end_id, float("inf"))
            # Each triangle-inequality term needs both sides reachable.
            if math.isfinite(d_l_end) and math.isfinite(d_l_n):
                best = max(best, d_l_end - d_l_n)
            if math.isfinite(d_n_l) and math.isfinite(d_end_l):
                best = max(best, d_n_l - d_end_l)
        return best

    def find_shortest_path(self, start_node_id: str, end_node_id: str,
                           extra_closed=frozenset()) -> Optional[RouteResult]:
        """Same optimality contract as v2's A*: identical minimum cost. The
        live weight of an edge comes from the overlay, plus the per-query
        extra_closed exclusion set (used for "route around this blockage"
        queries without touching shared state). Unreachable or unknown
        endpoints return None, exactly like v2. Note: expansions
        is a per-query diagnostic counter (reset here); concurrent queries
        return correct routes but race on the diagnostic."""
        if not self.graph.get_node(start_node_id) or not self.graph.get_node(end_node_id):
            return None

        self.expansions = 0
        open_heap = [(self._heuristic(start_node_id, end_node_id), 0.0, start_node_id, None, None)]
        best_g: Dict[str, float] = {start_node_id: 0.0}
        parents: Dict[str, tuple] = {}
        closed = set()

        while open_heap:
            _, g, nid, parent_id, edge_from_parent = heapq.heappop(open_heap)
            if nid in closed:
                continue
            closed.add(nid)
            parents[nid] = (parent_id, edge_from_parent, g)
            self.expansions += 1

            if nid == end_node_id:
                return self._construct_path(nid, parents)

            for edge in self.graph.get_outgoing_edges(nid):
                if edge.target_id in closed or edge.id in extra_closed:
                    continue
                travel_time = self.overlay.travel_time_seconds(edge)
                if math.isinf(travel_time):
                    continue
                tentative = g + travel_time
                if tentative < best_g.get(edge.target_id, float("inf")):
                    best_g[edge.target_id] = tentative
                    heapq.heappush(open_heap, (
                        tentative + self._heuristic(edge.target_id, end_node_id),
                        tentative, edge.target_id, nid, edge))
        return None

    def _construct_path(self, end_id: str, parents: Dict[str, tuple]) -> RouteResult:
        path_edges: List[Edge] = []
        nid = end_id
        total = parents[end_id][2]
        while parents[nid][0] is not None:
            parent_id, edge, _ = parents[nid]
            path_edges.append(edge)
            nid = parent_id
        path_edges.reverse()
        path_nodes = [self.graph.get_node(e.source_id) for e in path_edges]
        path_nodes.append(self.graph.get_node(end_id))
        # v2's turn-by-turn generator, reused unchanged.
        return RouteResult(path_nodes, path_edges, total,
                           RouteOptimizerV2(self.graph)._generate_turn_by_turn(path_edges))
