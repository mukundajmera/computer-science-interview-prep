"""Tests for CDN v2 Realistic: the GeographicCDN track. The unmarked
test_cdn.py covers routing, shield caching and global purge happy
paths; this marker-named suite pins routing fallbacks, case handling,
empty-content caching and per-edge purge semantics."""
import os
import sys
import time
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))
sys.modules.pop('geographic_cdn', None)

from geographic_cdn import GeographicCDN


def counting_origin(content="body"):
    calls = [0]

    def origin(url):
        calls[0] += 1
        return content

    return origin, calls


class TestV2RoutingEdges(unittest.TestCase):
    def test_unknown_region_defaults_to_us_east(self):
        cdn = GeographicCDN(lambda u: "c", 60, 30)
        self.assertEqual(cdn.route_to_edge("atlantis").name, "us-east")

    def test_region_matching_is_case_insensitive(self):
        # python v2 lowercases the region before matching (java v2 does
        # not; pinned there and logged as a cross-language finding)
        cdn = GeographicCDN(lambda u: "c", 60, 30)
        self.assertEqual(cdn.route_to_edge("JAPAN").name, "asia-east")
        self.assertEqual(cdn.route_to_edge("Germany").name, "eu-west")


class TestV2CachingEdges(unittest.TestCase):
    def test_empty_content_is_not_cached(self):
        # python v2 guards with `if content:` so an empty-string body
        # is fetched from the origin every time (java v2 caches it)
        origin, calls = counting_origin("")
        cdn = GeographicCDN(origin, 60, 30)
        cdn.fetch("japan", "/empty")
        cdn.fetch("japan", "/empty")
        self.assertEqual(calls[0], 2)

    def test_expired_edge_entry_is_served_from_shield(self):
        origin, calls = counting_origin("video")
        cdn = GeographicCDN(origin, shield_ttl_seconds=60, edge_ttl_seconds=1)
        first = cdn.fetch("japan", "/v.mp4")
        self.assertEqual(first.source, "origin")
        time.sleep(1.2)  # edge entry expires; shield (60s) stays fresh
        second = cdn.fetch("japan", "/v.mp4")
        self.assertEqual(calls[0], 1)  # no new origin call
        self.assertEqual(second.source, "shield (cache)")

    def test_purging_one_edge_keeps_the_shield_copy(self):
        origin, calls = counting_origin("video")
        cdn = GeographicCDN(origin, 60, 30)
        cdn.fetch("japan", "/v.mp4")
        cdn._edges["asia-east"].purge("/v.mp4")
        second = cdn.fetch("japan", "/v.mp4")
        self.assertEqual(calls[0], 1)  # shield still serves it
        self.assertEqual(second.source, "shield (cache)")

    def test_fetch_result_source_strings(self):
        cdn = GeographicCDN(lambda u: "c", 60, 30)
        cold = cdn.fetch("japan", "/a")
        self.assertEqual(cold.source, "origin")
        self.assertEqual(cold.served_by, "asia-east")
        warm = cdn.fetch("japan", "/a")
        self.assertEqual(warm.source, "asia-east (cache)")
        other_edge = cdn.fetch("germany", "/a")
        self.assertEqual(other_edge.source, "shield (cache)")


if __name__ == "__main__":
    unittest.main()
