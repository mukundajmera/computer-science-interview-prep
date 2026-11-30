"""Tests for the distributed cache (AT-99).

v1 tests exercise the real classes: CacheNode (LRU + TTL),
ConsistentHashRouter (MD5 ring), and InMemoryCacheCluster (replica
writes, replica read fallback, delete propagation). The v2/v3 sections
still use the pre-existing dummies; those versions get real cores in
their own tasks.
"""
import sys
import os
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-scaled'))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-distributed'))

from cache_service import (
    CacheNode,
    ConsistentHashRouter,
    InMemoryCacheCluster,
)
from partitioned_cache_service import PartitionedCacheService
from distributed_cache_cluster_service import DistributedCacheClusterService


class FakeClock:
    def __init__(self, start_ms=1_000_000.0):
        self.now_ms = start_ms

    def __call__(self):
        return self.now_ms


class CacheNodeTest(unittest.TestCase):
    def test_set_get_delete_round_trip(self):
        node = CacheNode(capacity=10)
        node.set("foo", "bar", 60)
        self.assertEqual("bar", node.get("foo"))
        self.assertTrue(node.delete("foo"))
        self.assertIsNone(node.get("foo"))
        self.assertFalse(node.delete("foo"))

    def test_lru_evicts_least_recently_used(self):
        node = CacheNode(capacity=2)
        node.set("a", "1", 0)
        node.set("b", "2", 0)
        self.assertEqual("1", node.get("a"))  # touch a -> b is now eldest
        node.set("c", "3", 0)
        self.assertIsNone(node.get("b"))
        self.assertEqual("1", node.get("a"))
        self.assertEqual("3", node.get("c"))

    def test_ttl_expires_entries(self):
        clock = FakeClock()
        node = CacheNode(capacity=10, clock_ms=clock)
        node.set("k", "v", ttl_seconds=10)
        self.assertEqual("v", node.get("k"))
        clock.now_ms += 10_001
        self.assertIsNone(node.get("k"))
        self.assertEqual(0, node.size())

    def test_non_positive_ttl_never_expires(self):
        clock = FakeClock()
        node = CacheNode(capacity=10, clock_ms=clock)
        node.set("k", "v", ttl_seconds=0)
        clock.now_ms += 10**12
        self.assertEqual("v", node.get("k"))


class ConsistentHashRouterTest(unittest.TestCase):
    def test_routing_is_stable_and_replicas_are_distinct(self):
        router = ConsistentHashRouter(vnodes=64)
        for node in ("n1", "n2", "n3"):
            router.add_node(node)
        first = router.route("user:42")
        self.assertEqual(first, router.route("user:42"))
        self.assertIn(first, ("n1", "n2", "n3"))
        replicas = router.route_with_replicas("user:42", 3)
        self.assertEqual(3, len(replicas))
        self.assertEqual(first, replicas[0])
        self.assertEqual(3, len(set(replicas)))  # distinct physical nodes

    def test_removing_a_node_only_remaps_its_keys(self):
        router = ConsistentHashRouter(vnodes=64)
        for node in ("n1", "n2", "n3"):
            router.add_node(node)
        keys = [f"key-{i}" for i in range(200)]
        before = {k: router.route(k) for k in keys}
        removed = router.route("key-0")
        router.remove_node(removed)
        moved = {k: before[k] for k in keys if router.route(k) != before[k]}
        # Only keys that mapped to the removed node should move.
        self.assertTrue(moved)
        self.assertTrue(all(v == removed for v in moved.values()))
        self.assertFalse(router.route_with_replicas("key-0", 3).__contains__(removed))


class InMemoryCacheClusterTest(unittest.TestCase):
    def make_cluster(self):
        return InMemoryCacheCluster(["n1", "n2", "n3"], 2, 100, 64)

    def test_writes_reach_primary_and_replica(self):
        cluster = self.make_cluster()
        cluster.set("k", "v", 60)
        nodes = cluster.nodes_for("k")
        self.assertEqual(2, len(nodes))
        for node_id in nodes:
            self.assertEqual("v", cluster.node(node_id).get("k"))

    def test_read_falls_back_to_replica(self):
        cluster = self.make_cluster()
        cluster.set("k", "v", 60)
        primary = cluster.nodes_for("k")[0]
        cluster.node(primary).delete("k")  # simulate a missed/failed primary copy
        self.assertEqual("v", cluster.get("k"))  # served by the replica

    def test_delete_propagates_to_replicas(self):
        cluster = self.make_cluster()
        cluster.set("k", "v", 60)
        self.assertTrue(cluster.delete("k"))
        for node_id in cluster.nodes_for("k"):
            self.assertIsNone(cluster.node(node_id).get("k"))
        self.assertIsNone(cluster.get("k"))
        self.assertFalse(cluster.delete("k"))


# --- v2/v3 sections: still the pre-existing dummies (real cores are later tasks)
class DummyPartitionedCache(PartitionedCacheService):
    def __init__(self):
        self.replicas = []
        self.rebalanced = False

    def resolve_node_for_key(self, key: str) -> str:
        return f"node-{len(key)}"

    def replicate_write(self, key: str, value: str, ttl_seconds: int) -> None:
        self.replicas.append((key, value))

    def rebalance_range(self, token_range: str, target_node_id: str) -> None:
        self.rebalanced = True


class DummyClusterService(DistributedCacheClusterService):
    def __init__(self):
        self.failed_nodes = []
        self.promoted = []
        self.mitigated_keys = []

    def handle_node_failure(self, node_id: str) -> None:
        self.failed_nodes.append(node_id)

    def promote_replica(self, key_range: str) -> None:
        self.promoted.append(key_range)

    def mitigate_hot_key(self, key: str) -> None:
        self.mitigated_keys.append(key)


def test_v2_scaled_cache():
    pcache = DummyPartitionedCache()
    assert pcache.resolve_node_for_key("key1") == "node-4"

    pcache.replicate_write("key2", "val2", 120)
    assert len(pcache.replicas) == 1
    assert pcache.replicas[0] == ("key2", "val2")

    pcache.rebalance_range("0-100", "node-2")
    assert pcache.rebalanced is True


def test_v3_distributed_cluster():
    cluster = DummyClusterService()

    cluster.handle_node_failure("node-fail")
    assert "node-fail" in cluster.failed_nodes

    cluster.promote_replica("100-200")
    assert "100-200" in cluster.promoted

    cluster.mitigate_hot_key("hot_key_1")
    assert "hot_key_1" in cluster.mitigated_keys


if __name__ == "__main__":
    unittest.main()
