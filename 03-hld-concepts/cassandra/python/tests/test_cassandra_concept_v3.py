"""Tests for the v3-optimized Cassandra table: tombstone garbage collection with gc grace.
The module is loaded under its own name so these tests never exercise v1."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "simple_cassandra_table.py")
_spec = importlib.util.spec_from_file_location("simple_cassandra_table_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
SimpleCassandraTable = _module.SimpleCassandraTable


def table_with_tombstone(deleted_at=20):
    table = SimpleCassandraTable()
    table.upsert("user-1", 1, {"v": "a"}, 10)
    table.delete("user-1", 1, deleted_at)
    return table


class TestCassandraTableV3(unittest.TestCase):
    def test_compact_drops_a_tombstone_exactly_when_it_is_gc_grace_old(self):
        table = table_with_tombstone(20)
        self.assertEqual(0, table.compact(69, 50))
        self.assertEqual(1, table.tombstone_count("user-1"))
        self.assertEqual(1, table.compact(70, 50))
        self.assertEqual(0, table.tombstone_count("user-1"))

    def test_compact_keeps_young_tombstones_and_live_rows(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "live"}, 5)
        table.upsert("user-1", 2, {"v": "old"}, 5)
        table.upsert("user-1", 3, {"v": "young"}, 5)
        table.delete("user-1", 2, 10)
        table.delete("user-1", 3, 90)
        self.assertEqual(1, table.compact(100, 50))
        self.assertEqual(1, table.tombstone_count("user-1"))
        self.assertEqual([1], [r.clustering_key for r in table.query_partition("user-1")])
        self.assertEqual({"v": "live"}, table.get("user-1", 1).columns)

    def test_compact_counts_tombstones_across_partitions(self):
        table = SimpleCassandraTable()
        for partition in ("a", "b", "c"):
            table.upsert(partition, 1, {"v": 1}, 1)
            table.delete(partition, 1, 2)
        table.delete("d", 7, 2)
        self.assertEqual(4, table.compact(1000, 10))
        self.assertEqual(0, table.compact(1000, 10))
        self.assertEqual([0, 0, 0, 0], [table.tombstone_count(p) for p in "abcd"])

    def test_a_zero_grace_drops_every_tombstone_and_a_future_tombstone_stays(self):
        table = table_with_tombstone(20)
        self.assertEqual(0, table.compact(19, 0))
        self.assertEqual(1, table.compact(20, 0))

    def test_after_a_purge_a_late_old_write_brings_the_row_back(self):
        table = table_with_tombstone(20)
        self.assertFalse(table.upsert("user-1", 1, {"v": "stale"}, 15))
        table.compact(100, 50)
        self.assertTrue(table.upsert("user-1", 1, {"v": "stale"}, 15))
        self.assertEqual({"v": "stale"}, table.get("user-1", 1).columns)

    def test_a_tombstone_that_was_kept_still_hides_the_late_write(self):
        table = table_with_tombstone(20)
        table.compact(60, 50)
        self.assertFalse(table.upsert("user-1", 1, {"v": "stale"}, 15))
        self.assertIsNone(table.get("user-1", 1))

    def test_the_table_keeps_working_after_a_purge(self):
        table = table_with_tombstone(20)
        table.compact(100, 50)
        self.assertTrue(table.upsert("user-1", 1, {"v": "new"}, 200))
        self.assertTrue(table.delete("user-1", 1, 300))
        self.assertEqual(1, table.tombstone_count("user-1"))

    def test_compact_rejects_bad_arguments(self):
        table = table_with_tombstone(20)
        for now, grace in ((-1, 5), (5, -1), ("5", 5), (5, "5"), (True, 5), (5, True), (1.5, 5), (5, 1.5)):
            with self.assertRaises(ValueError):
                table.compact(now, grace)
        self.assertEqual(1, table.tombstone_count("user-1"))

    def test_the_v2_tombstone_rules_still_hold(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "a"}, 10)
        self.assertTrue(table.delete("user-1", 1, 10))
        self.assertIsNone(table.get("user-1", 1))
        self.assertFalse(table.upsert("user-1", 1, {"v": "tie"}, 10))
        self.assertFalse(table.delete("user-1", 2, 5))
        self.assertEqual(2, table.tombstone_count("user-1"))
        self.assertEqual(0, table.partition_size("user-1"))
        with self.assertRaises(ValueError):
            table.upsert("", 1, {}, 1)
        with self.assertRaises(ValueError):
            table.delete("p", 1, -1)

    def test_a_zero_now_is_allowed_and_ranges_skip_tombstones(self):
        table = SimpleCassandraTable()
        table.upsert("p", 1, {"v": 1}, 0)
        table.upsert("p", 2, {"v": 2}, 0)
        table.upsert("p", 3, {"v": 3}, 0)
        table.delete("p", 2, 0)
        self.assertEqual(1, table.compact(0, 0))
        self.assertEqual([1, 3], [r.clustering_key for r in table.query_range("p", 1, 3)])
        self.assertEqual([3], [r.clustering_key for r in table.query_range("p", 2, 3)])
        self.assertEqual([1], [r.clustering_key for r in table.query_range("p", 0, 1)])

    def test_validation_messages_name_the_bad_argument(self):
        table = SimpleCassandraTable()
        for blank in ("\u0085", "\u00a0", "\u2003", "\t\n", "\u001c"):
            with self.assertRaisesRegex(ValueError, "partition_key must be a non-blank string"):
                table.upsert(blank, 1, {}, 1)
        with self.assertRaisesRegex(ValueError, "timestamp must not be negative"):
            table.upsert("p", 1, {}, -1)
        with self.assertRaisesRegex(ValueError, "columns must be a dict"):
            table.upsert("p", 1, None, 1)
        with self.assertRaisesRegex(ValueError, "now and gc_grace must not be negative"):
            table.compact(-1, 0)
        with self.assertRaisesRegex(ValueError, "now must be an int"):
            table.compact("1", 0)


if __name__ == "__main__":
    unittest.main()
