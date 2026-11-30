import os
import sys
import threading
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from snapshot_store import SnapshotFlagStore

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from evaluation_context import EvaluationContext
from evaluation_strategy import BooleanStrategy


class TestSnapshotFlagStoreV3(unittest.TestCase):
    def setUp(self):
        self.store = SnapshotFlagStore()
        self.context = EvaluationContext(user_id="user-1")

    def test_snapshot_is_lock_free_point_in_time_view(self):
        self.store.set_flag("a", BooleanStrategy(True))
        before = self.store.snapshot()
        self.store.set_flag("b", BooleanStrategy(True))
        # The taken snapshot is a stable point-in-time view: it never sees the later write.
        self.assertIsNone(before.get_flag("b"))
        self.assertEqual(1, before.size())
        self.assertIsNotNone(self.store.snapshot().get_flag("b"))

    def test_snapshot_map_is_immutable(self):
        self.store.set_flag("a", BooleanStrategy(True))
        with self.assertRaises(TypeError):
            self.store.snapshot().as_map()["x"] = None

    def test_versions_bump_monotonically_per_write(self):
        self.store.set_flag("a", BooleanStrategy(True))
        self.store.set_flag("a", BooleanStrategy(False))
        self.store.set_flag("b", BooleanStrategy(True))
        self.assertEqual(3, self.store.current_version())
        self.assertEqual(2, self.store.snapshot().get_flag("a").version)

    def test_watcher_polls_changes_since_watermark_in_order(self):
        self.store.register_watch("w1", self.store.current_version())
        self.store.set_flag("a", BooleanStrategy(True))
        self.store.set_flag("b", BooleanStrategy(False))
        changes = self.store.poll("w1")
        self.assertEqual(2, len(changes))
        self.assertEqual("a", changes[0].flag_key)
        self.assertEqual("b", changes[1].flag_key)
        self.assertEqual([], self.store.poll("w1"))  # watermark advanced

    def test_watcher_watermarks_are_independent(self):
        self.store.set_flag("a", BooleanStrategy(True))
        self.store.register_watch("early", 0)
        self.store.register_watch("late", self.store.current_version())
        self.store.set_flag("b", BooleanStrategy(True))
        self.assertEqual(2, len(self.store.poll("early")))  # sees both writes
        self.assertEqual(1, len(self.store.poll("late")))   # sees only b

    def test_removal_is_a_versioned_change(self):
        self.store.set_flag("a", BooleanStrategy(True))
        self.store.register_watch("w", 0)
        self.assertTrue(self.store.remove_flag("a"))
        self.assertFalse(self.store.remove_flag("a"))  # already gone
        changes = self.store.poll("w")
        self.assertEqual(2, len(changes))
        self.assertTrue(changes[1].removed)
        self.assertFalse(self.store.snapshot().evaluate("a", self.context, False))  # default on missing

    def test_evaluate_reads_through_snapshot(self):
        self.store.set_flag("on", BooleanStrategy(True))
        self.store.set_flag("off", BooleanStrategy(False))
        snap = self.store.snapshot()
        self.assertTrue(snap.evaluate("on", self.context, False))
        self.assertFalse(snap.evaluate("off", self.context, True))
        self.assertTrue(snap.evaluate("missing", self.context, True))  # default

    def test_concurrent_readers_see_consistent_snapshots(self):
        self.store.set_flag("a", BooleanStrategy(True))
        ok = [True]

        def reader():
            for _ in range(1000):
                snap = self.store.snapshot()
                if snap.version >= 1 and not snap.evaluate("a", self.context, False):
                    ok[0] = False  # a versioned snapshot must be self-consistent

        readers = [threading.Thread(target=reader) for _ in range(8)]
        for r in readers:
            r.start()
        for j in range(50):
            self.store.set_flag(f"w{j}", BooleanStrategy(True))
        for r in readers:
            r.join()
        self.assertTrue(ok[0])
        self.assertEqual(51, self.store.current_version())


if __name__ == '__main__':
    unittest.main()
