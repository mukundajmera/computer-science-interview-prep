"""Tests for CDN v3 Production: the ProductionCDN track. The unmarked
test_cdn.py covers cache-control parsing, no-cache, wildcard purge and
metrics happy paths; this marker-named suite pins edge-only metrics,
no-store accounting, stale-while-revalidate, parsing quirks and purge
reporting. Every CDN instance is shut down."""
import os
import sys
import time
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))
sys.modules.pop('production_cdn', None)

from production_cdn import CacheControl, ProductionCDN


class TestV3MetricsAccounting(unittest.TestCase):
    def test_metrics_count_edge_requests_only(self):
        # hits/misses are recorded only on edge nodes (parent != None);
        # shield traffic is invisible to the metrics
        cdn = ProductionCDN(lambda u: "c")
        cdn.fetch("japan", "/a", {})    # asia-east miss (shield miss not counted)
        cdn.fetch("germany", "/a", {})  # eu-west miss (shield hit not counted)
        cdn.fetch("japan", "/a", {})    # asia-east hit
        self.assertEqual(cdn.metrics._misses, 2)
        self.assertEqual(cdn.metrics._hits, 1)
        self.assertAlmostEqual(cdn.metrics.hit_rate, 100.0 / 3, places=1)
        cdn.shutdown()

    def test_no_store_bypasses_cache_and_hit_miss_metrics(self):
        calls = [0]

        def origin(url):
            calls[0] += 1
            return "c"

        cdn = ProductionCDN(origin)
        headers = {"Cache-Control": "no-store"}
        cdn.fetch("japan", "/a", headers)
        cdn.fetch("japan", "/a", headers)
        self.assertEqual(calls[0], 2)  # never cached
        # no-store returns before the hit/miss recording
        self.assertEqual(cdn.metrics._hits + cdn.metrics._misses, 0)
        self.assertEqual(cdn.metrics.hit_rate, 0.0)
        cdn.shutdown()

    def test_no_cache_on_fresh_entry_records_a_miss(self):
        calls = [0]

        def origin(url):
            calls[0] += 1
            return "c"

        cdn = ProductionCDN(origin)
        cdn.fetch("japan", "/a", {})  # miss
        cdn.fetch("japan", "/a", {"Cache-Control": "no-cache"})  # bypasses hit
        self.assertEqual(calls[0], 2)
        self.assertEqual(cdn.metrics._misses, 2)
        cdn.shutdown()


class TestV3StaleWhileRevalidate(unittest.TestCase):
    def test_stale_entry_is_served_while_revalidating(self):
        calls = [0]

        def origin(url):
            calls[0] += 1
            return f"v{calls[0]}"

        cdn = ProductionCDN(origin)
        headers = {"Cache-Control": "max-age=0, stale-while-revalidate=60"}
        cold = cdn.fetch("japan", "/a", headers)
        self.assertEqual(cold.content, "v1")
        self.assertFalse(cold.cache_hit)
        # max-age 0 makes the entry stale immediately; the next fetch
        # serves the stale copy and revalidates in the background
        stale = cdn.fetch("japan", "/a", headers)
        self.assertTrue(stale.cache_hit)
        self.assertEqual(stale.source, "asia-east (stale)")
        self.assertEqual(stale.content, "v1")
        # wait for the shield's background revalidation to reach origin
        deadline = time.time() + 5
        while calls[0] < 2 and time.time() < deadline:
            time.sleep(0.05)
        self.assertEqual(calls[0], 2)
        # stale-stacking: the edge's revalidation read the shield BEFORE
        # the shield's own revalidation landed, so the edge still holds
        # v1; this fetch serves v1 again and revalidates from the
        # now-fresher shield (pinned current behavior, logged finding)
        still_stale = cdn.fetch("japan", "/a", headers)
        self.assertEqual(still_stale.content, "v1")
        # the edge converges to v2 on a later cycle
        deadline = time.time() + 5
        refreshed = None
        while time.time() < deadline:
            refreshed = cdn.fetch("japan", "/a", headers)
            if refreshed.content == "v2":
                break
            time.sleep(0.05)
        self.assertEqual(refreshed.content, "v2")
        cdn.shutdown()


class TestV3CacheControlParsing(unittest.TestCase):
    def test_default_max_age_is_3600(self):
        self.assertEqual(CacheControl.parse(None).max_age_seconds, 3600)
        self.assertEqual(CacheControl.parse("no-cache").max_age_seconds, 3600)

    def test_malformed_max_age_falls_back_to_default(self):
        # python regex simply does not match; java throws (pinned there)
        self.assertEqual(CacheControl.parse("max-age=abc").max_age_seconds, 3600)

    def test_directive_matching_is_case_sensitive(self):
        # "No-Cache" is NOT honored; real CDNs parse case-insensitively.
        # pinned as current behavior in both languages
        self.assertFalse(CacheControl.parse("No-Cache").no_cache)

    def test_max_age_regex_matches_substrings(self):
        # current behavior: the regex also fires inside "smax-age=";
        # pinned as observed (java's split-based parse matches too)
        self.assertEqual(CacheControl.parse("smax-age=300").max_age_seconds, 300)


class TestV3RoutingAndPurge(unittest.TestCase):
    def test_v3_routing_adds_west_and_asia_south(self):
        cdn = ProductionCDN(lambda u: "c")
        self.assertEqual(cdn._route_to_edge("west").name, "us-west")
        self.assertEqual(cdn._route_to_edge("india").name, "asia-south")
        self.assertEqual(cdn._route_to_edge("INDIA").name, "asia-south")
        cdn.shutdown()

    def test_purge_reports_all_nodes_even_without_matches(self):
        cdn = ProductionCDN(lambda u: "c")
        result = cdn.purge("/nothing-matches-*").result()
        self.assertEqual(result.nodes_affected, 7)  # 6 edges + shield
        self.assertEqual(cdn.metrics._purges, 1)
        cdn.shutdown()

    def test_warm_cache_warms_every_edge_once(self):
        calls = [0]

        def origin(url):
            calls[0] += 1
            return "c"

        cdn = ProductionCDN(origin)
        cdn.warm_cache("/asset.js").result()
        self.assertEqual(calls[0], 1)  # shield fetches once for all edges
        self.assertTrue(cdn.fetch("japan", "/asset.js", {}).cache_hit)
        self.assertTrue(cdn.fetch("india", "/asset.js", {}).cache_hit)
        cdn.shutdown()


if __name__ == "__main__":
    unittest.main()
