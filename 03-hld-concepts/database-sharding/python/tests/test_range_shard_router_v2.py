"""Tests for the v2-realistic range shard router.

Pins range routing boundaries, the uncovered-key error, health gating on
writes (and its current absence on reads and range queries), and cross-shard
range queries.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))

from range_shard_router import RangeShardRouter


def make_router():
    router = RangeShardRouter()
    router.add_shard("shard_1", 0, 1000)
    router.add_shard("shard_2", 1000, 2000)
    router.add_shard("shard_3", 2000, 3000)
    return router


class TestRangeShardRouterV2(unittest.TestCase):
    def test_range_boundaries_are_start_inclusive_end_exclusive(self):
        router = make_router()
        self.assertEqual(router.route_to_shard(0).shard_id, "shard_1")
        self.assertEqual(router.route_to_shard(999).shard_id, "shard_1")
        self.assertEqual(router.route_to_shard(1000).shard_id, "shard_2")
        self.assertEqual(router.route_to_shard(2999).shard_id, "shard_3")

    def test_uncovered_key_raises_value_error(self):
        router = make_router()
        with self.assertRaises(ValueError):
            router.route_to_shard(3000)
        with self.assertRaises(ValueError):
            router.route_to_shard(-1)

    def test_put_to_unhealthy_shard_raises_but_get_still_reads(self):
        # Pinned as current behavior: put() is health-gated, get() is not.
        router = make_router()
        router.put(500, {"name": "before"})
        router.mark_shard_unhealthy("shard_1")
        with self.assertRaises(RuntimeError):
            router.put(501, {"name": "after"})
        self.assertEqual(router.get(500), {"name": "before"})
        # Recovery: healthy again, puts work.
        router.mark_shard_healthy("shard_1")
        router.put(501, {"name": "after"})
        self.assertEqual(router.get(501), {"name": "after"})

    def test_range_query_spans_shards_and_includes_unhealthy(self):
        router = make_router()
        router.put(500, {"k": 500})
        router.put(1500, {"k": 1500})
        router.put(2500, {"k": 2500})
        router.mark_shard_unhealthy("shard_2")

        results = router.range_query(400, 2600)
        self.assertEqual(sorted(r["k"] for r in results), [500, 1500, 2500])

        # Query range boundaries are also start-inclusive, end-exclusive.
        self.assertEqual(router.range_query(1500, 1501), [{"k": 1500}])
        self.assertEqual(router.range_query(1000, 1001), [])

    def test_mark_unknown_shard_is_a_silent_noop(self):
        router = make_router()
        router.mark_shard_unhealthy("no-such-shard")
        router.mark_shard_healthy("no-such-shard")
        router.put(500, {"k": 500})
        self.assertEqual(router.get(500), {"k": 500})


if __name__ == "__main__":
    unittest.main()
