"""Tests for the v2-extended track of the LRU cache example.

lru_cache.py in v2 is the v1 file, so the shared LRU rules are checked again
against the v2 folder. v2 adds cache_entry.py (TTL entry, eviction causes) and
cache_statistics.py, which no cache class uses yet. Time is faked, not slept.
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

VERSION_DIR = TEST_DIR.parent / "v2-extended"
MODULES = ["cache_node", "lru_cache", "cache_entry", "cache_statistics", "concurrent_lru_cache"]


class VersionCase(unittest.TestCase):
    """Loads the v2-extended modules for one test and drops them afterwards."""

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


class FakeClock(object):
    """Stands in for the time module: time() returns a settable value in seconds."""

    def __init__(self, now_ms):
        self.now_ms = now_ms

    def time(self):
        return self.now_ms / 1000.0


class V2Case(VersionCase):
    def setUp(self):
        super().setUp()
        self.entry_mod = importlib.import_module("cache_entry")
        self.stats_mod = importlib.import_module("cache_statistics")
        self.clock = FakeClock(1000000)
        patcher = mock.patch.object(self.entry_mod, "time", self.clock)
        patcher.start()
        self.addCleanup(patcher.stop)

    def entry(self, ttl_ms=-1):
        return self.entry_mod.CacheEntry("k", "v", ttl_ms)


class TestCacheEntry(V2Case):
    def test_no_ttl_never_expires(self):
        e = self.entry()
        self.assertEqual(e.expires_at, -1)
        self.clock.now_ms += 10 ** 9
        self.assertFalse(e.is_expired())
        self.assertEqual(e.remaining_ttl_ms(), -1)

    def test_zero_and_negative_ttl_mean_no_expiry(self):
        # Pinned as current behavior: only ttl_ms > 0 sets an expiry time.
        for ttl in (0, -5):
            e = self.entry(ttl)
            self.assertEqual(e.expires_at, -1)
            self.assertFalse(e.is_expired())

    def test_ttl_sets_expires_at(self):
        e = self.entry(500)
        self.assertEqual(e.created_at, 1000000)
        self.assertEqual(e.expires_at, 1000500)

    def test_expiry_boundary_is_strictly_after(self):
        e = self.entry(500)
        self.clock.now_ms = 1000500
        self.assertFalse(e.is_expired())
        self.clock.now_ms = 1000501
        self.assertTrue(e.is_expired())

    def test_remaining_ttl_counts_down_and_stops_at_zero(self):
        e = self.entry(500)
        self.assertEqual(e.remaining_ttl_ms(), 500)
        self.clock.now_ms += 200
        self.assertEqual(e.remaining_ttl_ms(), 300)
        self.clock.now_ms += 10000
        self.assertEqual(e.remaining_ttl_ms(), 0)

    def test_touch_counts_accesses(self):
        e = self.entry()
        self.assertEqual(e.access_count, 0)
        e.touch()
        e.touch()
        self.assertEqual(e.access_count, 2)

    def test_str_and_links(self):
        e = self.entry()
        self.assertEqual(str(e), "(k=v)")
        self.assertIsNone(e.prev)
        self.assertIsNone(e.next)

    def test_eviction_cause_values(self):
        cause = self.entry_mod.EvictionCause
        self.assertEqual([c.value for c in cause], ["CAPACITY", "EXPIRED", "EXPLICIT", "REPLACED"])


class TestEntryList(V2Case):
    def setUp(self):
        super().setUp()
        self.dll = self.entry_mod.DoublyLinkedList()
        self.items = [self.entry_mod.CacheEntry(k, k) for k in (1, 2, 3)]

    def keys(self):
        out, cur = [], self.dll.head.next
        while cur is not self.dll.tail:
            out.append(cur.key)
            cur = cur.next
        return out

    def test_front_insert_move_and_remove_last(self):
        for item in self.items:
            self.dll.add_to_front(item)
        self.assertEqual(self.keys(), [3, 2, 1])
        self.dll.move_to_front(self.items[0])
        self.assertEqual(self.keys(), [1, 3, 2])
        self.assertIs(self.dll.remove_last(), self.items[1])
        self.assertEqual(self.dll.size(), 2)
        self.assertEqual(str(self.dll), "[(1=1) -> (3=3)]")

    def test_empty_remove_last_is_none(self):
        self.assertTrue(self.dll.is_empty())
        self.assertIsNone(self.dll.remove_last())

    def test_remove_middle(self):
        for item in self.items:
            self.dll.add_to_front(item)
        self.dll.remove(self.items[1])
        self.assertEqual(self.keys(), [3, 1])


class TestCacheStatistics(V2Case):
    def setUp(self):
        super().setUp()
        self.s = self.stats_mod.CacheStatistics()

    def test_starts_at_zero(self):
        self.assertEqual((self.s.hits, self.s.misses, self.s.evictions,
                          self.s.expirations, self.s.puts, self.s.removes), (0, 0, 0, 0, 0, 0))
        self.assertEqual(self.s.total_requests, 0)
        self.assertEqual(self.s.hit_ratio, 0.0)

    def test_each_recorder_moves_its_own_counter(self):
        s = self.s
        s.record_hit()
        s.record_miss()
        s.record_miss()
        s.record_eviction()
        s.record_expiration()
        s.record_put()
        s.record_put()
        s.record_put()
        s.record_remove()
        self.assertEqual((s.hits, s.misses, s.evictions, s.expirations, s.puts, s.removes),
                         (1, 2, 1, 1, 3, 1))
        self.assertEqual(s.total_requests, 3)

    def test_ratios(self):
        for _ in range(8):
            self.s.record_hit()
        for _ in range(2):
            self.s.record_miss()
        self.assertAlmostEqual(self.s.hit_ratio, 0.8)
        self.assertAlmostEqual(self.s.miss_ratio, 0.2)

    def test_miss_ratio_with_no_requests_is_one(self):
        # Pinned as current behavior: miss_ratio is 1 - hit_ratio, so it is 1.0 with no requests.
        self.assertEqual(self.s.miss_ratio, 1.0)

    def test_reset(self):
        self.s.record_hit()
        self.s.record_put()
        self.s.record_remove()
        self.s.reset()
        self.assertEqual(self.s, self.stats_mod.CacheStatistics())

    def test_str(self):
        self.s.record_hit()
        self.s.record_miss()
        self.s.record_miss()
        self.s.record_miss()
        self.assertEqual(str(self.s),
                         "CacheStatistics(hits=1, misses=3, hitRatio=25.00%, evictions=0, "
                         "expirations=0, puts=0, removes=0)")


class TestV2ShapePinned(V2Case):
    def test_v2_lru_cache_does_not_use_entries_statistics_or_ttl(self):
        # Pinned as current behavior: lru_cache.py in v2 is the v1 file. The TTL entry,
        # the statistics class and the eviction causes exist in their own modules only.
        text = (VERSION_DIR / "lru_cache.py").read_text(encoding="utf-8")
        self.assertNotIn("cache_entry", text)
        self.assertNotIn("CacheStatistics", text)
        self.assertNotIn("ttl", text.lower())
        c = self.cache(2)
        for name in ("stats", "statistics", "hits", "set_eviction_listener", "put_with_ttl"):
            self.assertFalse(hasattr(c, name), name)


if __name__ == "__main__":
    unittest.main()
