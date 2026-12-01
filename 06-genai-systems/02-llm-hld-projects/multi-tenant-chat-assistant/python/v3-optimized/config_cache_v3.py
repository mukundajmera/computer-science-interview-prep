"""v3-optimized: the tenant-config cache from DESIGN.md section 3.

The design's config read path: "Chat Service -> Redis cache (TTL: 5 min)
-> PostgreSQL (fallback)", with pub/sub invalidation so an admin update
clears every pod's cache in under a second. v3 implements that cache in
front of an authoritative store and counts the work it saves.

The measurable difference is exact operation counts: authoritative
store reads per burst of chat requests drop from one per request to one
per TTL window (plus one after each invalidation), counted directly,
never wall time.
"""

import importlib.util
import os
import sys


def _load_v2():
    name = "chat_platform_v2"
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), "..", "v2-extended",
        "chat_platform_v2.py"))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v2 = _load_v2()

CONFIG_CACHE_TTL_SECONDS = v2.CONFIG_CACHE_TTL_SECONDS  # 300, verbatim


class ConfigStore(object):
    """PostgreSQL stand-in: the authoritative tenant config."""

    def __init__(self, configs=None):
        self._configs = dict(configs or {})
        self.reads = 0

    def set(self, tenant_id, config):
        self._configs[tenant_id] = dict(config)

    def get(self, tenant_id):
        self.reads += 1
        if tenant_id not in self._configs:
            raise KeyError("unknown tenant %s" % tenant_id)
        return dict(self._configs[tenant_id])


class InvalidationBus(object):
    """Pub/Sub stand-in: admin updates fan out to every cache."""

    def __init__(self):
        self._subscribers = []
        self.published = 0

    def subscribe(self, cache):
        self._subscribers.append(cache)

    def publish_invalidation(self, tenant_id):
        self.published += 1
        for cache in self._subscribers:
            cache.invalidate(tenant_id)


class TenantConfigCache(object):
    """Redis stand-in: TTL entries plus explicit invalidation."""

    def __init__(self, ttl_seconds=CONFIG_CACHE_TTL_SECONDS):
        self.ttl_seconds = ttl_seconds
        self._entries = {}  # tenant_id -> (config, stored_at)
        self.hits = 0
        self.misses = 0

    def get(self, tenant_id, now_s):
        entry = self._entries.get(tenant_id)
        if entry is not None:
            config, stored_at = entry
            if now_s - stored_at < self.ttl_seconds:
                self.hits += 1
                return config
            del self._entries[tenant_id]
        self.misses += 1
        return None

    def put(self, tenant_id, config, now_s):
        self._entries[tenant_id] = (dict(config), now_s)

    def invalidate(self, tenant_id):
        self._entries.pop(tenant_id, None)


class CachedConfigService(object):
    """Read path: cache -> store fallback, with write-through invalidation."""

    def __init__(self, store, cache=None, bus=None):
        self.store = store
        self.cache = cache if cache is not None else TenantConfigCache()
        self.bus = bus if bus is not None else InvalidationBus()
        self.bus.subscribe(self.cache)

    def get_config(self, tenant_id, now_s):
        cached = self.cache.get(tenant_id, now_s)
        if cached is not None:
            return cached
        config = self.store.get(tenant_id)
        self.cache.put(tenant_id, config, now_s)
        return config

    def update_config(self, tenant_id, config, now_s):
        # Admin write path: store first, then publish invalidation so all
        # pods drop the stale entry before their next read.
        self.store.set(tenant_id, config)
        self.bus.publish_invalidation(tenant_id)


class UncachedConfigService(object):
    """Direct DB reads: the trade-off table's rejected alternative."""

    def __init__(self, store):
        self.store = store

    def get_config(self, tenant_id, now_s):
        return self.store.get(tenant_id)
