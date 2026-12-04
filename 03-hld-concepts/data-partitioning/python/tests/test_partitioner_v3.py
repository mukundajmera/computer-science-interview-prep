"""Tests for the v3-optimized partitioner: write salting for hot keys, on top of the v2 pinning rules.
The module is loaded under its own name so these tests never exercise v1."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "partitioner.py")
_spec = importlib.util.spec_from_file_location("partitioner_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
DataPartitioner = _module.DataPartitioner


class TestPinningRulesOnV3(unittest.TestCase):
    """The v2 pinning and validation rules, run against the v3 module."""

    def test_hash_partition_matches_the_v1_values(self):
        partitioner = DataPartitioner(8)
        self.assertEqual(6, partitioner.hash_partition("user-123"))
        self.assertEqual(7, partitioner.hash_partition("hot"))
        self.assertEqual(0, DataPartitioner(1).hash_partition("hot"))

    def test_an_unpinned_key_routes_by_its_hash(self):
        partitioner = DataPartitioner(8)
        self.assertEqual(7, partitioner.route("hot"))
        self.assertEqual(0, partitioner.pinned_count())

    def test_a_pinned_key_routes_to_its_partition_and_others_do_not(self):
        partitioner = DataPartitioner(8)
        self.assertIsNone(partitioner.pin("hot", 2))
        self.assertEqual(2, partitioner.route("hot"))
        self.assertEqual(7, partitioner.hash_partition("hot"))
        self.assertEqual(6, partitioner.route("user-123"))
        self.assertEqual(1, partitioner.pinned_count())

    def test_pin_accepts_the_first_and_last_partition(self):
        partitioner = DataPartitioner(8)
        partitioner.pin("a", 0)
        partitioner.pin("b", 7)
        self.assertEqual((0, 7), (partitioner.route("a"), partitioner.route("b")))

    def test_pinning_again_moves_the_key(self):
        partitioner = DataPartitioner(8)
        partitioner.pin("hot", 2)
        partitioner.pin("hot", 4)
        self.assertEqual(4, partitioner.route("hot"))
        self.assertEqual(1, partitioner.pinned_count())

    def test_unpin_restores_the_hash_route_and_reports_whether_it_removed_a_pin(self):
        partitioner = DataPartitioner(8)
        partitioner.pin("hot", 2)
        self.assertTrue(partitioner.unpin("hot"))
        self.assertEqual(7, partitioner.route("hot"))
        self.assertFalse(partitioner.unpin("hot"))
        self.assertFalse(partitioner.unpin("never-pinned"))
        partitioner.pin("zero", 0)
        self.assertIs(True, partitioner.unpin("zero"))
        self.assertIs(False, partitioner.unpin("zero"))
        self.assertIs(False, partitioner.unpin("never-pinned"))
        self.assertEqual(0, partitioner.pinned_count())

    def test_an_empty_key_can_be_pinned(self):
        partitioner = DataPartitioner(8)
        partitioner.pin("", 5)
        self.assertEqual(5, partitioner.route(""))

    def test_pin_rejects_bad_arguments_and_changes_nothing(self):
        partitioner = DataPartitioner(8)
        for key, partition in ((None, 1), (5, 1), ("k", -1), ("k", 8), ("k", True), ("k", 1.5), ("k", "1")):
            with self.assertRaises(ValueError):
                partitioner.pin(key, partition)
        self.assertEqual(0, partitioner.pinned_count())

    def test_route_and_hash_reject_a_non_string_key(self):
        partitioner = DataPartitioner(8)
        for key in (None, 5, b"k", []):
            with self.assertRaises(ValueError):
                partitioner.route(key)
            with self.assertRaises(ValueError):
                partitioner.hash_partition(key)

    def test_the_partition_count_must_be_a_positive_int(self):
        for count in (0, -1, True, 1.5, "4", None):
            with self.assertRaises(ValueError):
                DataPartitioner(count)

    def test_validation_messages_name_the_bad_argument(self):
        partitioner = DataPartitioner(8)
        with self.assertRaisesRegex(ValueError, "key must be a string"):
            partitioner.pin(None, 1)
        with self.assertRaisesRegex(ValueError, "partition must be an int"):
            partitioner.pin("k", True)
        with self.assertRaisesRegex(ValueError, "partition out of range"):
            partitioner.pin("k", 8)
        with self.assertRaisesRegex(ValueError, "partition_count must be > 0"):
            DataPartitioner(0)
        with self.assertRaisesRegex(ValueError, "key must be a string"):
            partitioner.hash_partition(None)
        with self.assertRaisesRegex(ValueError, "key must be a string"):
            partitioner.route(None)

    def test_range_partition_still_works(self):
        partitioner = DataPartitioner(3)
        ranges = [(0, 99), (100, 399), (400, 999)]
        self.assertEqual(0, partitioner.range_partition(0, ranges))
        self.assertEqual(1, partitioner.range_partition(100, ranges))
        self.assertEqual(2, partitioner.range_partition(999, ranges))
        for bad in ([], [(5, 1)], [(0, 99), (99, 199)]):
            with self.assertRaises(ValueError):
                partitioner.range_partition(50, bad)
        with self.assertRaises(ValueError):
            partitioner.range_partition(1200, ranges)
        self.assertEqual(1, partitioner.range_partition(5, [(1, 1), (5, 5)]))
        self.assertEqual(0, partitioner.range_partition(0, [(0, 0)]))
        with self.assertRaisesRegex(ValueError, "ranges must not be empty"):
            partitioner.range_partition(1, [])
        with self.assertRaisesRegex(ValueError, "range boundaries are invalid"):
            partitioner.range_partition(3, [(5, 1)])
        with self.assertRaisesRegex(ValueError, "ranges must be ordered and non-overlapping"):
            partitioner.range_partition(50, [(0, 99), (99, 199)])
        with self.assertRaisesRegex(ValueError, "value outside configured ranges"):
            partitioner.range_partition(1200, ranges)


class TestSaltingV3(unittest.TestCase):
    def test_a_hot_key_spreads_its_writes_over_the_salted_sub_keys(self):
        partitioner = DataPartitioner(8)
        self.assertIsNone(partitioner.spread("hot", 4))
        self.assertEqual([5, 3, 1, 7, 5, 3], [partitioner.write_partition("hot", n) for n in range(6)])
        self.assertEqual(1, partitioner.hot_key_count())

    def test_a_read_visits_every_partition_the_sub_keys_use_sorted_and_without_repeats(self):
        partitioner = DataPartitioner(8)
        partitioner.spread("hot", 4)
        self.assertEqual([1, 3, 5, 7], partitioner.read_partitions("hot"))
        partitioner.spread("hot", 2)
        self.assertEqual([3, 5], partitioner.read_partitions("hot"))
        small = DataPartitioner(2)
        small.spread("hot", 4)
        self.assertEqual([1], small.read_partitions("hot"))

    def test_read_partitions_are_sorted_even_when_the_sub_keys_hash_out_of_order(self):
        partitioner = DataPartitioner(16)
        partitioner.spread("k", 3)
        self.assertEqual([14, 8, 2], [partitioner.write_partition("k", n) for n in range(3)])
        self.assertEqual([2, 8, 14], partitioner.read_partitions("k"))
        wide = DataPartitioner(20)
        wide.spread("k", 3)
        self.assertEqual([8, 10, 18], wide.read_partitions("k"))

    def test_a_negative_salt_wraps_around(self):
        partitioner = DataPartitioner(8)
        partitioner.spread("hot", 4)
        self.assertEqual(partitioner.write_partition("hot", 3), partitioner.write_partition("hot", -1))
        self.assertEqual(partitioner.write_partition("hot", 0), partitioner.write_partition("hot", -4))

    def test_every_write_lands_on_a_partition_a_read_visits(self):
        partitioner = DataPartitioner(8)
        partitioner.spread("hot", 4)
        visited = partitioner.read_partitions("hot")
        for salt in range(-10, 30):
            self.assertIn(partitioner.write_partition("hot", salt), visited)

    def test_an_ordinary_key_routes_the_same_for_every_salt_and_reads_one_partition(self):
        partitioner = DataPartitioner(8)
        partitioner.pin("pinned", 2)
        for salt in (0, 1, 99):
            self.assertEqual(6, partitioner.write_partition("user-123", salt))
            self.assertEqual(2, partitioner.write_partition("pinned", salt))
        self.assertEqual([6], partitioner.read_partitions("user-123"))
        self.assertEqual([2], partitioner.read_partitions("pinned"))

    def test_unspread_returns_a_key_to_normal_routing(self):
        partitioner = DataPartitioner(8)
        partitioner.spread("hot", 4)
        self.assertIs(True, partitioner.unspread("hot"))
        self.assertIs(False, partitioner.unspread("hot"))
        self.assertIs(False, partitioner.unspread("never-spread"))
        self.assertEqual(7, partitioner.write_partition("hot", 1))
        self.assertEqual([7], partitioner.read_partitions("hot"))
        self.assertEqual(0, partitioner.hot_key_count())

    def test_respreading_replaces_the_fan_out(self):
        partitioner = DataPartitioner(8)
        partitioner.spread("hot", 4)
        partitioner.spread("hot", 2)
        self.assertEqual(1, partitioner.hot_key_count())
        self.assertEqual(partitioner.write_partition("hot", 0), partitioner.write_partition("hot", 2))

    def test_a_key_is_pinned_or_spread_never_both(self):
        partitioner = DataPartitioner(8)
        partitioner.pin("a", 1)
        with self.assertRaisesRegex(ValueError, "key is pinned"):
            partitioner.spread("a", 2)
        partitioner.spread("b", 2)
        with self.assertRaisesRegex(ValueError, "key is spread"):
            partitioner.pin("b", 1)
        self.assertEqual((1, 1), (partitioner.pinned_count(), partitioner.hot_key_count()))
        partitioner.unspread("b")
        partitioner.pin("b", 1)
        self.assertEqual(2, partitioner.pinned_count())

    def test_spread_and_write_reject_bad_arguments_and_change_nothing(self):
        partitioner = DataPartitioner(8)
        for key, fanout in ((None, 2), (5, 2), ("k", 1), ("k", 0), ("k", -3), ("k", True), ("k", 2.5), ("k", "2")):
            with self.assertRaises(ValueError):
                partitioner.spread(key, fanout)
        self.assertEqual(0, partitioner.hot_key_count())
        for salt in (True, 1.5, "1", None):
            with self.assertRaises(ValueError):
                partitioner.write_partition("k", salt)
        with self.assertRaisesRegex(ValueError, "fanout must be at least 2"):
            partitioner.spread("k", 1)
        with self.assertRaisesRegex(ValueError, "fanout must be an int"):
            partitioner.spread("k", True)
        with self.assertRaisesRegex(ValueError, "salt must be an int"):
            partitioner.write_partition("k", None)
        with self.assertRaises(ValueError):
            partitioner.write_partition(None, 1)
        with self.assertRaises(ValueError):
            partitioner.read_partitions(None)


if __name__ == "__main__":
    unittest.main()
