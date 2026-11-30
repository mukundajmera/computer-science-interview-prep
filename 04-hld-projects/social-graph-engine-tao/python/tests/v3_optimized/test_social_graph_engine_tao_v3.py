import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'v3_optimized'))

from social_graph_engine_tao_v3 import Association, GraphEngine, TimeOrderedIndex


def edge(id1, id2, ts):
    return Association(id1, 1, id2, ts, f"d{id2}")


class TestSocialGraphEngineTaoV3(unittest.TestCase):
    def test_index_range_boundaries_inclusive(self):
        index = TimeOrderedIndex()
        for ts in range(5, 11):
            index.add(edge(1, ts, ts))
        out = index.range(6, 9)
        self.assertEqual(4, len(out))
        self.assertEqual(9, out[0].timestamp)  # newest first
        self.assertEqual(6, out[3].timestamp)

    def test_index_large_list_correctness(self):
        index = TimeOrderedIndex()
        for i in range(1000):
            index.add(edge(1, i, i))  # ascending insert
        out = index.range(100, 199)
        self.assertEqual(100, len(out))
        for i, e in enumerate(out):
            self.assertEqual(199 - i, e.timestamp)

    def test_timestamp_ties_order_by_id2_desc(self):
        index = TimeOrderedIndex()
        index.add(edge(1, 7, 50))
        index.add(edge(1, 9, 50))
        index.add(edge(1, 8, 50))
        out = index.range(50, 50)
        self.assertEqual(3, len(out))
        self.assertEqual(9, out[0].id2)
        self.assertEqual(7, out[2].id2)

    def test_follower_serves_then_invalidates_on_write(self):
        engine = GraphEngine()
        engine.follower.add_association(edge(1, 1, 100))
        self.assertEqual(1, len(engine.follower.get_associations(1, 1)))
        self.assertEqual(1, engine.follower.cached_lists())
        engine.follower.add_association(edge(1, 2, 200))  # live bus invalidates follower
        out = engine.follower.get_associations(1, 1)
        self.assertEqual(2, len(out))
        self.assertEqual(200, out[0].timestamp)

    def test_bus_lag_serves_stale_then_reconnect_flushes(self):
        engine = GraphEngine()
        engine.follower.add_association(edge(1, 1, 100))
        engine.follower.get_associations(1, 1)  # fill follower cache
        engine.follower.set_bus_live(False)
        engine.leader.add_association(edge(1, 2, 200))  # event queued, not delivered
        self.assertEqual(1, len(engine.follower.get_associations(1, 1)))  # stale copy
        delivered = engine.reconnect_bus()
        self.assertEqual(1, delivered)
        self.assertEqual(2, len(engine.follower.get_associations(1, 1)))

    def test_supernode_range_spans_buckets(self):
        engine = GraphEngine()
        for id2 in range(50):
            engine.leader.add_association(edge(1000, id2, 1000 + id2))
        out = engine.leader.assoc_range(1000, 1, 1010, 1029)
        self.assertEqual(20, len(out))
        self.assertEqual(1029, out[0].timestamp)
        self.assertEqual(50, engine.leader.assoc_count(1000, 1))

    def test_delete_removes_from_index_and_follower_after_invalidation(self):
        engine = GraphEngine()
        engine.follower.add_association(edge(1, 1, 100))
        engine.follower.add_association(edge(1, 2, 200))
        engine.follower.get_associations(1, 1)
        engine.follower.delete_association(1, 1, 2)
        self.assertEqual(1, len(engine.follower.get_associations(1, 1)))
        self.assertEqual(1, len(engine.follower.assoc_range(1, 1, 0, 1000)))
        self.assertEqual(0, len(engine.follower.assoc_range(1, 1, 150, 250)))


if __name__ == '__main__':
    unittest.main()
