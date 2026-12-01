import importlib.util
import os
import sys
import unittest


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v2 = _load("chat_platform_v2", "../v2-extended/chat_platform_v2.py")
v3 = _load("config_cache_v3", "../v3-optimized/config_cache_v3.py")


class TestConfigCacheV3(unittest.TestCase):
    def test_v3_reuses_shared_v2_module(self):
        self.assertIs(v2, v3.v2)
        self.assertEqual(300, v3.CONFIG_CACHE_TTL_SECONDS)

    def test_burst_within_ttl_reads_store_once(self):
        # Measurable difference, exact counts: five chat requests inside
        # the TTL window cost one store read with the cache, five without.
        for service_cls, expected_reads in (
                (v3.UncachedConfigService, 5),
                (v3.CachedConfigService, 1)):
            store = v3.ConfigStore({"t1": {"system_prompt": "hi"}})
            service = service_cls(store)
            for index in range(5):
                config = service.get_config("t1", now_s=index * 10)
                self.assertEqual("hi", config["system_prompt"])
            self.assertEqual(expected_reads, store.reads)

    def test_ttl_expiry_refetches(self):
        store = v3.ConfigStore({"t1": {"system_prompt": "hi"}})
        service = v3.CachedConfigService(store)
        service.get_config("t1", now_s=0)
        service.get_config("t1", now_s=v3.CONFIG_CACHE_TTL_SECONDS + 1)
        self.assertEqual(2, store.reads)
        self.assertEqual(0, service.cache.hits)
        self.assertEqual(2, service.cache.misses)

    def test_admin_update_invalidates_before_next_read(self):
        store = v3.ConfigStore({"t1": {"system_prompt": "old"}})
        service = v3.CachedConfigService(store)
        self.assertEqual("old",
                         service.get_config("t1", now_s=0)["system_prompt"])
        service.update_config("t1", {"system_prompt": "new"}, now_s=10)
        # Well inside the TTL, but the invalidation event cleared the entry.
        self.assertEqual("new",
                         service.get_config("t1", now_s=20)["system_prompt"])
        self.assertEqual(1, service.bus.published)
        self.assertEqual(2, store.reads)

    def test_invalidation_fans_out_to_all_caches(self):
        store = v3.ConfigStore({"t1": {"system_prompt": "v1"}})
        bus = v3.InvalidationBus()
        pod_a = v3.CachedConfigService(store, bus=bus)
        pod_b = v3.CachedConfigService(store, bus=bus)
        pod_a.get_config("t1", now_s=0)
        pod_b.get_config("t1", now_s=0)
        store.set("t1", {"system_prompt": "v2"})
        bus.publish_invalidation("t1")
        # Both pods re-read after the event; stale entries are gone.
        self.assertEqual("v2", pod_a.get_config("t1", now_s=5)[
            "system_prompt"])
        self.assertEqual("v2", pod_b.get_config("t1", now_s=5)[
            "system_prompt"])
        self.assertEqual(4, store.reads)

    def test_unknown_tenant_raises(self):
        service = v3.CachedConfigService(v3.ConfigStore())
        with self.assertRaises(KeyError):
            service.get_config("ghost", now_s=0)


if __name__ == '__main__':
    unittest.main()
