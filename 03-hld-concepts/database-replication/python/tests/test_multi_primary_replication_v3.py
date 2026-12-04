"""Tests for the v3-production multi-primary replication.

Pins last-write-wins conflict resolution, stale-write rejection, conflict
counting, and node-index validation, driving nodes directly where the async
executor would make outcomes racy.
"""

import os
import sys
import time
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))

from multi_primary_replication import (
    LastWriteWinsResolver,
    MultiPrimaryReplication,
    PrimaryNode,
    VersionedValue,
)


class TestMultiPrimaryReplicationV3(unittest.TestCase):
    def tearDown(self):
        db = getattr(self, "db", None)
        if db is not None:
            db.shutdown()

    def test_write_and_read_invalid_node_index_raise(self):
        self.db = MultiPrimaryReplication(node_count=2, replication_delay_ms=0)
        for bad in (-1, 2):
            with self.assertRaises(ValueError):
                self.db.write(bad, "k", "v")
            with self.assertRaises(ValueError):
                self.db.read(bad, "k")

    def test_last_write_wins_across_primaries(self):
        self.db = MultiPrimaryReplication(node_count=2, replication_delay_ms=20)
        self.db.write(0, "k", "older")
        time.sleep(0.05)
        self.db.write(1, "k", "newer")
        deadline = time.time() + 5.0
        while time.time() < deadline:
            if self.db.read(0, "k") == "newer" and self.db.read(1, "k") == "newer":
                break
            time.sleep(0.05)
        self.assertEqual(self.db.read(0, "k"), "newer")
        self.assertEqual(self.db.read(1, "k"), "newer")

    def test_resolver_tie_goes_to_first_argument(self):
        resolver = LastWriteWinsResolver()
        a = VersionedValue("a-value", 10.0, "node-a")
        b = VersionedValue("b-value", 10.0, "node-b")
        # >= comparison: on a timestamp tie the existing (first) value wins.
        self.assertIs(resolver.resolve(a, b), a)
        newer = VersionedValue("b-newer", 11.0, "node-b")
        self.assertIs(resolver.resolve(a, newer), newer)

    def test_stale_local_write_is_rejected(self):
        node = PrimaryNode("p0", 0, LastWriteWinsResolver())
        node.local_write("k", "new", 10.0)
        node.local_write("k", "stale", 9.0)
        # Equal timestamp is also stale (>= comparison).
        node.local_write("k", "tied", 10.0)
        self.assertEqual(node.read("k"), "new")

    def test_conflict_count_only_for_cross_origin_conflicts(self):
        node = PrimaryNode("p0", 0, LastWriteWinsResolver())
        node.local_write("k", "mine", 10.0)
        self.assertEqual(node.conflict_count, 0)

        # Same origin, newer timestamp: applied without counting a conflict.
        node.apply_replication("k", VersionedValue("mine-newer", 11.0, "p0"))
        self.assertEqual(node.read("k"), "mine-newer")
        self.assertEqual(node.conflict_count, 0)

        # Same origin, older or equal timestamp: ignored.
        node.apply_replication("k", VersionedValue("mine-older", 5.0, "p0"))
        node.apply_replication("k", VersionedValue("mine-tied", 11.0, "p0"))
        self.assertEqual(node.read("k"), "mine-newer")
        self.assertEqual(node.conflict_count, 0)

        # Different origin: conflict counted, last write wins.
        node.apply_replication("k", VersionedValue("theirs", 12.0, "p1"))
        self.assertEqual(node.read("k"), "theirs")
        self.assertEqual(node.conflict_count, 1)


if __name__ == "__main__":
    unittest.main()
