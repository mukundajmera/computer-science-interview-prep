"""Tests for the v2-extended partitioner: pinning a hot key to a dedicated partition.
The module is loaded under its own name so these tests never exercise v1."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "partitioner.py")
_spec = importlib.util.spec_from_file_location("partitioner_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
DataPartitioner = _module.DataPartitioner


class TestPartitionerV2(unittest.TestCase):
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


if __name__ == "__main__":
    unittest.main()
