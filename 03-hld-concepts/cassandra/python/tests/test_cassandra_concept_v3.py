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


class TestV2RulesInheritedByV3(unittest.TestCase):
    """The v2 tombstone and timestamp rules, run against the v3 module."""


    def test_upsert_and_get_return_a_row_with_its_timestamp(self):
        table = SimpleCassandraTable()
        self.assertTrue(table.upsert("user-1", 1, {"event": "login"}, 10))
        row = table.get("user-1", 1)
        self.assertEqual(("user-1", 1, {"event": "login"}, 10),
                         (row.partition_key, row.clustering_key, row.columns, row.timestamp))
        self.assertIsNone(table.get("user-1", 2))
        self.assertIsNone(table.get("user-2", 1))

    def test_stored_columns_are_copies(self):
        table = SimpleCassandraTable()
        columns = {"event": "login"}
        table.upsert("user-1", 1, columns, 10)
        columns["event"] = "changed"
        table.get("user-1", 1).columns["event"] = "changed too"
        self.assertEqual({"event": "login"}, table.get("user-1", 1).columns)

    def test_the_newer_write_wins_and_an_equal_or_older_write_is_rejected(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "a"}, 10)
        self.assertTrue(table.upsert("user-1", 1, {"v": "b"}, 11))
        self.assertFalse(table.upsert("user-1", 1, {"v": "c"}, 11))
        self.assertFalse(table.upsert("user-1", 1, {"v": "d"}, 5))
        self.assertEqual(({"v": "b"}, 11), (table.get("user-1", 1).columns, table.get("user-1", 1).timestamp))

    def test_a_delete_hides_the_row_and_leaves_a_tombstone(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "a"}, 10)
        table.upsert("user-1", 2, {"v": "b"}, 10)
        self.assertTrue(table.delete("user-1", 1, 20))
        self.assertIsNone(table.get("user-1", 1))
        self.assertEqual([2], [r.clustering_key for r in table.query_partition("user-1")])
        self.assertEqual(1, table.partition_size("user-1"))
        self.assertEqual(1, table.tombstone_count("user-1"))

    def test_a_late_old_write_cannot_bring_back_a_deleted_row_but_a_newer_one_can(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "a"}, 10)
        table.delete("user-1", 1, 20)
        self.assertFalse(table.upsert("user-1", 1, {"v": "stale"}, 15))
        self.assertFalse(table.upsert("user-1", 1, {"v": "tie"}, 20))
        self.assertIsNone(table.get("user-1", 1))
        self.assertTrue(table.upsert("user-1", 1, {"v": "new"}, 21))
        self.assertEqual({"v": "new"}, table.get("user-1", 1).columns)
        self.assertEqual(0, table.tombstone_count("user-1"))

    def test_a_tombstone_wins_a_timestamp_tie(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "a"}, 10)
        self.assertTrue(table.delete("user-1", 1, 10))
        self.assertIsNone(table.get("user-1", 1))

    def test_an_older_delete_does_not_hide_a_newer_row(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "a"}, 10)
        self.assertFalse(table.delete("user-1", 1, 9))
        self.assertEqual({"v": "a"}, table.get("user-1", 1).columns)
        self.assertEqual(0, table.tombstone_count("user-1"))

    def test_deleting_a_missing_row_still_stores_a_tombstone(self):
        table = SimpleCassandraTable()
        self.assertFalse(table.delete("user-1", 1, 20))
        self.assertEqual(1, table.tombstone_count("user-1"))
        self.assertFalse(table.upsert("user-1", 1, {"v": "old"}, 15))
        self.assertEqual(0, table.partition_size("user-1"))

    def test_a_newer_delete_moves_the_tombstone_forward(self):
        table = SimpleCassandraTable()
        table.upsert("user-1", 1, {"v": "a"}, 10)
        self.assertTrue(table.delete("user-1", 1, 20))
        self.assertFalse(table.delete("user-1", 1, 30))
        self.assertFalse(table.delete("user-1", 1, 25))
        self.assertFalse(table.upsert("user-1", 1, {"v": "x"}, 29))
        self.assertEqual(1, table.tombstone_count("user-1"))

    def test_rows_come_back_in_clustering_order_and_ranges_are_inclusive(self):
        table = SimpleCassandraTable()
        for key in (30, 10, 20, 40):
            table.upsert("order-1", key, {"k": key}, 1)
        table.delete("order-1", 20, 2)
        self.assertEqual([10, 30, 40], [r.clustering_key for r in table.query_partition("order-1")])
        self.assertEqual([10, 30], [r.clustering_key for r in table.query_range("order-1", 10, 30)])
        self.assertEqual([], table.query_range("order-1", 11, 29))
        self.assertEqual([], table.query_partition("missing"))

    def test_partitions_are_independent(self):
        table = SimpleCassandraTable()
        table.upsert("a", 1, {"v": 1}, 10)
        table.upsert("b", 1, {"v": 2}, 10)
        table.delete("a", 1, 20)
        self.assertEqual({"v": 2}, table.get("b", 1).columns)
        self.assertEqual(0, table.tombstone_count("b"))
        self.assertEqual(0, table.tombstone_count("missing"))

    def test_bad_arguments_are_rejected(self):
        table = SimpleCassandraTable()
        for args in (("", 1, 10), ("  ", 1, 10), (None, 1, 10), ("p", "1", 10), ("p", True, 10),
                     ("p", 1.5, 10), ("p", 1, "10"), ("p", 1, True), ("p", 1, 1.5), ("p", 1, -1)):
            with self.assertRaises(ValueError):
                table.upsert(args[0], args[1], {}, args[2])
            with self.assertRaises(ValueError):
                table.delete(args[0], args[1], args[2])
        with self.assertRaises(ValueError):
            table.upsert("p", 1, None, 10)
        with self.assertRaises(ValueError):
            table.upsert("p", 1, [("a", 1)], 10)
        self.assertEqual(0, table.tombstone_count("p"))
        self.assertEqual(0, table.partition_size("p"))

    def test_a_zero_timestamp_and_negative_clustering_keys_are_allowed(self):
        table = SimpleCassandraTable()
        self.assertTrue(table.upsert("p", -5, {"v": 1}, 0))
        self.assertFalse(table.delete("p", 5, 0))
        self.assertEqual(1, table.partition_size("p"))
        self.assertEqual(1, table.tombstone_count("p"))
        self.assertEqual([-5], [r.clustering_key for r in table.query_range("p", -5, 0)])

    def test_validation_messages_name_the_bad_argument(self):
        table = SimpleCassandraTable()
        for blank in ("\u0085", "\u00a0", "\u2003", "\t\n", "\u001c"):
            with self.assertRaisesRegex(ValueError, "partition_key must be a non-blank string"):
                table.upsert(blank, 1, {}, 1)
        with self.assertRaisesRegex(ValueError, "timestamp must not be negative"):
            table.delete("p", 1, -1)
        with self.assertRaisesRegex(ValueError, "columns must be a dict"):
            table.upsert("p", 1, None, 1)
        with self.assertRaisesRegex(ValueError, "must be an int"):
            table.upsert("p", True, {}, 1)


if __name__ == "__main__":
    unittest.main()
