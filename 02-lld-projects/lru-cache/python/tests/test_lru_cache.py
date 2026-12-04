"""Tests for the v1-basic track of the LRU cache example (LRUCache and the DoublyLinkedList in cache_node.py).

The earlier version of this file asserted local variables and did not call the
cache. The v2 and v3 cases now live in test_lru_cache_v2.py and test_lru_cache_v3.py.
"""
import contextlib
import importlib
import sys
import threading
import unittest
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from unittest import mock


TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import isolated_module_path

VERSION_DIR = TEST_DIR.parent / "v1-basic"
MODULES = ["cache_node", "lru_cache", "cache_entry", "cache_statistics", "concurrent_lru_cache"]


class VersionCase(unittest.TestCase):
    """Loads the v1-basic modules for one test and drops them afterwards."""

    def setUp(self):
        stack = contextlib.ExitStack()
        stack.enter_context(isolated_module_path(VERSION_DIR, MODULES))
        self.addCleanup(stack.close)
        self.node_mod = importlib.import_module("cache_node")
        self.lru_mod = importlib.import_module("lru_cache")
        self.LRUCache = self.lru_mod.LRUCache

    def cache(self, capacity, *pairs):
        c = self.LRUCache(capacity)
        for k, v in pairs:
            c.put(k, v)
        return c

    def order(self, c):
        """Keys from most to least recently used."""
        keys = []
        node = c._list.head.next
        while node is not c._list.tail:
            keys.append(node.key)
            node = node.next
        return keys


class TestLRUCacheCore(VersionCase):
    def test_capacity_must_be_at_least_one(self):
        for bad in (0, -1):
            with self.assertRaises(ValueError):
                self.LRUCache(bad)
        self.assertEqual(self.LRUCache(1).capacity, 1)

    def test_get_missing_key_is_none(self):
        c = self.cache(2)
        self.assertIsNone(c.get("x"))
        self.assertEqual(c.size(), 0)

    def test_put_and_get(self):
        c = self.cache(3, ("a", 1), ("b", 2))
        self.assertEqual(c.get("a"), 1)
        self.assertEqual(c.get("b"), 2)
        self.assertEqual(c.size(), 2)

    def test_put_none_key_is_rejected_and_get_none_key_is_a_miss(self):
        c = self.cache(2)
        with self.assertRaises(ValueError):
            c.put(None, 1)
        # Pinned as current behavior: get(None) does not raise, it is a plain miss.
        self.assertIsNone(c.get(None))
        self.assertEqual(c.size(), 0)

    def test_new_entries_go_to_the_front(self):
        c = self.cache(3, ("a", 1), ("b", 2), ("c", 3))
        self.assertEqual(self.order(c), ["c", "b", "a"])

    def test_eviction_removes_the_least_recently_used(self):
        c = self.cache(2, ("a", 1), ("b", 2))
        c.put("c", 3)
        self.assertFalse(c.contains_key("a"))
        self.assertTrue(c.contains_key("b"))
        self.assertTrue(c.contains_key("c"))
        self.assertEqual(c.size(), 2)
        self.assertEqual(self.order(c), ["c", "b"])

    def test_get_refreshes_recency(self):
        c = self.cache(2, ("a", 1), ("b", 2))
        c.get("a")
        c.put("c", 3)
        self.assertTrue(c.contains_key("a"))
        self.assertFalse(c.contains_key("b"))

    def test_update_refreshes_recency_and_replaces_value(self):
        c = self.cache(2, ("a", 1), ("b", 2))
        c.put("a", 10)
        self.assertEqual(self.order(c), ["a", "b"])
        c.put("c", 3)
        self.assertEqual(c.get("a"), 10)
        self.assertFalse(c.contains_key("b"))

    def test_update_at_full_capacity_does_not_evict(self):
        c = self.cache(2, ("a", 1), ("b", 2))
        c.put("b", 20)
        self.assertEqual(c.size(), 2)
        self.assertTrue(c.contains_key("a"))

    def test_contains_key_does_not_change_order(self):
        c = self.cache(2, ("a", 1), ("b", 2))
        self.assertTrue(c.contains_key("a"))
        self.assertEqual(self.order(c), ["b", "a"])
        c.put("c", 3)
        self.assertFalse(c.contains_key("a"))

    def test_remove(self):
        c = self.cache(3, ("a", 1), ("b", 2))
        self.assertEqual(c.remove("a"), 1)
        self.assertIsNone(c.remove("a"))
        self.assertIsNone(c.remove("zz"))
        self.assertEqual(c.size(), 1)
        self.assertEqual(self.order(c), ["b"])
        self.assertEqual(c._list.size(), 1)

    def test_clear_empties_the_cache_and_it_is_reusable(self):
        c = self.cache(3, ("a", 1), ("b", 2))
        c.clear()
        self.assertEqual(c.size(), 0)
        self.assertEqual(c._list.size(), 0)
        self.assertIsNone(c.get("a"))
        c.put("x", 9)
        self.assertEqual(c.get("x"), 9)

    def test_capacity_one(self):
        c = self.cache(1, ("a", 1))
        c.put("b", 2)
        self.assertEqual(c.size(), 1)
        self.assertFalse(c.contains_key("a"))
        self.assertEqual(c.get("b"), 2)

    def test_a_stored_none_value_looks_like_a_miss(self):
        # Pinned as current behavior: get returns None for both cases, so a
        # caller must use contains_key to tell them apart.
        c = self.cache(2, ("a", None))
        self.assertIsNone(c.get("a"))
        self.assertTrue(c.contains_key("a"))

    def test_str_shows_capacity_size_and_order(self):
        c = self.cache(2, ("a", 1), ("b", 2))
        self.assertEqual(str(c), "LRUCache{capacity=2, size=2, order=[(b=2) -> (a=1)]}")
        self.assertEqual(repr(c), str(c))
        self.assertEqual(str(self.cache(2)), "LRUCache{capacity=2, size=0, order=[]}")

    def test_long_run_keeps_the_most_recent_keys(self):
        c = self.cache(3)
        for i in range(10):
            c.put(i, i)
        self.assertEqual(self.order(c), [9, 8, 7])
        self.assertEqual(c.size(), 3)
        self.assertEqual(len(c._cache), 3)


class TestDoublyLinkedListCore(VersionCase):
    def setUp(self):
        super().setUp()
        self.dll = self.node_mod.DoublyLinkedList()
        self.n = [self.node_mod.CacheNode(k, k * 10) for k in (1, 2, 3)]

    def keys(self):
        out, cur = [], self.dll.head.next
        while cur is not self.dll.tail:
            out.append(cur.key)
            cur = cur.next
        return out

    def test_empty_list(self):
        self.assertTrue(self.dll.is_empty())
        self.assertEqual(self.dll.size(), 0)
        self.assertIsNone(self.dll.remove_last())
        self.assertEqual(str(self.dll), "[]")

    def test_add_to_front_orders_newest_first(self):
        for node in self.n:
            self.dll.add_to_front(node)
        self.assertEqual(self.keys(), [3, 2, 1])
        self.assertEqual(self.dll.size(), 3)
        self.assertEqual(str(self.dll), "[(3=30) -> (2=20) -> (1=10)]")

    def test_remove_middle_relinks_neighbours(self):
        for node in self.n:
            self.dll.add_to_front(node)
        self.dll.remove(self.n[1])
        self.assertEqual(self.keys(), [3, 1])
        self.assertIs(self.n[2].next, self.n[0])
        self.assertIs(self.n[0].prev, self.n[2])
        self.assertEqual(self.dll.size(), 2)

    def test_move_to_front_keeps_size(self):
        for node in self.n:
            self.dll.add_to_front(node)
        self.dll.move_to_front(self.n[0])
        self.assertEqual(self.keys(), [1, 3, 2])
        self.assertEqual(self.dll.size(), 3)

    def test_remove_last_returns_the_oldest(self):
        for node in self.n:
            self.dll.add_to_front(node)
        self.assertIs(self.dll.remove_last(), self.n[0])
        self.assertIs(self.dll.remove_last(), self.n[1])
        self.assertIs(self.dll.remove_last(), self.n[2])
        self.assertIsNone(self.dll.remove_last())
        self.assertTrue(self.dll.is_empty())

    def test_sentinels_are_linked_when_empty(self):
        self.assertIs(self.dll.head.next, self.dll.tail)
        self.assertIs(self.dll.tail.prev, self.dll.head)

    def test_node_str(self):
        self.assertEqual(str(self.node_mod.CacheNode("k", 5)), "(k=5)")


if __name__ == "__main__":
    unittest.main()
