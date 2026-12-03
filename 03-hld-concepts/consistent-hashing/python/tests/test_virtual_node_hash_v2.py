"""Tests for Consistent Hashing v2 Realistic: the VirtualNodeConsistentHash
track. The unmarked test_consistent_hash.py covers vnode creation,
distribution and replication happy paths; this marker-named suite pins
empty-ring behavior, no-op mutations, weight accounting, wrap-around
and replica-count capping."""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))
sys.modules.pop('virtual_node_hash', None)

from virtual_node_hash import VirtualNodeConsistentHash


class TestV2EmptyAndNoOps(unittest.TestCase):
    def test_empty_ring_returns_none_and_empty_list(self):
        ch = VirtualNodeConsistentHash(default_vnodes=10)
        self.assertIsNone(ch.get_server("key"))
        self.assertEqual(ch.get_servers("key", 3), [])

    def test_duplicate_add_is_a_noop(self):
        ch = VirtualNodeConsistentHash(default_vnodes=10)
        ch.add_server("a")
        count = ch.virtual_node_count
        ch.add_server("a")
        ch.add_server("a", weight=5)  # still a no-op: server exists
        self.assertEqual(ch.virtual_node_count, count)
        self.assertEqual(ch.server_count, 1)

    def test_remove_unknown_server_is_a_noop(self):
        ch = VirtualNodeConsistentHash(default_vnodes=10)
        ch.add_server("a")
        ch.remove_server("ghost")
        self.assertEqual(ch.virtual_node_count, 10)
        self.assertEqual(ch.server_count, 1)

    def test_removing_only_server_empties_the_ring(self):
        ch = VirtualNodeConsistentHash(default_vnodes=10)
        ch.add_server("a")
        ch.remove_server("a")
        self.assertEqual(ch.virtual_node_count, 0)
        self.assertIsNone(ch.get_server("key"))


class TestV2WeightsAndWraparound(unittest.TestCase):
    def test_weight_multiplies_virtual_nodes(self):
        ch = VirtualNodeConsistentHash(default_vnodes=10)
        ch.add_server("a", weight=3)
        self.assertEqual(ch.virtual_node_count, 30)
        ch.remove_server("a")
        self.assertEqual(ch.virtual_node_count, 0)

    def test_wraparound_maps_to_the_first_ring_point(self):
        ch = VirtualNodeConsistentHash(default_vnodes=10)
        ch.add_server("a")
        ch.add_server("b")
        max_point = max(ch._ring_map.keys())
        # find a key hashing past the last point on the ring
        key = None
        for i in range(100000):
            candidate = f"wrap-{i}"
            if ch._hash(candidate) > max_point:
                key = candidate
                break
        self.assertIsNotNone(key, "no wrap-around key found in 100000 tries")
        first_point = min(ch._ring_map.keys())
        self.assertEqual(ch.get_server(key), ch._ring_map[first_point])


class TestV2ReplicaCapping(unittest.TestCase):
    def test_get_servers_capped_at_server_count(self):
        ch = VirtualNodeConsistentHash(default_vnodes=20)
        ch.add_server("a")
        ch.add_server("b")
        servers = ch.get_servers("key", 5)
        self.assertEqual(len(servers), 2)
        self.assertEqual(len(set(servers)), 2)

    def test_get_servers_always_returns_distinct_servers(self):
        ch = VirtualNodeConsistentHash(default_vnodes=20)
        ch.add_server("a")
        ch.add_server("b")
        # over many keys the walk must never repeat a server
        for i in range(200):
            servers = ch.get_servers(f"dist-{i}", 2)
            self.assertEqual(len(servers), len(set(servers)),
                             f"duplicate server for key dist-{i}: {servers}")

    def test_get_servers_count_zero_returns_empty(self):
        ch = VirtualNodeConsistentHash(default_vnodes=20)
        ch.add_server("a")
        self.assertEqual(ch.get_servers("key", 0), [])


if __name__ == "__main__":
    unittest.main()
