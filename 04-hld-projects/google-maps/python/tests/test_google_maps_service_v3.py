import sys
import os
import math
import heapq

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

import pytest
from road_graph_v2 import RoadGraphV2, Node, Edge
from google_maps_service_v2 import GoogleMapsServiceV2
from google_maps_service_v3 import GoogleMapsServiceV3
from routing_v3 import LandmarkRouterV3, TrafficOverlay
from map_matching_v3 import MapMatcherV3
from telemetry_v2 import TelemetryBatcher


@pytest.fixture
def setup_graph():
    # The same A-F grid as the v1/v2 suites.
    graph = RoadGraphV2()
    graph.add_node(Node("A", 37.7749, -122.4194))
    graph.add_node(Node("B", 37.7750, -122.4180))
    graph.add_node(Node("C", 37.7751, -122.4160))
    graph.add_node(Node("D", 37.7740, -122.4194))
    graph.add_node(Node("E", 37.7740, -122.4180))
    graph.add_node(Node("F", 37.7740, -122.4160))
    graph.add_edge(Edge("e1", "A", "B", 150, 50, "Main St"))
    graph.add_edge(Edge("e2", "B", "C", 200, 50, "Main St"))
    graph.add_edge(Edge("e3", "A", "D", 100, 40, "1st Ave"))
    graph.add_edge(Edge("e4", "B", "E", 100, 40, "2nd Ave"))
    graph.add_edge(Edge("e5", "C", "F", 100, 40, "3rd Ave"))
    graph.add_edge(Edge("e6", "D", "E", 150, 50, "South St"))
    graph.add_edge(Edge("e7", "E", "F", 200, 50, "South St"))
    return graph, GoogleMapsServiceV3(graph)


def _free_flow(edge):
    return edge.base_distance_meters / (edge.base_speed_limit_kmph * 1000.0 / 3600.0)


# --- Item 1: landmark-accelerated routing ---

def test_landmark_route_matches_v2_optimal_cost_on_every_pair(setup_graph):
    graph, service = setup_graph
    v2 = GoogleMapsServiceV2(graph)
    ids = ["A", "B", "C", "D", "E", "F"]
    for start in ids:
        for end in ids:
            if start == end:
                continue
            r3 = service.calculate_route(start, end)
            r2 = v2.calculate_route(start, end)
            assert (r3 is None) == (r2 is None), (start, end)
            if r3 is not None:
                assert abs(r3.total_time_seconds - r2.total_time_seconds) < 0.001, (start, end)
                assert r3.path_nodes[0].id == start
                assert r3.path_nodes[-1].id == end


def test_landmark_route_expands_fewer_nodes_than_dijkstra():
    # S -> A -> B -> T plus a dead-end chain S -> X -> Y -> Z, all 10s
    # free-flow. Landmarks at S and T make the heuristic exact on the
    # answer chain, so the dead end is never settled.
    graph = RoadGraphV2()
    for nid in ["S", "A", "B", "T", "X", "Y", "Z"]:
        graph.add_node(Node(nid, 0.0, 0.0))
    for eid, u, v in [("sa", "S", "A"), ("ab", "A", "B"), ("bt", "B", "T"),
                      ("sx", "S", "X"), ("xy", "X", "Y"), ("yz", "Y", "Z"),
                      ("zt", "Z", "T")]:
        graph.add_edge(Edge(eid, u, v, 100, 36, "W"))  # 10s each
    router = LandmarkRouterV3(graph, landmark_ids=["S", "T"])
    result = router.find_shortest_path("S", "T")
    assert result is not None
    assert [n.id for n in result.path_nodes] == ["S", "A", "B", "T"]
    assert abs(result.total_time_seconds - 30.0) < 0.001
    assert router.expansions == 4  # S, A, B, T only

    # Reference Dijkstra over the same graph settles the dead end too.
    dist = {"S": 0.0}
    closed = set()
    heap = [(0.0, "S")]
    expansions = 0
    while heap:
        cost, nid = heapq.heappop(heap)
        if nid in closed:
            continue
        closed.add(nid)
        expansions += 1
        if nid == "T":
            break
        for edge in graph.get_outgoing_edges(nid):
            new_cost = cost + edge.get_travel_time_seconds()
            if new_cost < dist.get(edge.target_id, float("inf")):
                dist[edge.target_id] = new_cost
                heapq.heappush(heap, (new_cost, edge.target_id))
    assert expansions > router.expansions


def test_landmark_route_unknown_node_returns_none(setup_graph):
    graph, service = setup_graph
    assert service.calculate_route("A", "NOWHERE") is None
    assert service.calculate_route("NOWHERE", "A") is None


# --- Item 2: CRP-style dynamic overlay ---

def _detour_graph():
    # P -> Q -> R in 20s is the winner; P -> S -> R in 24s is the detour.
    graph = RoadGraphV2()
    graph.add_node(Node("P", 37.7749, -122.4194))
    graph.add_node(Node("Q", 37.7750, -122.4180))
    graph.add_node(Node("R", 37.7751, -122.4160))
    graph.add_node(Node("S", 37.7740, -122.4175))
    graph.add_edge(Edge("p1", "P", "Q", 100, 36, "Fast Rd"))   # 10s
    graph.add_edge(Edge("p2", "Q", "R", 100, 36, "Fast Rd"))   # 10s
    graph.add_edge(Edge("p3", "P", "S", 120, 36, "Slow Rd"))   # 12s
    graph.add_edge(Edge("p4", "S", "R", 120, 36, "Slow Rd"))   # 12s
    return graph


def test_overlay_closure_reroutes_without_mutating_graph():
    graph = _detour_graph()
    service = GoogleMapsServiceV3(graph)
    direct = service.calculate_route("P", "R")
    assert [e.id for e in direct.path_edges] == ["p1", "p2"]
    assert abs(direct.total_time_seconds - 20.0) < 0.001

    service.overlay.set_closed("p2")
    rerouted = service.calculate_route("P", "R")
    assert [e.id for e in rerouted.path_edges] == ["p3", "p4"]
    assert abs(rerouted.total_time_seconds - 24.0) < 0.001
    # The base graph was never touched.
    assert graph.get_edge("p2").is_blocked is False

    service.overlay.clear()
    restored = service.calculate_route("P", "R")
    assert [e.id for e in restored.path_edges] == ["p1", "p2"]


def test_overlay_penalty_beyond_detour_cost_reroutes():
    graph = _detour_graph()
    service = GoogleMapsServiceV3(graph)
    service.overlay.set_penalty("p2", 3.0)  # P->Q->R now costs 40s
    rerouted = service.calculate_route("P", "R")
    assert [e.id for e in rerouted.path_edges] == ["p3", "p4"]
    assert abs(rerouted.total_time_seconds - 24.0) < 0.001


def test_overlay_penalty_slows_edge_by_exact_factor(setup_graph):
    graph, service = setup_graph
    base = service.calculate_route("A", "C")
    expected_base = _free_flow(graph.get_edge("e1")) + _free_flow(graph.get_edge("e2"))
    assert abs(base.total_time_seconds - expected_base) < 0.001

    service.overlay.set_penalty("e2", 3.0)
    penalized = service.calculate_route("A", "C")
    expected = _free_flow(graph.get_edge("e1")) + 3.0 * _free_flow(graph.get_edge("e2"))
    assert abs(penalized.total_time_seconds - expected) < 0.001
    # The edge's stored free-flow values are unchanged.
    assert graph.get_edge("e2").base_distance_meters == 200


def test_overlay_penalty_must_not_speed_up(setup_graph):
    graph, service = setup_graph
    # Faster-than-free-flow would break the landmark lower bound's
    # admissibility, so the overlay rejects it.
    with pytest.raises(ValueError):
        service.overlay.set_penalty("e2", 0.5)


def test_recalculate_on_blockage_uses_per_query_exclusion():
    graph = _detour_graph()
    service = GoogleMapsServiceV3(graph)
    result = service.recalculate_route_on_blockage("P", "R", "p2")
    assert [e.id for e in result.path_edges] == ["p3", "p4"]
    assert graph.get_edge("p2").is_blocked is False
    # Neither the graph nor the shared overlay was touched, before or after.
    assert service.overlay.travel_time_seconds(graph.get_edge("p2")) == _free_flow(graph.get_edge("p2"))
    assert [e.id for e in service.calculate_route("P", "R").path_edges] == ["p1", "p2"]


def test_recalculate_preserves_pre_existing_overlay_closure():
    # Review round 2 (B finding 1): a closure the operator already set in
    # the overlay must survive an unrelated recalculate call - the old
    # implementation reopened it in its finally block.
    graph = _detour_graph()
    service = GoogleMapsServiceV3(graph)
    service.overlay.set_closed("p3")  # the detour is already closed
    import math as _math
    assert _math.isinf(service.overlay.travel_time_seconds(graph.get_edge("p3")))
    result = service.recalculate_route_on_blockage("P", "R", "p2")
    assert result is None  # both paths closed -> genuinely unreachable
    # p3 is still closed in the overlay afterwards.
    assert _math.isinf(service.overlay.travel_time_seconds(graph.get_edge("p3")))

    # B's exact probe: the pre-existing closure is on the SAME edge the
    # recalc is asked to avoid; it must stay closed afterwards too.
    service.overlay.set_closed("p2", False)
    service.overlay.set_closed("p3", False)
    service.overlay.set_closed("p2")
    service.recalculate_route_on_blockage("P", "R", "p2")
    assert _math.isinf(service.overlay.travel_time_seconds(graph.get_edge("p2")))


def test_recalculate_does_not_mutate_overlay_for_other_queries():
    # The recalc's exclusion is per-query: a concurrent plain
    # calculate_route must NOT see the transient blockage.
    graph = _detour_graph()
    service = GoogleMapsServiceV3(graph)
    service.recalculate_route_on_blockage("P", "R", "p2")
    assert [e.id for e in service.calculate_route("P", "R").path_edges] == ["p1", "p2"]


def test_graph_blocked_edge_still_excluded():
    # v2 semantics preserved through the overlay: an edge blocked on the
    # graph itself reports infinite live time.
    graph = _detour_graph()
    service = GoogleMapsServiceV3(graph)
    graph.set_road_blocked("p2", True)
    try:
        assert math.isinf(service.overlay.travel_time_seconds(graph.get_edge("p2")))
        result = service.calculate_route("P", "R")
        assert [e.id for e in result.path_edges] == ["p3", "p4"]
    finally:
        graph.set_road_blocked("p2", False)


# --- Item 3: map matching ---

def test_map_matching_snaps_sample_to_nearest_edge(setup_graph):
    graph, service = setup_graph
    # 5.5m north of e1's midpoint.
    matched = service.map_matcher.match([(37.7750, -122.4187)])[0]
    assert matched is not None
    assert matched.edge.id == "e1"
    assert matched.distance_meters < 15.0


def test_map_matching_continuity_bonus_prevents_street_flip(setup_graph):
    graph, service = setup_graph
    # Track comes east along e2, then sits just north-west of node B where
    # e1 is geometrically a hair closer; continuity keeps it on e2.
    with_bonus = MapMatcherV3(graph, continuity_bonus_meters=1.0)
    track = [(37.7751, -122.4170), (37.7750543, -122.4180227)]
    matched = with_bonus.match(track)
    assert matched[0].edge.id == "e2"
    assert matched[1].edge.id == "e2"
    # Without the bonus the second sample flips onto e1: the bonus is what
    # holds the street, not the geometry.
    without_bonus = MapMatcherV3(graph, continuity_bonus_meters=0.0)
    assert without_bonus.match(track)[1].edge.id == "e1"


def test_map_matching_out_of_radius_returns_none(setup_graph):
    graph, service = setup_graph
    matched = service.map_matcher.match([(38.0, -122.4187)])
    assert matched == [None]


def test_map_matching_radius_must_be_positive(setup_graph):
    graph, service = setup_graph
    with pytest.raises(ValueError):
        MapMatcherV3(graph, max_search_radius_meters=0)


# --- Parity with the v1/v2 scenarios through the v3 service ---

def test_v2_parity_a_star_pathfinding(setup_graph):
    graph, service = setup_graph
    result = service.calculate_route("A", "C")
    assert [n.id for n in result.path_nodes] == ["A", "B", "C"]
    expected = (150.0 / (50.0 * 1000.0 / 3600.0)) + (200.0 / (50.0 * 1000.0 / 3600.0))
    assert abs(result.total_time_seconds - expected) < 0.001


def test_v2_parity_traffic_multiplier_slows_route(setup_graph):
    # v2's live traffic multiplier still applies through the v3 router:
    # the overlay multiplies the base time, which already includes it.
    graph, service = setup_graph
    graph.update_traffic("e2", 0.1)  # 10x slower
    result = service.calculate_route("A", "C")
    expected = _free_flow(graph.get_edge("e1")) + 10.0 * _free_flow(graph.get_edge("e2"))
    assert abs(result.total_time_seconds - expected) < 0.001
    graph.update_traffic("e2", 1.0)


def test_v2_parity_turn_by_turn(setup_graph):
    graph, service = setup_graph
    result = service.calculate_route("A", "F")
    instructions = result.turn_by_turn_instructions
    assert instructions[0].startswith("Continue on Main St")
    assert "You have reached your destination" == instructions[-1]


def test_v2_parity_slippy_map_tile(setup_graph):
    graph, service = setup_graph
    tile = service.get_slippy_map_tile(37.7749, -122.4194, 16)
    assert tile.z == 16
    assert 0 <= tile.x < (1 << 16)
    assert 0 <= tile.y < (1 << 16)


def test_v2_parity_offline_corridor(setup_graph):
    graph, service = setup_graph
    corridor = service.download_offline_corridor("A", "C", extra_hops=1)
    assert corridor is not None
    for node_id in ["A", "B", "C"]:
        assert corridor.get_node(node_id) is not None
    assert corridor.get_edge("e1") is not None
    assert corridor.get_edge("e2") is not None


def test_v2_parity_closure_confidence(setup_graph):
    graph, service = setup_graph
    graph.record_reroute_avoidance("e1")
    graph.record_reroute_avoidance("e1")
    assert graph.evaluate_closures() == []
    graph.record_reroute_avoidance("e1")
    assert graph.evaluate_closures() == ["e1"]
    assert graph.get_edge("e1").is_blocked is True
    graph.record_traversal("e1")
    assert graph.avoidance_confidence("e1") == 0


def test_v2_parity_telemetry_batcher():
    batcher = TelemetryBatcher(flush_interval_seconds=60)
    batcher.record_ping(37.7749, -122.4194, 0.0)
    batcher.record_ping(37.7750, -122.4180, 30.0)
    assert batcher.pending_count() == 2
    payload = batcher.flush(61.0)
    assert payload is not None
    assert len(payload) == 2
    assert batcher.pending_count() == 0
