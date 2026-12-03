"""Tests for Consistent Hashing v3 Production: the ProductionConsistentHash
track. The unmarked test_consistent_hash.py covers replication, fewer-
nodes failover and happy-path metrics; this marker-named suite pins
empty-ring and health behavior, request accounting, bounded-load
skipping and rebalance metrics."""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))
sys.modules.pop('production_hash', None)

from production_hash import ProductionConsistentHash


class TestV3EmptyRing(unittest.TestCase):
    def test_empty_ring_lookup_is_none_and_get_nodes_empty(self):
        ch = ProductionConsistentHash(default_vnodes=10, replication_factor=2)
        self.assertIsNone(ch.lookup("key"))
        self.assertEqual(ch.get_nodes("key"), [])

    def test_lookup_on_empty_ring_still_counts_as_a_lookup(self):
        ch = ProductionConsistentHash(default_vnodes=10, replication_factor=1)
        ch.lookup("key")
        self.assertEqual(ch.metrics.lookups, 1)

    def test_replication_factor_zero_returns_none(self):
        ch = ProductionConsistentHash(default_vnodes=10, replication_factor=0)
        ch.add_node("a")
        self.assertIsNone(ch.lookup("key"))
        self.assertEqual(ch.get_nodes("key"), [])


class TestV3Health(unittest.TestCase):
    def test_unhealthy_node_is_skipped(self):
        ch = ProductionConsistentHash(default_vnodes=50, replication_factor=1)
        ch.add_node("a")
        ch.add_node("b")
        ch.set_node_health("a", False)
        for i in range(20):
            result = ch.lookup(f"key-{i}")
            self.assertEqual(result.primary_node, "b")

    def test_all_unhealthy_returns_none(self):
        ch = ProductionConsistentHash(default_vnodes=10, replication_factor=1)
        ch.add_node("a")
        ch.set_node_health("a", False)
        self.assertIsNone(ch.lookup("key"))
        self.assertEqual(ch.get_nodes("key"), [])

    def test_recovered_node_serves_again(self):
        ch = ProductionConsistentHash(default_vnodes=50, replication_factor=1)
        ch.add_node("a")
        ch.set_node_health("a", False)
        self.assertIsNone(ch.lookup("key"))
        ch.set_node_health("a", True)
        self.assertEqual(ch.lookup("key").primary_node, "a")


class TestV3RequestAccounting(unittest.TestCase):
    def test_distribution_counts_match_selections(self):
        ch = ProductionConsistentHash(default_vnodes=50, replication_factor=2)
        ch.add_node("a")
        ch.add_node("b")
        ch.add_node("c")
        for i in range(50):
            ch.lookup(f"key-{i}")
        dist = ch.get_distribution()
        # 50 lookups x 2 selections each
        self.assertEqual(sum(dist.values()), 100)


class TestV3BoundedLoad(unittest.TestCase):
    def test_hot_node_is_skipped_once_over_the_bound(self):
        ch = ProductionConsistentHash(default_vnodes=50, replication_factor=1, load_factor=2.0)
        ch.add_node("a")
        ch.add_node("b")
        # find a key whose natural primary is a
        key = None
        for i in range(100000):
            candidate = f"hot-{i}"
            probe = ProductionConsistentHash(default_vnodes=50, replication_factor=1)
            probe.add_node("a")
            probe.add_node("b")
            if probe.lookup(candidate).primary_node == "a":
                key = candidate
                break
        self.assertIsNotNone(key)
        # inflate a's request count past the bound: total 100, avg 50,
        # bound 50 * 2.0 = 100, and 100 < 100 is false -> a is skipped
        ch._nodes["a"].request_count = 100
        self.assertEqual(ch.lookup(key).primary_node, "b")
        # b now has 1 request: avg 50.5, bound 101 -> a is allowed again
        self.assertEqual(ch.lookup(key).primary_node, "a")


class TestV3RebalanceMetrics(unittest.TestCase):
    def test_noop_mutations_do_not_record_rebalances(self):
        ch = ProductionConsistentHash(default_vnodes=10, replication_factor=1)
        ch.add_node("a")
        self.assertEqual(ch.metrics.rebalance_count, 1)
        ch.add_node("a")       # duplicate: no-op
        self.assertEqual(ch.metrics.rebalance_count, 1)
        ch.remove_node("ghost")  # unknown: no-op
        self.assertEqual(ch.metrics.rebalance_count, 1)
        ch.remove_node("a")
        self.assertEqual(ch.metrics.rebalance_count, 2)


if __name__ == "__main__":
    unittest.main()
