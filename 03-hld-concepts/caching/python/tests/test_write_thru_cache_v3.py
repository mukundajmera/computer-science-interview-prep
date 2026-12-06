"""
Tests for Caching v3 Production: the WriteThruCache track.

The unmarked test_cache.py covers the happy paths (write-through,
load-on-miss, stampede prevention, statistics, invalidate, shutdown).
This marker-named suite pins the failure and ordering edges: data
source exceptions, None loads, eviction order and accounting, remove vs
invalidate, expiry reloads, warm-up and immediate expiry. Time is
mocked, never slept on. Every cache is shut down so the background
cleanup thread cannot leak between tests.
"""
import contextlib
import io
import threading
import unittest
import sys
import os
from unittest import mock

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-production'))
sys.modules.pop('write_thru_cache', None)

from write_thru_cache import InMemoryDataSource, WriteThruCache


class FailingDataSource:
    """Data source whose get/put/delete raise on demand."""

    def __init__(self):
        self.store = {}
        self.fail_get = False
        self.fail_put = False
        self.fail_delete = False

    def get(self, key):
        if self.fail_get:
            raise RuntimeError("source down")
        return self.store.get(key)

    def put(self, key, value):
        if self.fail_put:
            raise RuntimeError("source down")
        self.store[key] = value

    def delete(self, key):
        if self.fail_delete:
            raise RuntimeError("source down")
        self.store.pop(key, None)


class WriteThruTestCase(unittest.TestCase):
    def make_cache(self, source, capacity=4, ttl=60):
        cache = WriteThruCache(capacity, ttl, source, cleanup_interval_seconds=3600)
        self.addCleanup(cache.shutdown)
        return cache


class TestDataSourceFailures(WriteThruTestCase):
    def test_source_exception_on_get_returns_none_without_load(self):
        source = FailingDataSource()
        source.fail_get = True
        cache = self.make_cache(source)
        self.assertIsNone(cache.get("k"))
        self.assertEqual(cache.stats.misses, 1)
        self.assertEqual(cache.stats.loads, 0)
        self.assertEqual(cache.size(), 0)

    def test_none_from_source_is_not_cached(self):
        source = InMemoryDataSource()
        cache = self.make_cache(source)
        self.assertIsNone(cache.get("absent"))
        self.assertIsNone(cache.get("absent"))
        self.assertEqual(source.get_call_count(), 2)
        self.assertEqual(cache.stats.loads, 0)

    def test_put_survives_write_through_failure(self):
        source = FailingDataSource()
        source.fail_put = True
        cache = self.make_cache(source)
        cache.put("k", "v")
        # the entry is cached even though the source rejected it
        self.assertEqual(cache.stats.write_thrus, 0)
        source.fail_put = False
        source.fail_get = True  # prove the value is served from cache
        self.assertEqual(cache.get("k"), "v")


class TestEvictionOrder(WriteThruTestCase):
    def test_lru_eviction_order_and_stat(self):
        source = InMemoryDataSource()
        cache = self.make_cache(source, capacity=2)
        cache.put("a", 1)
        cache.put("b", 2)
        cache.get("a")          # a is now most recently used
        cache.put("c", 3)       # evicts b
        self.assertEqual(cache.stats.evictions, 1)
        # b left the cache but not the source: a get reloads it
        source.reset_call_count()
        self.assertEqual(cache.get("b"), 2)
        self.assertEqual(source.get_call_count(), 1)

    def test_eviction_never_drops_the_source_copy(self):
        source = InMemoryDataSource()
        cache = self.make_cache(source, capacity=1)
        cache.put("a", 1)
        cache.put("b", 2)  # evicts a
        self.assertEqual(source.get("a"), 1)


class TestRemoveInvalidateExpiry(WriteThruTestCase):
    def test_remove_deletes_from_source_invalidate_does_not(self):
        source = InMemoryDataSource()
        cache = self.make_cache(source)
        cache.put("r", 1)
        cache.put("i", 2)
        cache.remove("r")
        self.assertIsNone(source.get("r"))
        cache.invalidate("i")
        self.assertEqual(source.get("i"), 2)
        self.assertEqual(cache.size(), 0)

    def test_expired_entry_reloads_from_source(self):
        source = InMemoryDataSource()
        cache = self.make_cache(source, ttl=10)
        with mock.patch("write_thru_cache.time.time", return_value=1000.0):
            cache.put("k", "v1")
        source.reset_call_count()
        with mock.patch("write_thru_cache.time.time", return_value=1011.0):
            # expired in cache; the source still holds v1 and serves it
            self.assertEqual(cache.get("k"), "v1")
        self.assertEqual(source.get_call_count(), 1)
        self.assertEqual(cache.stats.loads, 1)
        # the reload must not write back through the source: write_thrus
        # is still only the 1 recorded by the put at the top of this test
        self.assertEqual(cache.stats.write_thrus, 1)

    def test_warm_up_loads_each_key_once(self):
        source = InMemoryDataSource()
        source.put("x", 1)
        source.put("y", 2)
        cache = self.make_cache(source)
        cache.warm_up(["x", "y", "absent"])
        self.assertEqual(cache.size(), 2)
        self.assertEqual(source.get_call_count(), 3)
        self.assertEqual(cache.stats.loads, 2)


class TestReputQuirk(WriteThruTestCase):
    def test_reput_at_capacity_evicts_first(self):
        # current behavior quirk: _put_internal enforces capacity BEFORE
        # writing, so refreshing an existing key on a full cache evicts
        # the LRU entry (possibly the very key being refreshed) and
        # counts an eviction. Pinned as observed; java v3 matches.
        cache = self.make_cache(InMemoryDataSource(), capacity=1)
        cache.put("a", 1)
        cache.put("a", 2)  # pure refresh, but evictions increments
        self.assertEqual(cache.stats.evictions, 1)
        self.assertEqual(cache.size(), 1)
        self.assertEqual(cache.get("a"), 2)


class TestDemoMain(unittest.TestCase):
    """The module's demo (main) runs the stampede demo through concurrent.futures."""

    def run_main(self):
        import write_thru_cache
        out = io.StringIO()
        before = {t.ident for t in threading.enumerate()}
        with contextlib.redirect_stdout(out):
            write_thru_cache.main()
        return out.getvalue(), before

    def test_main_runs_to_completion(self):
        # main used to die with NameError at the stampede demo: it calls
        # concurrent.futures.ThreadPoolExecutor and concurrent.futures.wait,
        # but only imported ThreadPoolExecutor by name.
        text, _ = self.run_main()
        self.assertIn("=== Demo Complete ===", text)
        self.assertIn("4. Monitoring & Statistics:", text)

    def test_main_stampede_demo_makes_one_database_call(self):
        text, _ = self.run_main()
        self.assertIn("DB calls: 1", text)

    def test_main_shuts_the_cache_down(self):
        _, before = self.run_main()
        leaked = [t for t in threading.enumerate()
                  if t.ident not in before and t.is_alive() and not t.daemon]
        self.assertEqual(leaked, [])

    def test_module_imports_concurrent_futures(self):
        import write_thru_cache
        self.assertTrue(hasattr(write_thru_cache.concurrent, "futures"))


if __name__ == "__main__":
    unittest.main()
