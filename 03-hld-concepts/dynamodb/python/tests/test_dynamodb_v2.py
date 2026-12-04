"""Tests for the v2 DynamoDB table model: conditional writes.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "simple_dynamo_table.py")
_spec = importlib.util.spec_from_file_location("simple_dynamo_table_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
SimpleDynamoTable = _module.SimpleDynamoTable
Item = _module.Item
GsiDefinition = _module.GsiDefinition
GsiDefinition = _module.GsiDefinition


class TestTableV2(unittest.TestCase):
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

        self.assertEqual([("p", "2"), ("p", "1")], self.keys(self.t.query_gsi("g", "a")))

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
        self.assertEqual([("c2", "1"), ("c1", "1")], self.keys(self.t.query_gsi("by-user", "u1")))
        self.assertEqual([("c2", "2")], self.keys(self.t.query_gsi("by-user", "u2")))
        self.assertEqual([], self.t.query_gsi("by-user", "nobody"))
        self.assertEqual([], self.t.query_gsi("no-such-index", "u1"))

    def test_gsi_without_a_sort_attribute_returns_every_match(self):
        self.t.define_gsi("by-user", "user")
        self.t.put_item("c1", "1", {"user": "u1"})
        self.t.put_item("c1", "2", {"user": "u1"})
        self.assertEqual({("c1", "1"), ("c1", "2")}, set(self.keys(self.t.query_gsi("by-user", "u1"))))

    def test_gsi_sort_treats_a_missing_sort_attribute_as_empty(self):
        self.t.define_gsi("g", "user", "ts")
        self.t.put_item("c", "1", {"user": "u", "ts": "b"})
        self.t.put_item("c", "2", {"user": "u"})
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
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("g", "u")))
        self.assertIs(True, self.t.put_item_if("p", "1", {"user": "w"}, {"user": "u"}))
        self.assertEqual([], self.t.query_gsi("g", "u"))
        self.assertEqual([("p", "1")], self.keys(self.t.query_gsi("g", "w")))


if __name__ == "__main__":
    unittest.main()
