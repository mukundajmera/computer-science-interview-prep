import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-scaled'))

from kv_store_v2 import HashRing


class TestKVStoreV2(unittest.TestCase):
    def test_add_node(self):
        ring = HashRing()
        ring.add_node("node1")
        self.assertEqual(len(ring.nodes), 1)

    def test_get_node(self):
        ring = HashRing()
        ring.add_node("node1")
        self.assertEqual(ring.get_node("key1"), "node1")

    def test_multiple_nodes(self):
        ring = HashRing()
        ring.add_node("node1")
        ring.add_node("node2")
        ring.add_node("node3")
        nodes = set([ring.get_node(f"k{i}") for i in range(100)])
        self.assertTrue(len(nodes) > 1)

    def test_remove_node(self):
        ring = HashRing()
        ring.add_node("node1")
        ring.add_node("node2")
        ring.remove_node("node1")
        self.assertEqual(ring.get_node("key1"), "node2")

    def test_vnodes(self):
        ring = HashRing(replicas=5)
        ring.add_node("n1")
        self.assertEqual(len(ring.ring), 5)

    def test_empty_ring(self):
        ring = HashRing()
        self.assertIsNone(ring.get_node("k1"))


if __name__ == '__main__':
    unittest.main()
