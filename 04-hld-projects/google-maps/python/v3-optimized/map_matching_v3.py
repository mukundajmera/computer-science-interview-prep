"""v3 map matching (PITFALLS.md #4: GPS noise).

Raw GPS samples jitter by meters; routing against raw coordinates snaps a
car onto the wrong street. MapMatcherV3 snaps each sample to the nearest
edge within a search radius, with a continuity bonus that keeps the match
on the street the vehicle is already on when two candidates are
near-equidistant (the classic overpass/parallel-street flip). Samples
farther than the radius from every edge match to None: an honest
"off the known network" instead of a wild snap.
"""
import math
from typing import List, Optional, Tuple

from road_graph_v2 import RoadGraphV2, Edge

_METERS_PER_DEG_LAT = 110540.0


class MatchedPoint:
    """One GPS sample snapped to the road network."""

    def __init__(self, sample: Tuple[float, float], edge: Edge,
                 snapped_lat: float, snapped_lng: float, distance_meters: float):
        self.sample = sample
        self.edge = edge
        self.snapped_lat = snapped_lat
        self.snapped_lng = snapped_lng
        self.distance_meters = distance_meters

    def __repr__(self):
        return (f"MatchedPoint(edge={self.edge.id}, "
                f"distance={self.distance_meters:.2f}m)")


class MapMatcherV3:
    def __init__(self, graph: RoadGraphV2,
                 max_search_radius_meters: float = 50.0,
                 continuity_bonus_meters: float = 5.0):
        if max_search_radius_meters <= 0:
            raise ValueError("search radius must be positive")
        if continuity_bonus_meters < 0:
            raise ValueError("continuity bonus can't be negative")
        self.graph = graph
        self.max_search_radius_meters = max_search_radius_meters
        self.continuity_bonus_meters = continuity_bonus_meters

    def match(self, samples: List[Tuple[float, float]]) -> List[Optional[MatchedPoint]]:
        """Snaps each (lat, lng) sample. Continuity is sequential: the bonus
        applies against the previous sample's matched edge, so a track that
        stays on one street doesn't flip onto a parallel one over noise."""
        results: List[Optional[MatchedPoint]] = []
        previous_edge: Optional[Edge] = None
        for lat, lng in samples:
            best: Optional[MatchedPoint] = None
            best_score = float("inf")
            for edge in self.graph.edges.values():
                projection = self._project(lat, lng, edge)
                if projection is None:
                    continue
                distance, snapped_lat, snapped_lng = projection
                if distance > self.max_search_radius_meters:
                    continue
                score = distance
                if (previous_edge is not None
                        and self._continues(edge, previous_edge)):
                    score = max(0.0, score - self.continuity_bonus_meters)
                if score < best_score:
                    best_score = score
                    best = MatchedPoint((lat, lng), edge, snapped_lat, snapped_lng, distance)
            results.append(best)
            if best is not None:
                previous_edge = best.edge
        return results

    @staticmethod
    def _continues(candidate: Edge, previous: Edge) -> bool:
        """Continuity is directional: the candidate is the same edge the
        vehicle is already on, or it starts where the previous edge ends.
        Merely sharing a node backwards (a U-turn onto the incoming edge)
        gets no bonus, or the bonus would pin the track to the street it
        just left whenever it passes an intersection."""
        return (candidate is previous
                or candidate.source_id == previous.target_id)

    def _project(self, lat: float, lng: float, edge: Edge):
        """Distance from the sample to the edge's segment, in meters, on a
        local equirectangular plane centered on the sample (fine at city
        scale; this is matching, not geodesy)."""
        n1 = self.graph.get_node(edge.source_id)
        n2 = self.graph.get_node(edge.target_id)
        if n1 is None or n2 is None:
            return None
        kx = _METERS_PER_DEG_LAT * math.cos(math.radians(lat))
        ky = _METERS_PER_DEG_LAT
        ax = (n1.lng - lng) * kx
        ay = (n1.lat - lat) * ky
        bx = (n2.lng - lng) * kx
        by = (n2.lat - lat) * ky
        dx, dy = bx - ax, by - ay
        seg_len_sq = dx * dx + dy * dy
        if seg_len_sq == 0.0:
            t = 0.0
        else:
            # The sample is the origin; t minimizes |(a + t*d)|.
            t = max(0.0, min(1.0, -(ax * dx + ay * dy) / seg_len_sq))
        qx, qy = ax + t * dx, ay + t * dy
        distance = math.hypot(qx, qy)
        return distance, lat + qy / ky, lng + qx / kx
