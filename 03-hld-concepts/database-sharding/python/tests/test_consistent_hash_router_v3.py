"""Tests for the v3-production consistent hash shard router.

Pins deterministic md5 routing, shard add/remove semantics, replication
placement across distinct healthy shards, read failover past unhealthy
replicas, and minimal key movement on removal. All configs keep
replication_factor <= healthy shard count: with fewer healthy shards than
the factor, get_shards_for_replication never terminates (see findings log),
so no test exercises that state.
"""

import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))

from consistent_hash_router import ConsistentHashShardRouter


def make_router(replication_factor=1):
    router = ConsistentHashShardRouter(virtual_nodes_per_shard=100,
                                       replication_factor=replication_factor)
    for shard in ("shard-a", "shard-b", "shard-c"):
        router.add_shard(shard)
    return router


class TestConsistentHashShardRouterV3(unittest.TestCase):
    def test_routing_is_deterministic_and_consistent(self):
        router = make_router()
        # md5-based hashing: same key, same shard, every process.
        first = router.get_shard_for_key("user-123")
        # Hardcoded expectation pins the md5-based hash itself: with the
        # test config (3 shards x 100 vnodes) "user-123" routes to shard-c.
        self.assertEqual(first, "shard-c")
        self.assertEqual(router.get_shard_for_key("user-123"), first)
        # A freshly built identical router agrees (no per-process randomness).
        self.assertEqual(make_router().get_shard_for_key("user-123"), first)

    def test_key_past_last_vnode_wraps_to_first_ring_entry(self):
        router = make_router()
        # "probe-1999" hashes to 4291547884, past the highest vnode position
        # (4290391824) in this config, so routing must wrap to the ring's
        # first entry (shard-c). Deleting the wrap dies with IndexError.
        self.assertEqual(router._hash("probe-1999"), 4291547884)
        self.assertGreater(router._hash("probe-1999"), max(router.ring.keys()))
        first_entry = router.ring[min(router.ring.keys())]
        self.assertEqual(first_entry.shard_id, "shard-c")
        self.assertEqual(router.get_shard_for_key("probe-1999"), "shard-c")

    def test_add_duplicate_and_remove_unknown_raise(self):
        router = make_router()
        with self.assertRaises(ValueError):
            router.add_shard("shard-a")
        with self.assertRaises(ValueError):
            router.remove_shard("no-such-shard")

    def test_empty_ring_errors_and_replication_list(self):
        router = ConsistentHashShardRouter(virtual_nodes_per_shard=10, replication_factor=1)
        with self.assertRaises(RuntimeError):
            router.get_shard_for_key("k")
        # Pinned as current behavior: replication lookup on an empty ring
        # returns [] instead of raising, and put() then raises.
        self.assertEqual(router.get_shards_for_replication("k"), [])
        with self.assertRaises(RuntimeError):
            router.put("k", {"v": 1})

    def test_replication_writes_to_distinct_shards_and_reads_fail_over(self):
        router = make_router(replication_factor=2)
        router.put("k", {"v": 1})
        replicas = router.get_shards_for_replication("k")
        self.assertEqual(len(replicas), 2)
        self.assertEqual(len(set(replicas)), 2)

        # Kill the first replica in line and poison its copy: reads must
        # skip it and fail over to the second replica.
        router.mark_shard_unhealthy(replicas[0])
        router.shards[replicas[0]].put("k", {"v": "poison"})
        self.assertEqual(router.get("k"), {"v": 1})
        healthy = router.get_shards_for_replication("k")
        self.assertNotIn(replicas[0], healthy)

    def test_remove_shard_returns_its_data_and_moves_minimum(self):
        router = make_router()
        keys = ["key-%d" % i for i in range(200)]
        for key in keys:
            router.put(key, {"k": key})

        before = {key: router.get_shard_for_key(key) for key in keys}
        victims = [key for key, shard in before.items() if shard == "shard-b"]
        moved = router.remove_shard("shard-b")
        self.assertEqual(set(moved.keys()), set(victims))
        with self.assertRaises(ValueError):
            router.remove_shard("shard-b")

        # Keys that were NOT on shard-b keep their shard (minimal movement).
        for key in keys:
            if key not in victims:
                self.assertEqual(router.get_shard_for_key(key), before[key])
        self.assertGreater(len(victims), 0)
        self.assertLess(len(victims), len(keys))


if __name__ == "__main__":
    unittest.main()
