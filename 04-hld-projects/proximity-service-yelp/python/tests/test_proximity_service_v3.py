import sys
import os
import threading
import time

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from geohash_util_v3 import encode, decode, get_dimensions, get_neighbors, haversine_distance
from proximity_service_v3 import ProximityService, Business

# ---------------------------------------------------------------------------
# v1/v2 parity tests: same scenarios as tests/test_proximity_service_v2.py,
# run against v3 (the v3 cache must never change observable results).
# ---------------------------------------------------------------------------

def test_geohash_encoding():
    lat, lon = 37.7749, -122.4194  # SF
    geohash = encode(lat, lon, 6)
    assert len(geohash) == 6
    d_lat, d_lon = decode(geohash)
    assert abs(d_lat - lat) < 0.01
    assert abs(d_lon - lon) < 0.01

def test_neighbor_calculation():
    geohash = encode(37.7749, -122.4194, 6)
    neighbors = get_neighbors(geohash)
    assert len(neighbors) == 8
    assert geohash not in neighbors
    for n in neighbors:
        assert len(n) == 6

def test_nearby_search_radius():
    service = ProximityService()
    service.add_business(Business("1", 37.7749, -122.4194))
    service.add_business(Business("2", 37.7839, -122.4194))
    service.add_business(Business("3", 37.8649, -122.4194))

    nearby_2km = service.get_nearby_businesses(37.7749, -122.4194, 2.0)
    assert len(nearby_2km) == 2
    assert "1" in [b.id for b in nearby_2km]
    assert "2" in [b.id for b in nearby_2km]

    nearby_20km = service.get_nearby_businesses(37.7749, -122.4194, 20.0)
    assert len(nearby_20km) == 3

def test_boundary_crossing():
    service = ProximityService()
    service.add_business(Business("1", 0.0, 179.99))
    service.add_business(Business("2", 0.0, -179.99))

    dist = haversine_distance(0.0, 179.99, 0.0, -179.99)
    assert dist < 5.0  # ~2.2km

    nearby = service.get_nearby_businesses(0.0, 180.0, 5.0)
    assert len(nearby) == 2

def test_haversine_distance_ranking():
    service = ProximityService()
    center_lat, center_lon = 40.7128, -74.0060  # NYC

    service.add_business(Business("b1", 40.7138, -74.0060))  # Closest
    service.add_business(Business("b2", 40.7158, -74.0060))  # Furthest
    service.add_business(Business("b3", 40.7148, -74.0060))  # Middle

    results = service.get_nearby_businesses(center_lat, center_lon, 5.0)
    assert len(results) == 3
    assert results[0].id == "b1"
    assert results[1].id == "b3"
    assert results[2].id == "b2"

def test_business_upsert_and_removal():
    service = ProximityService()
    service.add_business(Business("1", 37.0, -122.0))

    results = service.get_nearby_businesses(37.0, -122.0, 1.0)
    assert len(results) == 1

    # Update location
    service.add_business(Business("1", 38.0, -122.0))
    results = service.get_nearby_businesses(37.0, -122.0, 1.0)
    assert len(results) == 0
    results = service.get_nearby_businesses(38.0, -122.0, 1.0)
    assert len(results) == 1

    # Remove
    service.remove_business("1")
    results = service.get_nearby_businesses(38.0, -122.0, 1.0)
    assert len(results) == 0

def _dense_service():
    service = ProximityService()
    # 6 businesses in a line heading north from the query point.
    for i in range(1, 7):
        service.add_business(Business("b%d" % i, 37.7749 + i * 0.001, -122.4194))
    return service

def test_pagination_pages_in_distance_order():
    service = _dense_service()

    page1 = service.search_nearby(37.7749, -122.4194, 2.0, page_size=2, page=1)
    assert page1["total"] == 6
    assert [b.id for b in page1["businesses"]] == ["b1", "b2"], "page 1 is the true closest"

    page2 = service.search_nearby(37.7749, -122.4194, 2.0, page_size=2, page=2)
    assert [b.id for b in page2["businesses"]] == ["b3", "b4"]

    page3 = service.search_nearby(37.7749, -122.4194, 2.0, page_size=2, page=3)
    assert [b.id for b in page3["businesses"]] == ["b5", "b6"]

def test_pagination_beyond_end_and_validation():
    service = _dense_service()

    beyond = service.search_nearby(37.7749, -122.4194, 2.0, page_size=2, page=4)
    assert beyond["businesses"] == []
    assert beyond["total"] == 6, "total counts all matches, not the page"

    with pytest.raises(ValueError):
        service.search_nearby(37.7749, -122.4194, 2.0, page_size=0)
    with pytest.raises(ValueError):
        service.search_nearby(37.7749, -122.4194, 2.0, page=0)

def test_filter_by_category():
    service = ProximityService()
    service.add_business(Business("r1", 37.7759, -122.4194, category="restaurant"))
    service.add_business(Business("c1", 37.7769, -122.4194, category="cafe"))

    result = service.search_nearby(37.7749, -122.4194, 2.0, category="cafe")
    assert [b.id for b in result["businesses"]] == ["c1"]
    assert result["total"] == 1

def test_filter_by_min_rating_and_open_now():
    service = ProximityService()
    service.add_business(Business("low", 37.7759, -122.4194, rating=3.5))
    service.add_business(Business("high-closed", 37.7769, -122.4194, rating=4.8, open_now=False))
    service.add_business(Business("high-open", 37.7779, -122.4194, rating=4.5, open_now=True))

    result = service.search_nearby(37.7749, -122.4194, 2.0, min_rating=4.0, open_now=True)
    assert [b.id for b in result["businesses"]] == ["high-open"]

    all_rated = service.search_nearby(37.7749, -122.4194, 2.0, min_rating=4.0)
    assert [b.id for b in all_rated["businesses"]] == ["high-closed", "high-open"]

def test_sharded_query_touches_only_relevant_shards():
    service = ProximityService()
    # SF and NYC: different first-character geohash shards.
    service.add_business(Business("sf1", 37.7749, -122.4194))
    service.add_business(Business("nyc1", 40.7128, -74.0060))

    assert len(service.shards) == 2, "businesses land in different shards"

    service.get_nearby_businesses(37.7749, -122.4194, 2.0)
    assert service.last_query_shards_touched == 1, "SF query scans only the SF shard"
    assert service.queries_run == 1
    assert len(service.shards) == 2, "a search never creates shard maps"

def test_sharded_index_finds_same_results_as_full_scan():
    service = ProximityService()
    points = [
        ("a", 37.7749, -122.4194), ("b", 37.7849, -122.4094),
        ("c", 37.7649, -122.4294), ("d", 38.7749, -122.4194),
    ]
    for pid, lat, lon in points:
        service.add_business(Business(pid, lat, lon))

    found = service.get_nearby_businesses(37.7749, -122.4194, 3.0)
    found_ids = [b.id for b in found]

    # Independent full scan without the shard structure.
    expected = sorted(
        (haversine_distance(37.7749, -122.4194, lat, lon), pid)
        for pid, lat, lon in points
        if haversine_distance(37.7749, -122.4194, lat, lon) <= 3.0
    )
    assert found_ids == [pid for dist, pid in expected]

def test_removal_cleans_empty_shard():
    service = ProximityService()
    service.add_business(Business("only", 37.7749, -122.4194))
    assert len(service.shards) == 1

    service.remove_business("only")
    assert len(service.shards) == 0, "empty shards are reclaimed"

# ---------------------------------------------------------------------------
# v3-only tests: one or more per improvement.
# ---------------------------------------------------------------------------

def _cell_bounds(lat, lon, precision=6):
    geohash = encode(lat, lon, precision)
    center_lat, center_lon = decode(geohash)
    lat_dim, lon_dim = get_dimensions(precision)
    return (center_lat - lat_dim / 2, center_lat + lat_dim / 2,
            center_lon - lon_dim / 2, center_lon + lon_dim / 2)

def _grid_points(lat, lon, rows, cols):
    """rows*cols points spread evenly inside the precision-6 cell of
    (lat, lon) - one dense geohash cell, deterministic placement."""
    lat_lo, lat_hi, lon_lo, lon_hi = _cell_bounds(lat, lon)
    points = []
    for i in range(rows):
        for j in range(cols):
            points.append((lat_lo + (lat_hi - lat_lo) * (i + 0.5) / rows,
                           lon_lo + (lon_hi - lon_lo) * (j + 0.5) / cols))
    # Guard the premise: every point really is in the same base cell.
    base = encode(lat, lon, 6)
    for plat, plon in points:
        assert encode(plat, plon, 6) == base
    return points

# Improvement #1: adaptive cell splitting (FOLLOW-UPS.md #3).

def test_dense_cell_splits_and_stays_searchable():
    service = ProximityService(max_cell_size=4)
    points = _grid_points(37.7749, -122.4194, 5, 2)
    for i, (lat, lon) in enumerate(points):
        service.add_business(Business("g%d" % i, lat, lon))

    assert service.splits >= 1, "a cell past max_cell_size splits deeper"
    for inner in service.shards.values():
        for leaf in inner:
            assert len(leaf) > 6, "members of a dense area live below the base cell"
    assert service.validate_invariants() == []

    # All ten are still found by one query covering the cell.
    center_lat, center_lon = decode(encode(37.7749, -122.4194, 6))
    found = service.get_nearby_businesses(center_lat, center_lon, 1.5)
    assert sorted(b.id for b in found) == ["g%d" % i for i in range(10)]

def test_split_bounds_candidates_examined_in_dense_area():
    points = _grid_points(37.7749, -122.4194, 10, 10)
    split_service = ProximityService(max_cell_size=10)
    control = ProximityService(max_cell_size=100000)
    for i, (lat, lon) in enumerate(points):
        split_service.add_business(Business("g%d" % i, lat, lon))
        control.add_business(Business("g%d" % i, lat, lon))

    query_lat, query_lon = points[44]  # interior grid point
    split_found = split_service.get_nearby_businesses(query_lat, query_lon, 0.05)
    control_found = control.get_nearby_businesses(query_lat, query_lon, 0.05)

    assert [b.id for b in split_found] == [b.id for b in control_found]
    assert len(split_found) >= 1
    assert control.last_query_candidates_examined == 100, \
        "unsplit: the whole dense cell is examined"
    assert split_service.last_query_candidates_examined < 60, \
        "split: only the overlapping subcells are examined"
    assert split_service.validate_invariants() == []

def test_drained_cell_merges_back():
    service = ProximityService(max_cell_size=4)
    points = _grid_points(37.7749, -122.4194, 5, 2)
    for i, (lat, lon) in enumerate(points):
        service.add_business(Business("g%d" % i, lat, lon))
    assert service.splits >= 1

    for i in range(8):
        service.remove_business("g%d" % i)
    assert service.merges >= 1, "a subtree drained to the threshold merges back"
    for inner in service.shards.values():
        for leaf in inner:
            assert len(leaf) == 6, "after the merge the base cell is the leaf again"
    assert not any(service.split_cells.values())
    assert service.validate_invariants() == []

    found = service.get_nearby_businesses(points[8][0], points[8][1], 1.5)
    assert sorted(b.id for b in found) == ["g8", "g9"]

# Improvement #2: high-frequency updates with striped locking.

def test_update_location_moves_business():
    service = ProximityService()
    service.add_business(Business("m1", 37.7749, -122.4194,
                                  category="cafe", rating=4.5, open_now=False))
    assert service.get_nearby_businesses(37.7749, -122.4194, 1.0)

    service.update_location("m1", 40.7128, -74.0060)  # NYC
    assert service.get_nearby_businesses(37.7749, -122.4194, 1.0) == [], \
        "gone from the old cell (cached entry invalidated)"
    found = service.get_nearby_businesses(40.7128, -74.0060, 1.0)
    assert [b.id for b in found] == ["m1"]

    moved = service.businesses["m1"]
    assert (moved.lat, moved.lon) == (40.7128, -74.0060)
    assert (moved.category, moved.rating, moved.open_now) == ("cafe", 4.5, False), \
        "attributes survive the move"
    assert service.shard_count() == 1, "the emptied SF shard is reclaimed"
    assert service.validate_invariants() == []

def test_update_location_validation():
    service = ProximityService()
    with pytest.raises(ValueError):
        service.update_location("ghost", 37.0, -122.0)
    with pytest.raises(ValueError):
        service.update_location("ghost", 91.0, -122.0)  # coords checked too
    service.add_business(Business("m2", 37.0, -122.0))
    with pytest.raises(ValueError):
        service.update_location("m2", 37.0, 181.0)
    assert service.validate_invariants() == []

def test_concurrent_updates_and_searches_keep_invariants():
    service = ProximityService(max_cell_size=8, cache_max_entries=64,
                               cache_ttl_seconds=5.0)
    sf = _grid_points(37.7749, -122.4194, 4, 5)   # 20 businesses, dense cell
    ny = _grid_points(40.7128, -74.0060, 4, 5)    # 20 more, another shard
    for i, (lat, lon) in enumerate(sf):
        service.add_business(Business("sf%d" % i, lat, lon))
    for i, (lat, lon) in enumerate(ny):
        service.add_business(Business("ny%d" % i, lat, lon))

    errors = []

    def mover(prefix, src, dst, count):
        try:
            for k in range(count):
                lat, lon = (dst if k % 2 else src)[k % len(src)]
                service.update_location("%s%d" % (prefix, k % 20), lat, lon)
        except Exception as e:  # noqa: BLE001 - surfaced after join
            errors.append(e)

    def searcher(count):
        try:
            for k in range(count):
                if k % 2:
                    service.get_nearby_businesses(37.7749, -122.4194, 2.0)
                else:
                    service.search_nearby(40.7128, -74.0060, 2.0, page_size=5)
        except Exception as e:  # noqa: BLE001
            errors.append(e)

    threads = [
        threading.Thread(target=mover, args=("sf", sf, _grid_points(37.8, -122.35, 4, 5), 150)),
        threading.Thread(target=mover, args=("sf", _grid_points(37.8, -122.35, 4, 5), sf, 150)),
        threading.Thread(target=mover, args=("ny", ny, sf, 150)),  # cross-shard moves
        threading.Thread(target=mover, args=("ny", sf, ny, 150)),
        threading.Thread(target=searcher, args=(150,)),
        threading.Thread(target=searcher, args=(150,)),
        threading.Thread(target=searcher, args=(150,)),
        threading.Thread(target=searcher, args=(150,)),
    ]
    for t in threads:
        t.start()
    for t in threads:
        t.join()

    assert not errors, "worker threads raised: %r" % (errors,)
    assert service.validate_invariants() == [], \
        "index and cache stay consistent under concurrent moves and searches"
    assert service.queries_run > 0

def test_cross_shard_splits_merges_never_race():
    # Round-2 review fix (reproduced by the reviewer at a lowered
    # switch interval): split/merge bookkeeping is shard-local, so
    # writers in different first-character shards can no longer corrupt
    # each other's population maps or split markers.
    import sys as _sys
    service = ProximityService(max_cell_size=3, cache_max_entries=64,
                               cache_ttl_seconds=5.0)
    regions = [  # six distant regions, six distinct shard keys
        (37.7749, -122.4194),  # SF      -> 9...
        (40.7128, -74.0060),   # NYC     -> d...
        (51.5074, -0.1278),    # London  -> g...
        (48.8566, 2.3522),     # Paris   -> u...
        (35.6762, 139.6503),   # Tokyo   -> x...
        (-33.8688, 151.2093),  # Sydney  -> r...
    ]
    grids = [_grid_points(lat, lon, 3, 2) for lat, lon in regions]
    errors = []

    def worker(region_idx):
        try:
            for round_no in range(40):
                for j, (lat, lon) in enumerate(grids[region_idx]):
                    service.add_business(Business("r%db%d" % (region_idx, j), lat, lon))
                service.get_nearby_businesses(regions[region_idx][0],
                                              regions[region_idx][1], 2.0)
                for j in range(len(grids[region_idx])):
                    service.remove_business("r%db%d" % (region_idx, j))
        except Exception as e:  # noqa: BLE001 - surfaced after join
            errors.append(e)

    old_interval = _sys.getswitchinterval()
    _sys.setswitchinterval(1e-6)
    try:
        threads = [threading.Thread(target=worker, args=(i,))
                   for i in range(len(regions))]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
    finally:
        _sys.setswitchinterval(old_interval)

    assert not errors, "cross-shard writers raised: %r" % (errors,)
    assert service.validate_invariants() == []

# Improvement #3: bounded result cache with cell-precise invalidation.

def test_cache_hit_replays_ranked_snapshot():
    service = ProximityService()
    service.add_business(Business("a", 37.7749, -122.4194))
    service.add_business(Business("b", 37.7849, -122.4194))

    first = service.get_nearby_businesses(37.7749, -122.4194, 5.0)
    assert service.cache_misses == 1 and service.cache_hits == 0
    second = service.get_nearby_businesses(37.7749, -122.4194, 5.0)
    assert service.cache_hits == 1
    assert [b.id for b in second] == [b.id for b in first], "hit replays the ranked list"
    assert service.cache_size() == 1

    service.get_nearby_businesses(37.7749, -122.4194, 6.0)  # different key
    assert service.cache_misses == 2
    assert service.cache_size() == 2

def test_cache_invalidated_by_new_business_in_covered_cell():
    service = ProximityService()
    service.add_business(Business("old", 37.7749, -122.4194))
    first = service.get_nearby_businesses(37.7749, -122.4194, 2.0)
    assert [b.id for b in first] == ["old"]

    service.add_business(Business("new", 37.7759, -122.4194))
    assert service.cache_invalidations >= 1
    second = service.get_nearby_businesses(37.7749, -122.4194, 2.0)
    assert [b.id for b in second] == ["old", "new"], \
        "a business added after a cached query is visible in the next one"

def test_cache_invalidated_by_moves_in_both_directions():
    service = ProximityService()
    service.add_business(Business("here", 37.7749, -122.4194))
    service.add_business(Business("far", 40.7128, -74.0060))
    assert [b.id for b in service.get_nearby_businesses(37.7749, -122.4194, 2.0)] == ["here"]

    service.update_location("far", 37.7759, -122.4194)  # moves into coverage
    assert [b.id for b in service.get_nearby_businesses(37.7749, -122.4194, 2.0)] == ["here", "far"]

    service.update_location("here", 40.7128, -74.0060)  # moves out of coverage
    assert [b.id for b in service.get_nearby_businesses(37.7749, -122.4194, 2.0)] == ["far"]
    assert service.cache_invalidations >= 2
    assert service.validate_invariants() == []

def test_cache_bounded_under_query_spray():
    service = ProximityService(cache_max_entries=50)
    service.add_business(Business("a", 37.7749, -122.4194))
    for i in range(300):
        service.get_nearby_businesses(37.7749, -122.4194, 0.5 + i * 0.01)

    assert service.cache_size() == 50, "LRU cap holds under a 300-query spray"
    assert service.cache_evictions == 250
    reverse_refs = sum(len(keys) for keys in service._cache_cells.values())
    assert reverse_refs <= 9 * 50, "the reverse index is bounded with the cache"
    assert service.validate_invariants() == [], "reverse index mirrors the LRU"

def test_cache_ttl_expiry():
    service = ProximityService(cache_ttl_seconds=0.02)
    service.add_business(Business("a", 37.7749, -122.4194))

    service.get_nearby_businesses(37.7749, -122.4194, 2.0)
    service.get_nearby_businesses(37.7749, -122.4194, 2.0)
    assert (service.cache_misses, service.cache_hits) == (1, 1)

    time.sleep(0.06)
    service.get_nearby_businesses(37.7749, -122.4194, 2.0)
    assert service.cache_misses == 2, "expired entry counts as a miss"
    assert service.cache_evictions == 1, "expiry eviction is counted"
    assert service.cache_size() == 1

def test_cache_disabled_matches_cache_enabled():
    enabled = ProximityService()
    disabled = ProximityService(cache_max_entries=0)
    points = _grid_points(37.7749, -122.4194, 4, 5)
    for i, (lat, lon) in enumerate(points):
        enabled.add_business(Business("g%d" % i, lat, lon, rating=i % 5))
        disabled.add_business(Business("g%d" % i, lat, lon, rating=i % 5))

    def probe():
        queries = [
            (37.7749, -122.4194, 2.0, None, None, None),
            (37.7749, -122.4194, 0.1, None, None, None),
            (37.7749, -122.4194, 2.0, None, 3.0, None),
        ]
        for lat, lon, radius, category, min_rating, open_now in queries:
            on = enabled.search_nearby(lat, lon, radius, category=category,
                                       min_rating=min_rating, open_now=open_now)
            off = disabled.search_nearby(lat, lon, radius, category=category,
                                         min_rating=min_rating, open_now=open_now)
            assert [b.id for b in on["businesses"]] == [b.id for b in off["businesses"]]
            assert on["total"] == off["total"]

    probe()
    enabled.update_location("g3", 37.8, -122.4)
    disabled.update_location("g3", 37.8, -122.4)
    probe()  # the cache must never show the pre-move state
    enabled.remove_business("g4")
    disabled.remove_business("g4")
    probe()
    assert disabled.cache_hits == 0 and disabled.cache_size() == 0
