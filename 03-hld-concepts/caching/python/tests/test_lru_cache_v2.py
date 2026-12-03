"""
Tests for Caching v2 Realistic: the LRUCache track.

The unmarked test_cache.py already covers the happy paths (eviction,
hit rate, get_or_compute, capacity, thread safety). This marker-named
suite pins the sharper edges: re-put semantics, miss accounting on
expiry, cleanup selectivity, stat resets and loader edge cases. Time is
mocked, never slept on.
"""
import unittest
import sys
import os
from unittest import mock

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-realistic'))
sys.modules.pop('lru_cache', None)

from lru_cache import LRUCache


class TestLRUReputSemantics(unittest.TestCase):
    def test_reput_existing_key_never_evicts(self):
        cache = LRUCache(2)
        cache.put("a", 1)
        cache.put("b", 2)
        cache.put("a", 10)  # refresh, not an insert
        self.assertEqual(cache.size(), 2)
        self.assertEqual(cache.stats.evictions, 0)
        self.assertEqual(cache.get("a"), 10)

    def test_reput_makes_key_most_recent(self):
        cache = LRUCache(2)
        cache.put("a", 1)
        cache.put("b", 2)
        cache.put("a", 10)   # a is now most recently used
        cache.put("c", 3)    # must evict b, not a
        self.assertIsNone(cache.get("b"))
        self.assertEqual(cache.get("a"), 10)
        self.assertEqual(cache.get("c"), 3)

    def test_eviction_exactly_at_capacity(self):
        cache = LRUCache(2)
        cache.put("a", 1)
        cache.put("b", 2)
        # size == capacity must not evict; only the next insert does
        self.assertEqual(cache.stats.evictions, 0)
        cache.put("c", 3)
        self.assertEqual(cache.stats.evictions, 1)


    def test_get_refreshes_recency(self):
        cache = LRUCache(2)
        cache.put("a", 1)
        cache.put("b", 2)
        cache.get("a")       # a is now most recently used
        cache.put("c", 3)    # must evict b
        self.assertIsNone(cache.get("b"))
        self.assertEqual(cache.get("a"), 1)


class TestLRUExpiryAccounting(unittest.TestCase):
    def test_expired_get_counts_miss_and_drops_entry(self):
        cache = LRUCache(4)
        with mock.patch("lru_cache.time.time", return_value=1000.0):
            cache.put("k", "v", ttl_seconds=10)
        with mock.patch("lru_cache.time.time", return_value=1011.0):
            self.assertIsNone(cache.get("k"))
        self.assertEqual(cache.stats.misses, 1)
        self.assertEqual(cache.stats.hits, 0)
        self.assertEqual(cache.size(), 0)

    def test_cleanup_removes_only_expired(self):
        cache = LRUCache(4)
        with mock.patch("lru_cache.time.time", return_value=1000.0):
            cache.put("old", 1, ttl_seconds=5)
            cache.put("fresh", 2, ttl_seconds=500)
        with mock.patch("lru_cache.time.time", return_value=1010.0):
            removed = cache.cleanup()
        self.assertEqual(removed, 1)
        self.assertEqual(cache.size(), 1)
        with mock.patch("lru_cache.time.time", return_value=1010.0):
            self.assertEqual(cache.get("fresh"), 2)


class TestLRULoaderAndStats(unittest.TestCase):
    def test_loader_returning_none_is_not_cached(self):
        cache = LRUCache(2)
        calls = []

        def loader():
            calls.append(1)
            return None

        self.assertIsNone(cache.get_or_compute("k", loader))
        self.assertIsNone(cache.get_or_compute("k", loader))
        self.assertEqual(len(calls), 2)
        self.assertEqual(cache.size(), 0)

    def test_clear_resets_entries_and_stats(self):
        cache = LRUCache(2)
        cache.put("a", 1)
        cache.get("a")
        cache.get("missing")
        cache.clear()
        self.assertEqual(cache.size(), 0)
        self.assertEqual(cache.stats.hits, 0)
        self.assertEqual(cache.stats.misses, 0)


if __name__ == "__main__":
    unittest.main()
