import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-distributed'))

from kv_store_v3 import QuorumSystem, VectorClock


class TestKVStoreV3(unittest.TestCase):
    def test_vector_clock_increment(self):
        vc = VectorClock()
        vc.increment("n1")
        self.assertEqual(vc.clock["n1"], 1)

    def test_vector_clock_merge(self):
        vc1 = VectorClock({"n1": 1})
        vc2 = VectorClock({"n2": 2})
        vc1.merge(vc2)
        self.assertEqual(vc1.clock, {"n1": 1, "n2": 2})

    def test_quorum_put_get(self):
        qs = QuorumSystem(["n1", "n2", "n3"])
        self.assertTrue(qs.put("k1", "v1", "n1"))
        res = qs.get("k1")
        self.assertIsNotNone(res)
        self.assertEqual(res[0], "v1")

    def test_quorum_node_down(self):
        qs = QuorumSystem(["n1", "n2", "n3"], w=2, r=2)
        qs.nodes["n3"].is_down = True
        self.assertTrue(qs.put("k1", "v1", "n1"))  # Should still succeed (w=2)
        res = qs.get("k1")
        self.assertIsNotNone(res)
        self.assertEqual(res[0], "v1")

    def test_conflict_resolution(self):
        qs = QuorumSystem(["n1", "n2", "n3"])
        vc1 = VectorClock({"n1": 1})
        vc2 = VectorClock({"n1": 1, "n2": 1})
        qs.nodes["n1"].store["k1"] = ("v1", vc1)
        qs.nodes["n2"].store["k1"] = ("v2", vc2)
        # qs.get should resolve to v2 since vc1 <= vc2
        res = qs.get("k1")
        self.assertIsNotNone(res)
        self.assertEqual(res[0], "v2")

    def test_hinted_handoff(self):
        qs = QuorumSystem(["n1", "n2", "n3", "n4"], n=3, w=3)
        qs.nodes["n3"].is_down = True
        qs.nodes["n4"].is_down = True
        qs.put("k1", "v1", "n1")
        self.assertTrue(len(qs.nodes["n1"].hinted) > 0)


if __name__ == '__main__':
    unittest.main()
