"""v3 test suite: every v2 test re-run against the v3 module (parity),
plus tests for each v3 optimization: chunked large-object caching
(PITFALLS #5), tombstone purge with async reclaim (PITFALLS #8) and
Origin Shield failover (FOLLOW-UPS baseline #2).
"""
import unittest
import sys
import os

# Add the parent directory to the path so we can import v3-optimized
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..')))

from importlib import import_module
cdn_simulator = import_module('v3-optimized.cdn_simulator')

CustomerOrigin = cdn_simulator.CustomerOrigin
OriginShield = cdn_simulator.OriginShield
EdgeNode = cdn_simulator.EdgeNode
OriginError = cdn_simulator.OriginError
normalize_key = cdn_simulator.normalize_key


class FakeClock:
    def __init__(self, now=1000.0):
        self.now = now

    def __call__(self):
        return self.now

    def advance(self, seconds):
        self.now += seconds


def build(clock=None, **edge_kwargs):
    origin = CustomerOrigin()
    shield = OriginShield(origin)
    edge = EdgeNode(shield, clock=clock, **edge_kwargs)
    return origin, shield, edge


class TestCdnSimulatorV2Parity(unittest.TestCase):
    """The v2 scenarios, unchanged, against the v3 module."""

    def test_normal_hit(self):
        origin, shield, edge = build()
        origin.put("/images/logo.png", "binary_data_123")

        result1 = edge.fetch("/images/logo.png")
        self.assertEqual(result1, "binary_data_123")
        self.assertEqual(origin.fetch_count, 1)

        result2 = edge.fetch("/images/logo.png")
        self.assertEqual(result2, "binary_data_123")
        self.assertEqual(edge.cache_hit_count, 1)
        self.assertEqual(origin.fetch_count, 1)

    def test_thundering_herd_coalescing(self):
        origin, shield, edge = build()
        origin.put("/videos/viral.mp4", "video_data_999")

        results = []
        edge.fetch_batch("/videos/viral.mp4", 10000, results)

        self.assertEqual(len(results), 10000)
        for res in results:
            self.assertEqual(res, "video_data_999")
        self.assertEqual(origin.fetch_count, 1)
        self.assertEqual(shield.fetch_count, 10000)

    def test_random_query_busters_share_one_cache_entry(self):
        origin, shield, edge = build()
        origin.put("/a", "data-a")

        self.assertEqual(edge.fetch("/a?cb=123"), "data-a")
        self.assertEqual(edge.fetch("/a?cb=456"), "data-a")
        self.assertEqual(origin.fetch_count, 1)
        self.assertEqual(edge.cache_hit_count, 1)

    def test_all_params_stripped_without_whitelist(self):
        key1 = normalize_key("/a?x=1&y=2")
        key2 = normalize_key("/a")
        self.assertEqual(key1, key2)
        self.assertEqual(key1, "default:/a")

    def test_whitelisted_params_distinguish_entries_sorted(self):
        origin, shield, edge = build()
        origin.put("/a?v=1", "data-v1")
        origin.put("/a?v=2", "data-v2")

        self.assertEqual(
            edge.fetch("/a?v=1&cb=x", allowed_params={"v"}), "data-v1")
        self.assertEqual(
            edge.fetch("/a?v=2&cb=y", allowed_params={"v"}), "data-v2")
        self.assertEqual(origin.fetch_count, 2)
        self.assertEqual(
            edge.fetch("/a?cb=z&v=1", allowed_params={"v"}), "data-v1")
        self.assertEqual(origin.fetch_count, 2)

    def test_customer_id_separates_cache_keys(self):
        origin, shield, edge = build()
        origin.put("/a", "data-a")

        edge.fetch("/a", customer_id="cust-1")
        edge.fetch("/a", customer_id="cust-2")
        self.assertEqual(origin.fetch_count, 1)
        self.assertEqual(shield.fetch_count, 2)
        self.assertIn("cust-1:/a", edge.cache)
        self.assertIn("cust-2:/a", edge.cache)

    def test_ttl_expiry_triggers_revalidation(self):
        clock = FakeClock()
        origin, shield, edge = build(clock=clock, ttl=10.0)
        origin.put("/a", "data-a")

        edge.fetch("/a")
        self.assertEqual(origin.fetch_count, 1)
        clock.advance(11.0)
        edge.fetch("/a")
        self.assertEqual(edge.stale_served_count, 0)

    def test_stale_on_error_serves_expired_entry(self):
        clock = FakeClock()
        origin, shield, edge = build(clock=clock, ttl=10.0, stale_window=100.0)
        origin.put("/a", "data-a")

        edge.fetch("/a")
        shield.cache.clear()
        origin.fail = True
        clock.advance(11.0)
        self.assertEqual(edge.fetch("/a"), "data-a")
        self.assertEqual(edge.stale_served_count, 1)

    def test_beyond_stale_window_propagates_origin_error(self):
        clock = FakeClock()
        origin, shield, edge = build(clock=clock, ttl=10.0, stale_window=100.0)
        origin.put("/a", "data-a")

        edge.fetch("/a")
        shield.cache.clear()
        origin.fail = True
        clock.advance(111.0)
        with self.assertRaises(OriginError):
            edge.fetch("/a")

    def test_origin_error_without_entry_propagates(self):
        origin, shield, edge = build()
        origin.fail = True
        with self.assertRaises(OriginError):
            edge.fetch("/missing")

    def test_origin_error_releases_in_flight_marker(self):
        origin, shield, edge = build()
        origin.put("/a", "data-a")

        origin.fail = True
        with self.assertRaises(OriginError):
            shield.fetch("/a")
        origin.fail = False
        self.assertEqual(shield.fetch("/a"), "data-a")

    def test_lru_eviction_bounds_cache_size(self):
        origin, shield, edge = build(max_entries=2)
        for name in ("/a", "/b", "/c"):
            origin.put(name, "data" + name)
            edge.fetch(name)

        self.assertEqual(len(edge.cache), 2)
        self.assertNotIn("default:/a", edge.cache)
        edge.fetch("/a")
        self.assertEqual(shield.fetch_count, 4)
        self.assertEqual(origin.fetch_count, 3)

    def test_fresh_hit_refreshes_lru_recency(self):
        origin, shield, edge = build(max_entries=2)
        for name in ("/a", "/b"):
            origin.put(name, "data" + name)
        edge.fetch("/a")
        edge.fetch("/b")
        edge.fetch("/a")
        origin.put("/c", "data/c")
        edge.fetch("/c")

        self.assertIn("default:/a", edge.cache)
        self.assertNotIn("default:/b", edge.cache)

    def test_invalid_policy_values_rejected(self):
        origin, shield, _ = build()
        with self.assertRaises(ValueError):
            EdgeNode(shield, ttl=-1.0)
        with self.assertRaises(ValueError):
            EdgeNode(shield, stale_window=-1.0)
        with self.assertRaises(ValueError):
            EdgeNode(shield, max_entries=0)
        with self.assertRaises(ValueError):
            EdgeNode(shield, chunk_size=0)
        with self.assertRaises(ValueError):
            EdgeNode([])


class TestChunkedRangeCaching(unittest.TestCase):
    """v3 item 1 (PITFALLS #5): fixed-size chunks, missing ranges only."""

    def test_range_fetch_pulls_only_covering_chunks(self):
        origin, shield, edge = build(chunk_size=4)
        origin.put("/video", "0123456789AB")  # 12 bytes = 3 chunks

        self.assertEqual(edge.fetch_range("/video", 2, 5), "2345")
        # Only chunks 0 and 1 were fetched, not the whole object.
        self.assertEqual(origin.range_fetch_count, 2)
        self.assertEqual(origin.fetch_count, 0)

    def test_cached_chunks_are_reused_across_ranges(self):
        origin, shield, edge = build(chunk_size=4)
        origin.put("/video", "0123456789AB")

        edge.fetch_range("/video", 2, 5)   # chunks 0, 1
        self.assertEqual(edge.fetch_range("/video", 0, 11), "0123456789AB")
        # Only chunk 2 was new; chunks 0 and 1 were edge hits.
        self.assertEqual(origin.range_fetch_count, 3)

    def test_partial_chunk_boundaries_assemble_exactly(self):
        origin, shield, edge = build(chunk_size=4)
        origin.put("/video", "0123456789AB")

        self.assertEqual(edge.fetch_range("/video", 1, 9), "123456789")
        self.assertEqual(edge.fetch_range("/video", 5, 5), "5")

    def test_missing_object_range_returns_none(self):
        origin, shield, edge = build(chunk_size=4)
        self.assertIsNone(edge.fetch_range("/missing", 0, 3))

    def test_invalid_ranges_rejected(self):
        origin, shield, edge = build(chunk_size=4)
        origin.put("/video", "0123456789AB")
        with self.assertRaises(ValueError):
            edge.fetch_range("/video", -1, 3)
        with self.assertRaises(ValueError):
            edge.fetch_range("/video", 5, 3)

    def test_shield_coalesces_chunk_fills_across_edges(self):
        origin = CustomerOrigin()
        shield = OriginShield(origin)
        edge_a = EdgeNode(shield, chunk_size=4)
        edge_b = EdgeNode(shield, chunk_size=4)
        origin.put("/video", "0123456789AB")

        edge_a.fetch_range("/video", 0, 3)
        edge_b.fetch_range("/video", 0, 3)
        # Both edges missed locally, but the shared shield served the
        # second from its chunk cache: one origin range fetch total.
        self.assertEqual(origin.range_fetch_count, 1)

    def test_coalesced_chunk_falls_back_to_origin_bytes(self):
        origin, shield, edge = build(chunk_size=4)
        origin.put("/w", "0123456789AB")
        # Another request is mid-fetch on chunk 0: the shield answers
        # with its COALESCED marker.
        shield.in_flight_requests["/w#chunk-0"] = []

        # The edge must fall back to a direct origin range fetch and
        # return real bytes, never the marker.
        self.assertEqual(edge.fetch_range("/w", 0, 3), "0123")
        self.assertEqual(origin.range_fetch_count, 1)
        # The fallback bytes are cached at the edge like any chunk fill.
        self.assertIn("default:/w#chunk-0", edge.cache)

    def test_range_starting_past_eof_returns_none(self):
        origin, shield, edge = build(chunk_size=2)
        origin.put("/v", "AB")
        self.assertIsNone(edge.fetch_range("/v", 2, 3))
        # The past-EOF chunk was not cached as an empty string.
        self.assertNotIn("default:/v#chunk-1", edge.cache)
        self.assertNotIn("/v#chunk-1", shield.cache)

    def test_range_assembly_stops_at_eof(self):
        origin, shield, edge = build(chunk_size=2)
        origin.put("/v", "AB")
        # The range extends past the object: the existing bytes are
        # returned, and the empty past-EOF chunk is skipped.
        self.assertEqual(edge.fetch_range("/v", 0, 3), "AB")
        self.assertEqual(edge.fetch_range("/v", 0, 1), "AB")  # edge hit on chunk 0
        self.assertEqual(origin.range_fetch_count, 2)  # chunks 0 and 1 only


class TestTombstonePurge(unittest.TestCase):
    """v3 item 2 (PITFALLS #8): instant logical delete, async reclaim."""

    def test_purge_blocks_reads_immediately(self):
        origin, shield, edge = build()
        origin.put("/a", "data-a")
        edge.fetch("/a")

        edge.purge("/a")
        edge.fetch("/a")
        # The purged entry was not served, and purge also invalidated
        # the shield's copy, so the revalidation went all the way to
        # the origin instead of refilling from pre-purge shield bytes.
        self.assertEqual(shield.fetch_count, 2)
        self.assertEqual(origin.fetch_count, 2)
        self.assertEqual(edge.cache_hit_count, 0)  # neither fetch was an edge hit

    def test_purge_invalidates_shield_copies(self):
        origin, shield, edge = build(chunk_size=4)
        origin.put("/video", "0123456789AB")
        edge.fetch("/video")
        edge.fetch_range("/video", 0, 11)
        self.assertIn("/video", shield.cache)
        self.assertIn("/video#chunk-0", shield.cache)

        edge.purge("/video")
        self.assertNotIn("/video", shield.cache)
        self.assertNotIn("/video#chunk-0", shield.cache)
        self.assertNotIn("/video#chunk-2", shield.cache)

        # The next fetch revalidates from the origin, not the shield.
        before = origin.fetch_count
        edge.fetch("/video")
        self.assertEqual(origin.fetch_count, before + 1)

    def test_purge_storm_on_uncached_paths_leaves_no_tombstones(self):
        origin, shield, edge = build()
        for i in range(6):
            edge.purge("/never-cached-%d" % i)
        # Nothing was resident, so nothing was tombstoned: a purge
        # storm against uncached paths cannot grow memory.
        self.assertEqual(len(edge.tombstones), 0)
        self.assertEqual(edge.drain_reclaims(), [])

    def test_drain_drops_tombstone_whose_payload_was_evicted(self):
        origin, shield, edge = build(max_entries=2)
        origin.put("/a", "data-a")
        edge.fetch("/a")
        edge.purge("/a")
        self.assertIn("default:/a", edge.tombstones)

        # LRU-evict the tombstoned payload with newer entries.
        origin.put("/b", "data-b")
        origin.put("/c", "data-c")
        edge.fetch("/b")
        edge.fetch("/c")
        self.assertNotIn("default:/a", edge.cache)

        # Drain drops the orphaned tombstone instead of leaking it.
        self.assertEqual(edge.drain_reclaims(), [])
        self.assertEqual(len(edge.tombstones), 0)

    def test_tombstoned_entry_is_never_served_stale(self):
        clock = FakeClock()
        origin, shield, edge = build(clock=clock, ttl=10.0, stale_window=100.0)
        origin.put("/a", "data-a")
        edge.fetch("/a")

        edge.purge("/a")
        shield.cache.clear()
        origin.fail = True
        # Inside the stale window, but a purge means the content must
        # go away: stale-on-error must not resurrect it.
        with self.assertRaises(OriginError):
            edge.fetch("/a")

    def test_payload_stays_resident_until_reclaim_drains(self):
        origin, shield, edge = build()
        origin.put("/a", "data-a")
        edge.fetch("/a")

        edge.purge("/a")
        # Logical delete is instant; the payload is still resident.
        self.assertIn("default:/a", edge.cache)

        reclaimed = edge.drain_reclaims()
        self.assertEqual(reclaimed, ["default:/a"])
        self.assertNotIn("default:/a", edge.cache)

    def test_purge_also_tombstones_chunk_entries(self):
        origin, shield, edge = build(chunk_size=4)
        origin.put("/video", "0123456789AB")
        edge.fetch_range("/video", 0, 11)
        self.assertEqual(origin.range_fetch_count, 3)

        edge.purge("/video")
        shield.cache.clear()
        edge.fetch_range("/video", 0, 11)
        # No chunk was served from the edge after the purge: all three
        # were re-fetched through the shield.
        self.assertEqual(origin.range_fetch_count, 6)

    def test_revalidation_clears_the_tombstone(self):
        origin, shield, edge = build()
        origin.put("/a", "data-a")
        edge.fetch("/a")
        edge.purge("/a")

        edge.fetch("/a")  # revalidates and stores fresh
        self.assertNotIn("default:/a", edge.tombstones)
        edge.fetch("/a")  # now a plain edge hit again
        self.assertEqual(edge.cache_hit_count, 1)


class TestShieldFailover(unittest.TestCase):
    """v3 item 3 (FOLLOW-UPS baseline #2): ordered shield chain."""

    def build_chain(self, **edge_kwargs):
        origin_a = CustomerOrigin()
        origin_b = CustomerOrigin()
        shield_a = OriginShield(origin_a)
        shield_b = OriginShield(origin_b)
        edge = EdgeNode([shield_a, shield_b], **edge_kwargs)
        return origin_a, origin_b, shield_a, shield_b, edge

    def test_primary_error_fails_over_to_secondary(self):
        origin_a, origin_b, _, _, edge = self.build_chain()
        origin_b.put("/a", "data-from-b")
        origin_a.fail = True

        self.assertEqual(edge.fetch("/a"), "data-from-b")
        self.assertEqual(edge.failover_count, 1)
        self.assertEqual(origin_b.fetch_count, 1)

    def test_healthy_primary_never_touches_secondary(self):
        origin_a, origin_b, _, _, edge = self.build_chain()
        origin_a.put("/a", "data-a")

        self.assertEqual(edge.fetch("/a"), "data-a")
        self.assertEqual(edge.failover_count, 0)
        self.assertEqual(origin_b.fetch_count, 0)

    def test_all_shields_down_falls_back_to_stale(self):
        clock = FakeClock()
        origin_a, origin_b, shield_a, shield_b, edge = self.build_chain(
            clock=clock, ttl=10.0)
        origin_a.put("/a", "data-a")

        edge.fetch("/a")
        origin_a.fail = True
        origin_b.fail = True
        # Force both shields' revalidations to reach their (failed)
        # origins instead of serving from their own caches.
        shield_a.cache.clear()
        shield_b.cache.clear()
        clock.advance(11.0)  # past ttl, inside the stale window
        # Both shields error; the v2 stale-on-error policy applies.
        self.assertEqual(edge.fetch("/a"), "data-a")
        self.assertEqual(edge.stale_served_count, 1)

    def test_all_shields_down_without_entry_propagates(self):
        origin_a, origin_b, _, _, edge = self.build_chain()
        origin_a.fail = True
        origin_b.fail = True
        with self.assertRaises(OriginError):
            edge.fetch("/missing")

    def test_fetch_batch_fails_over_to_secondary(self):
        origin_a, origin_b, _, _, edge = self.build_chain()
        origin_b.put("/a", "data-from-b")
        origin_a.fail = True

        results = []
        edge.fetch_batch("/a", 3, results)
        # The batch path fails over through the same chain as fetch:
        # the secondary origin served all three responses.
        self.assertEqual(results, ["data-from-b"] * 3)
        self.assertEqual(edge.failover_count, 1)
        self.assertEqual(origin_b.fetch_count, 1)

    def test_fetch_batch_all_shields_down_propagates(self):
        origin_a, origin_b, _, _, edge = self.build_chain()
        origin_a.fail = True
        origin_b.fail = True
        with self.assertRaises(OriginError):
            edge.fetch_batch("/missing", 2, [])


if __name__ == '__main__':
    unittest.main()
