"""Tests for the v3-optimized track of the LRU cache example.

lru_cache.py in v3 is the v1 file, so the shared LRU rules are checked again
against the v3 folder. v3 adds ConcurrentLRUCache, a cache split into segments
with one lock each. Thread tests use barriers and held locks, not sleeps.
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

VERSION_DIR = TEST_DIR.parent / "v3-optimized"
MODULES = ["cache_node", "lru_cache", "cache_entry", "cache_statistics", "concurrent_lru_cache"]


class VersionCase(unittest.TestCase):
    """Loads the v3-optimized modules for one test and drops them afterwards."""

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


class ConcurrentCase(VersionCase):
    def setUp(self):
        super().setUp()
        self.cc_mod = importlib.import_module("concurrent_lru_cache")
        self.CC = self.cc_mod.ConcurrentLRUCache


class TestConcurrentBasics(ConcurrentCase):
    def test_constructor_validation(self):
        with self.assertRaises(ValueError):
            self.CC(0)
        with self.assertRaises(ValueError):
            self.CC(5, num_segments=0)
        c = self.CC(5)
        self.assertEqual(c.capacity, 5)
        self.assertEqual(len(c._segments), 16)

    def test_put_get_remove_contains_with_one_segment(self):
        c = self.CC(3, num_segments=1)
        c.put("a", 1)
        c.put("b", 2)
        self.assertEqual(c.get("a"), 1)
        self.assertTrue(c.contains_key("b"))
        self.assertEqual(c.remove("b"), 2)
        self.assertIsNone(c.remove("b"))
        self.assertFalse(c.contains_key("b"))
        self.assertEqual(c.size(), 1)

    def test_none_key_is_rejected_everywhere(self):
        c = self.CC(3)
        for call in (lambda: c.get(None), lambda: c.put(None, 1),
                     lambda: c.remove(None), lambda: c.contains_key(None)):
            with self.assertRaises(ValueError):
                call()

    def test_one_segment_is_an_exact_lru(self):
        c = self.CC(2, num_segments=1)
        c.put("a", 1)
        c.put("b", 2)
        c.get("a")
        c.put("c", 3)
        self.assertTrue(c.contains_key("a"))
        self.assertFalse(c.contains_key("b"))
        self.assertTrue(c.contains_key("c"))
        self.assertEqual(c.size(), 2)

    def test_update_refreshes_without_evicting(self):
        c = self.CC(2, num_segments=1)
        c.put("a", 1)
        c.put("b", 2)
        c.put("a", 10)
        self.assertEqual(c.size(), 2)
        c.put("c", 3)
        self.assertEqual(c.get("a"), 10)
        self.assertFalse(c.contains_key("b"))

    def test_clear(self):
        c = self.CC(8, num_segments=4)
        for i in range(8):
            c.put(i, i)
        c.clear()
        self.assertEqual(c.size(), 0)
        self.assertIsNone(c.get(3))
        c.put(3, 33)
        self.assertEqual(c.get(3), 33)

    def test_keys_are_sharded_by_hash(self):
        c = self.CC(8, num_segments=2)
        for i in range(4):
            c.put(i, i)
        self.assertEqual(sorted(c._segments[0].cache), [0, 2])
        self.assertEqual(sorted(c._segments[1].cache), [1, 3])

    def test_segment_capacity_rounds_up(self):
        c = self.CC(10, num_segments=4)
        self.assertEqual([s.capacity for s in c._segments], [3, 3, 3, 3])

    def test_total_size_can_exceed_capacity_after_rounding(self):
        # Pinned as current behavior: 4 segments of 3 hold up to 12 entries for capacity 10.
        c = self.CC(10, num_segments=4)
        for i in range(40):
            c.put(i, i)
        self.assertEqual(c.size(), 12)
        self.assertGreater(c.size(), c.capacity)

    def test_a_crowded_segment_evicts_before_the_cache_is_full(self):
        # Pinned as current behavior: capacity 3 over 2 segments gives 2 per segment,
        # so three keys that hash to segment 0 leave only two entries.
        c = self.CC(3, num_segments=2)
        for key in (0, 2, 4):
            c.put(key, key)
        self.assertEqual(c.size(), 2)
        self.assertFalse(c.contains_key(0))


class TestConcurrentStatistics(ConcurrentCase):
    def test_hits_misses_evictions_and_ratio(self):
        c = self.CC(2, num_segments=1)
        c.put("a", 1)
        c.put("b", 2)
        c.get("a")
        c.get("zz")
        c.get("zz")
        c.put("c", 3)
        self.assertEqual((c.hits, c.misses, c.evictions), (1, 2, 1))
        self.assertAlmostEqual(c.hit_ratio, 1 / 3)

    def test_ratio_is_zero_without_requests(self):
        self.assertEqual(self.CC(2).hit_ratio, 0.0)

    def test_contains_key_and_put_do_not_count_as_requests(self):
        c = self.CC(2, num_segments=1)
        c.put("a", 1)
        c.contains_key("a")
        c.contains_key("zz")
        self.assertEqual((c.hits, c.misses), (0, 0))

    def test_reset_statistics_keeps_entries(self):
        c = self.CC(2, num_segments=1)
        c.put("a", 1)
        c.get("a")
        c.get("x")
        c.put("b", 2)
        c.put("c", 3)
        c.reset_statistics()
        self.assertEqual((c.hits, c.misses, c.evictions), (0, 0, 0))
        self.assertEqual(c.size(), 2)

    def test_statistics_sum_over_segments(self):
        c = self.CC(8, num_segments=2)
        c.put(0, 0)
        c.put(1, 1)
        c.get(0)
        c.get(1)
        c.get(2)
        self.assertEqual((c.hits, c.misses), (2, 1))
        self.assertEqual(c._segments[0].hits, 1)
        self.assertEqual(c._segments[1].hits, 1)

    def test_str(self):
        c = self.CC(4, num_segments=1)
        c.put("a", 1)
        c.get("a")
        c.get("b")
        self.assertEqual(str(c), "ConcurrentLRUCache{capacity=4, size=1, hits=1, misses=1, hitRatio=50.00%}")


class TestConcurrentThreads(ConcurrentCase):
    def run_all(self, jobs):
        with ThreadPoolExecutor(max_workers=len(jobs)) as pool:
            for f in [pool.submit(j) for j in jobs]:
                f.result(timeout=20)

    def test_stress_keeps_size_and_stats_sane(self):
        cache = self.CC(1000, num_segments=16)

        def worker(tid):
            for i in range(1000):
                cache.put("key_%d_%d" % (tid, i), i)
            for i in range(1000):
                cache.get("key_%d_%d" % (tid, i))
            for i in range(0, 1000, 2):
                cache.remove("key_%d_%d" % (tid, i))

        self.run_all([lambda t=t: worker(t) for t in range(8)])
        self.assertLessEqual(cache.size(), 16 * 63)  # 16 segments of ceil(1000/16)
        self.assertGreater(cache.hits, 0)
        self.assertGreater(cache.misses, 0)
        self.assertEqual(cache.hits + cache.misses, 8 * 1000)

    def test_no_lost_updates_on_one_segment(self):
        cache = self.CC(100000, num_segments=1)
        start = threading.Barrier(8)

        def worker(tid):
            start.wait(5)
            for i in range(500):
                cache.put((tid, i), i)
            for i in range(500):
                self.assertEqual(cache.get((tid, i)), i)

        self.run_all([lambda t=t: worker(t) for t in range(8)])
        self.assertEqual(cache.size(), 4000)
        self.assertEqual(cache.hits, 4000)
        self.assertEqual(cache.misses, 0)
        self.assertEqual(cache._segments[0].list.size(), 4000)

    def test_a_held_segment_lock_blocks_only_that_segment(self):
        cache = self.CC(8, num_segments=2)
        cache.put(0, "even")
        cache.put(1, "odd")
        done = {"even": threading.Event(), "odd": threading.Event()}

        def reader(name, key):
            cache.get(key)
            done[name].set()

        cache._segments[0].lock.acquire()
        try:
            t_even = threading.Thread(target=reader, args=("even", 0))
            t_odd = threading.Thread(target=reader, args=("odd", 1))
            t_even.start()
            t_odd.start()
            self.assertTrue(done["odd"].wait(5), "other segment must not be blocked")
            self.assertFalse(done["even"].wait(0.3), "get must wait for its segment lock")
        finally:
            cache._segments[0].lock.release()
        self.assertTrue(done["even"].wait(5))
        t_even.join(5)
        t_odd.join(5)

    def test_every_operation_waits_for_its_segment_lock(self):
        ops = {
            "get": lambda c: c.get(0),
            "put": lambda c: c.put(0, "x"),
            "remove": lambda c: c.remove(0),
            "contains_key": lambda c: c.contains_key(0),
            "size": lambda c: c.size(),
            "clear": lambda c: c.clear(),
        }
        for name, op in ops.items():
            cache = self.CC(8, num_segments=2)
            cache.put(0, "even")
            done = threading.Event()

            def run():
                op(cache)
                done.set()

            cache._segments[0].lock.acquire()
            try:
                t = threading.Thread(target=run)
                t.start()
                self.assertFalse(done.wait(0.2), name + " ran without the segment lock")
            finally:
                cache._segments[0].lock.release()
            self.assertTrue(done.wait(5), name)
            t.join(5)

    def test_concurrent_writers_to_a_small_cache_never_exceed_capacity(self):
        cache = self.CC(8, num_segments=1)
        start = threading.Barrier(6)

        def worker(tid):
            start.wait(5)
            for i in range(300):
                cache.put((tid, i % 20), i)
                cache.get((tid, (i + 3) % 20))

        self.run_all([lambda t=t: worker(t) for t in range(6)])
        self.assertEqual(cache.size(), 8)
        self.assertEqual(cache._segments[0].list.size(), 8)


if __name__ == "__main__":
    unittest.main()
