"""Tests for the Proxy v3 caching proxy."""
import importlib.util
import os
import unittest
from unittest import mock

HERE = os.path.dirname(os.path.abspath(__file__))
_path = os.path.join(HERE, "..", "v3-advanced", "caching_proxy.py")
_spec = importlib.util.spec_from_file_location("caching_proxy_v3_under_test", _path)
cp = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(cp)


class CountingService(cp.DataService):
    def __init__(self):
        self.data = {"k": "v"}
        self.fetches = 0

    def fetch_data(self, key):
        self.fetches += 1
        return self.data.get(key)

    def update_data(self, key, value):
        self.data[key] = value


class TestCachingProxyV3(unittest.TestCase):
    def setUp(self):
        self.service = CountingService()
        self.proxy = cp.CachingDataServiceProxy(self.service, ttl_seconds=60)

    def test_second_fetch_is_served_from_cache(self):
        self.assertEqual(self.proxy.fetch_data("k"), "v")
        self.assertEqual(self.proxy.fetch_data("k"), "v")
        self.assertEqual(self.service.fetches, 1)
        self.assertEqual((self.proxy.hits, self.proxy.misses), (1, 1))
        self.assertEqual(self.proxy.get_stats(), "Hits: 1, Misses: 1, Rate: 50.0%")

    def test_update_writes_through_and_invalidates(self):
        self.proxy.fetch_data("k")
        self.proxy.update_data("k", "new")
        self.assertEqual(self.service.data["k"], "new")
        self.assertEqual(self.proxy.fetch_data("k"), "new")
        self.assertEqual(self.service.fetches, 2)

    def test_missing_key_is_not_cached(self):
        self.assertIsNone(self.proxy.fetch_data("nope"))
        self.assertIsNone(self.proxy.fetch_data("nope"))
        self.assertEqual(self.service.fetches, 2)
        self.assertEqual(self.proxy.misses, 2)

    def test_expired_entry_is_refetched(self):
        with mock.patch.object(cp.time, "time", return_value=1000.0):
            self.proxy.fetch_data("k")
        with mock.patch.object(cp.time, "time", return_value=1059.0):
            self.proxy.fetch_data("k")
        self.assertEqual(self.service.fetches, 1)
        with mock.patch.object(cp.time, "time", return_value=1061.0):
            self.proxy.fetch_data("k")
        self.assertEqual(self.service.fetches, 2)
        self.assertEqual((self.proxy.hits, self.proxy.misses), (1, 2))

    def test_clear_cache_forces_refetch(self):
        self.proxy.fetch_data("k")
        self.proxy.clear_cache()
        self.proxy.fetch_data("k")
        self.assertEqual(self.service.fetches, 2)

    def test_hit_rate_is_zero_before_any_fetch(self):
        self.assertEqual(self.proxy.hit_rate, 0.0)

    def test_stale_read_when_backend_changes_behind_the_proxy(self):
        # Pinned as current behavior: writes that bypass the proxy are not seen until expiry.
        self.proxy.fetch_data("k")
        self.service.update_data("k", "changed")
        self.assertEqual(self.proxy.fetch_data("k"), "v")


if __name__ == "__main__":
    unittest.main()
