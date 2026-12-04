"""Tests for the v3 DynamoDB table model: conditional writes (inherited from v2) and the asynchronous GSI.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "simple_dynamo_table.py")
_spec = importlib.util.spec_from_file_location("simple_dynamo_table_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
SimpleDynamoTable = _module.SimpleDynamoTable
Item = _module.Item
GsiDefinition = _module.GsiDefinition


class TestTableV3(unittest.TestCase):
    def setUp(self):
        self.t = SimpleDynamoTable()

    def test_items_are_immutable(self):
        item = Item("p", "1", {})
        with self.assertRaises(Exception):
            item.sort_key = "2"

    def test_index_definitions_are_immutable(self):
        definition = GsiDefinition("g", "user", None)
        with self.assertRaises(Exception):
            definition.name = "h"

    def test_sort_attribute_compares_as_text(self):
        # Pinned as current behavior: the sort attribute is compared as a string, so 10 sorts before 9.
        self.t.define_gsi("g", "u", "n")
        self.t.put_item("p", "1", {"u": "a", "n": 9})
        self.t.put_item("p", "2", {"u": "a", "n": 10})
        self.t.apply_gsi_updates()
        self.assertEqual([("p", "2"), ("p", "1")], self.keys(self.t.query_gsi("g", "a")))

    def test_defining_a_second_index_leaves_the_first_index_unchanged(self):
        self.t.define_gsi("byc", "c")
        self.t.put_item("p", "1", {"c": "x"})
        self.t.apply_gsi_updates()
        self.t.put_item("p", "1", {"c": "y"})
        self.t.define_gsi("byd", "d")
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("byc", "x")))
        self.assertEqual([], self.t.query_gsi("byc", "y"))
        self.assertEqual(1, self.t.pending_gsi_updates())

    def test_a_new_index_starts_from_the_base_table(self):
        self.t.put_item("p", "1", {"c": "y"})
        self.t.define_gsi("byc", "c")
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("byc", "y")))

    def test_redefining_an_index_rebuilds_it_from_the_base_table(self):
        self.t.define_gsi("g", "c")
        self.t.put_item("p", "1", {"c": "x", "d": "z"})
        self.t.apply_gsi_updates()
        self.t.define_gsi("g", "d")
        self.assertEqual([], self.t.query_gsi("g", "x"))
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("g", "z")))

    def test_every_index_receives_applied_updates(self):
        self.t.define_gsi("byc", "c")
        self.t.define_gsi("byd", "d")
        self.t.put_item("p", "1", {"c": "x", "d": "z"})
        self.t.apply_gsi_updates()
        self.assertEqual(1, len(self.t.query_gsi("byc", "x")))
        self.assertEqual(1, len(self.t.query_gsi("byd", "z")))
        self.t.delete_item("p", "1")
        self.t.apply_gsi_updates()
        self.assertEqual([], self.t.query_gsi("byc", "x"))
        self.assertEqual([], self.t.query_gsi("byd", "z"))

    def test_each_index_reads_its_own_store(self):
        self.t.define_gsi("byc", "c")
        self.t.put_item("p", "1", {"c": "x", "d": "z"})
        self.t.define_gsi("byd", "d")
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("byd", "z")))
        self.assertEqual([], self.t.query_gsi("byc", "x"))

    def test_redefining_an_index_picks_up_pending_writes_from_the_base_table(self):
        self.t.define_gsi("g", "c")
        self.t.put_item("p", "1", {"c": "x"})
        self.t.define_gsi("g", "c")
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("g", "x")))

    def keys(self, items):
        return [(i.partition_key, i.sort_key) for i in items]

    def test_put_and_get_return_the_exact_item(self):
        self.t.put_item("chat-1", "0001", {"message": "hello"})
        item = self.t.get_item("chat-1", "0001")
        self.assertEqual(Item("chat-1", "0001", {"message": "hello"}), item)
        self.assertIsNone(self.t.get_item("chat-1", "0002"))
        self.assertIsNone(self.t.get_item("chat-2", "0001"))

    def test_put_copies_the_attributes_and_overwrites(self):
        attrs = {"n": 1}
        self.t.put_item("p", "1", attrs)
        attrs["n"] = 99
        self.assertEqual(1, self.t.get_item("p", "1").attributes["n"])
        self.t.put_item("p", "1", {"n": 2})
        self.assertEqual({"n": 2}, self.t.get_item("p", "1").attributes)

    def test_delete_reports_whether_something_was_removed(self):
        self.t.put_item("p", "1", {})
        self.assertIs(True, self.t.delete_item("p", "1"))
        self.assertIs(False, self.t.delete_item("p", "1"))
        self.assertIs(False, self.t.delete_item("nope", "1"))
        self.assertIsNone(self.t.get_item("p", "1"))

    def test_query_returns_one_partition_sorted_by_sort_key(self):
        for sk in ("0003", "0001", "0002"):
            self.t.put_item("chat-1", sk, {})
        self.t.put_item("chat-2", "0000", {})
        self.assertEqual(["0001", "0002", "0003"], [i.sort_key for i in self.t.query("chat-1")])
        self.assertEqual([], self.t.query("missing"))

    def test_range_query_is_inclusive_at_both_ends(self):
        for sk in ("0001", "0002", "0003", "0004"):
            self.t.put_item("c", sk, {})
        self.assertEqual(["0002", "0003"], [i.sort_key for i in self.t.query_range("c", "0002", "0003")])
        self.assertEqual(["0002"], [i.sort_key for i in self.t.query_range("c", "0002", "0002")])
        self.assertEqual([], self.t.query_range("c", "0005", "0009"))

    def test_gsi_query_filters_by_attribute_and_sorts_by_sort_attribute(self):
        self.t.define_gsi("by-user", "user", "ts")
        self.t.put_item("c1", "1", {"user": "u1", "ts": "b"})
        self.t.put_item("c2", "1", {"user": "u1", "ts": "a"})
        self.t.put_item("c2", "2", {"user": "u2", "ts": "c"})
        self.t.put_item("c3", "1", {"ts": "d"})
        self.t.apply_gsi_updates()
        self.assertEqual([("c2", "1"), ("c1", "1")], self.keys(self.t.query_gsi("by-user", "u1")))
        self.assertEqual([("c2", "2")], self.keys(self.t.query_gsi("by-user", "u2")))
        self.assertEqual([], self.t.query_gsi("by-user", "nobody"))
        self.assertEqual([], self.t.query_gsi("no-such-index", "u1"))

    def test_gsi_without_a_sort_attribute_returns_every_match(self):
        self.t.define_gsi("by-user", "user")
        self.t.put_item("c1", "1", {"user": "u1"})
        self.t.put_item("c1", "2", {"user": "u1"})
        self.t.apply_gsi_updates()
        self.assertEqual({("c1", "1"), ("c1", "2")}, set(self.keys(self.t.query_gsi("by-user", "u1"))))

    def test_gsi_sort_treats_a_missing_sort_attribute_as_empty(self):
        self.t.define_gsi("g", "user", "ts")
        self.t.put_item("c", "1", {"user": "u", "ts": "b"})
        self.t.put_item("c", "2", {"user": "u"})
        self.t.apply_gsi_updates()
        self.assertEqual(["2", "1"], [i.sort_key for i in self.t.query_gsi("g", "u")])

    def test_scan_pages_in_sort_key_order(self):
        for sk in ("0003", "0001", "0002", "0004"):
            self.t.put_item("p", sk, {})
        self.assertEqual(["0001", "0002"], [i.sort_key for i in self.t.scan(limit=2)])
        self.assertEqual(["0002", "0003"], [i.sort_key for i in self.t.scan(limit=2, offset=1)])
        self.assertEqual(["0004"], [i.sort_key for i in self.t.scan(limit=5, offset=3)])
        self.assertEqual([], self.t.scan(limit=2, offset=10))
        self.assertEqual([], self.t.scan(limit=0))

    def test_put_item_if_absent_creates_only_once(self):
        self.assertIs(True, self.t.put_item_if("p", "1", {"v": 1}))
        self.assertIs(False, self.t.put_item_if("p", "1", {"v": 2}))
        self.assertEqual({"v": 1}, self.t.get_item("p", "1").attributes)
        self.assertIs(True, self.t.put_item_if("p", "2", {"v": 3}, None))

    def test_put_item_if_matches_every_expected_attribute(self):
        self.t.put_item("p", "1", {"v": 1, "owner": "a"})
        self.assertIs(False, self.t.put_item_if("p", "1", {"v": 2}, {"v": 1, "owner": "b"}))
        self.assertIs(False, self.t.put_item_if("p", "1", {"v": 2}, {"v": 9}))
        self.assertEqual({"v": 1, "owner": "a"}, self.t.get_item("p", "1").attributes)
        self.assertIs(True, self.t.put_item_if("p", "1", {"v": 2, "owner": "a"}, {"v": 1}))
        self.assertEqual(2, self.t.get_item("p", "1").attributes["v"])
        self.assertIs(True, self.t.put_item_if("p", "1", {"v": 3, "owner": "a"}, {"v": 2, "owner": "a"}))

    def test_put_item_if_with_expected_needs_an_existing_item(self):
        self.assertIs(False, self.t.put_item_if("p", "1", {"v": 1}, {"v": 0}))
        self.assertIs(False, self.t.put_item_if("p", "1", {"v": 1}, {}))
        self.assertIsNone(self.t.get_item("p", "1"))
        self.t.put_item("p", "1", {"v": 0})
        self.assertIs(True, self.t.put_item_if("p", "1", {"v": 1}, {}))

    def test_a_missing_attribute_does_not_match_a_none_expectation(self):
        self.t.put_item("p", "1", {"v": 1})
        self.assertIs(False, self.t.put_item_if("p", "1", {"v": 2}, {"gone": None}))
        self.t.put_item("p", "2", {"gone": None})
        self.assertIs(True, self.t.put_item_if("p", "2", {"v": 2}, {"gone": None}))

    def test_a_failed_conditional_write_leaves_the_item_untouched(self):
        self.t.put_item("p", "1", {"v": 1})
        before = self.t.get_item("p", "1")
        self.t.put_item_if("p", "1", {"v": 2})
        self.t.put_item_if("p", "1", {"v": 2}, {"v": 5})
        self.assertIs(before, self.t.get_item("p", "1"))

    def test_a_successful_conditional_write_is_visible_to_the_index(self):
        self.t.define_gsi("g", "user")
        self.assertIs(True, self.t.put_item_if("p", "1", {"user": "u"}))
        self.t.apply_gsi_updates()
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("g", "u")))
        self.assertIs(True, self.t.put_item_if("p", "1", {"user": "w"}, {"user": "u"}))
        self.t.apply_gsi_updates()
        self.assertEqual([], self.t.query_gsi("g", "u"))
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("g", "w")))


class TestAsyncGsiV3(unittest.TestCase):
    def setUp(self):
        self.t = SimpleDynamoTable()
        self.t.define_gsi("g", "user", "ts")

    def users(self, name):
        return [(i.partition_key, i.sort_key) for i in self.t.query_gsi("g", name)]

    def test_a_write_is_not_visible_in_the_index_until_applied(self):
        self.t.put_item("p", "1", {"user": "u", "ts": "1"})
        self.assertEqual("u", self.t.get_item("p", "1").attributes["user"])
        self.assertEqual([], self.users("u"))
        self.assertEqual(1, self.t.pending_gsi_updates())
        self.assertEqual(1, self.t.apply_gsi_updates())
        self.assertEqual([("p", "1")], self.users("u"))
        self.assertEqual(0, self.t.pending_gsi_updates())

    def test_updates_apply_oldest_first_and_in_steps(self):
        self.t.put_item("p", "1", {"user": "u", "ts": "1"})
        self.t.put_item("p", "2", {"user": "u", "ts": "2"})
        self.t.put_item("p", "3", {"user": "u", "ts": "3"})
        self.assertEqual(1, self.t.apply_gsi_updates(max_updates=1))
        self.assertEqual([("p", "1")], self.users("u"))
        self.assertEqual(2, self.t.apply_gsi_updates(max_updates=5))
        self.assertEqual([("p", "1"), ("p", "2"), ("p", "3")], self.users("u"))
        self.assertEqual(0, self.t.apply_gsi_updates())
        self.assertEqual(0, self.t.apply_gsi_updates(max_updates=0))

    def test_the_index_serves_the_old_version_until_the_update_is_applied(self):
        self.t.put_item("p", "1", {"user": "u", "ts": "1"})
        self.t.apply_gsi_updates()
        self.t.put_item("p", "1", {"user": "w", "ts": "2"})
        self.assertEqual([("p", "1")], self.users("u"))
        self.assertEqual([], self.users("w"))
        self.t.apply_gsi_updates()
        self.assertEqual([], self.users("u"))
        self.assertEqual([("p", "1")], self.users("w"))

    def test_a_delete_leaves_a_stale_index_entry_until_applied(self):
        self.t.put_item("p", "1", {"user": "u", "ts": "1"})
        self.t.apply_gsi_updates()
        self.assertIs(True, self.t.delete_item("p", "1"))
        self.assertEqual([("p", "1")], self.users("u"))
        self.assertEqual(1, self.t.pending_gsi_updates())
        self.t.apply_gsi_updates()
        self.assertEqual([], self.users("u"))

    def test_a_delete_of_a_missing_item_queues_nothing(self):
        self.assertIs(False, self.t.delete_item("p", "1"))
        self.assertEqual(0, self.t.pending_gsi_updates())

    def test_a_failed_conditional_write_queues_nothing(self):
        self.t.put_item("p", "1", {"user": "u", "ts": "1"})
        self.t.apply_gsi_updates()
        self.assertIs(False, self.t.put_item_if("p", "1", {"user": "w", "ts": "2"}))
        self.assertEqual(0, self.t.pending_gsi_updates())

    def test_put_then_delete_applied_in_order_leaves_the_index_empty(self):
        self.t.put_item("p", "1", {"user": "u", "ts": "1"})
        self.t.delete_item("p", "1")
        self.assertEqual(2, self.t.apply_gsi_updates())
        self.assertEqual([], self.users("u"))

    def test_the_same_sort_key_under_different_partitions_stays_separate(self):
        self.t.put_item("a", "1", {"user": "u", "ts": "1"})
        self.t.put_item("b", "1", {"user": "u", "ts": "2"})
        self.t.apply_gsi_updates()
        self.t.delete_item("a", "1")
        self.t.apply_gsi_updates()
        self.assertEqual([("b", "1")], self.users("u"))

    def test_a_gsi_defined_late_starts_with_the_existing_items(self):
        t = SimpleDynamoTable()
        t.put_item("p", "1", {"user": "u"})
        t.define_gsi("late", "user")
        self.assertEqual([("p", "1")], [(i.partition_key, i.sort_key) for i in t.query_gsi("late", "u")])
        self.assertEqual(1, t.pending_gsi_updates())

    def test_base_table_reads_are_never_stale(self):
        self.t.put_item("p", "1", {"user": "u", "ts": "1"})
        self.assertEqual(1, len(self.t.query("p")))
        self.assertEqual(1, len(self.t.scan(limit=5)))
        self.assertEqual(1, len(self.t.query_range("p", "0", "9")))


if __name__ == "__main__":
    unittest.main()
