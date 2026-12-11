"""Bounded response cache with a per-entry TTL and least-recently-used eviction."""

import threading
import time
from collections import OrderedDict
from typing import Callable, Optional

from cache_key_v3 import CacheKey
from cached_response_v3 import CachedResponse


class ResponseCache:
    """Keeps at most ``max_entries`` responses, each for at most ``ttl_ms``.

    Two limits act together:

    * **TTL**: an entry older than ``ttl_ms`` is a miss and is dropped by the
      read that found it stale, so steady traffic to one path cannot keep a
      stale body alive.
    * **Size cap**: when a new entry would exceed ``max_entries``, the entry
      whose last read or write is oldest is evicted. A write counts as a use,
      which is why a hot key survives a stream of one-off keys.

    The clock is injectable so tests advance time instead of sleeping. Reads and
    writes are serialized on one lock: a hit is a dict lookup plus a response
    copy, so the critical section is short. A cache that measured contention
    here would move to per-segment caches next.

    Time Complexity: O(1) average for get and put, O(E) for a sweep of E entries.
    Space Complexity: O(max_entries).
    """

    def __init__(
        self,
        max_entries: int,
        ttl_ms: int,
        clock: Optional[Callable[[], int]] = None,
    ) -> None:
        if max_entries <= 0:
            raise ValueError("max_entries must be positive")
        if ttl_ms <= 0:
            raise ValueError("ttl_ms must be positive")
        self._max_entries = max_entries
        self._ttl_ms = ttl_ms
        self._clock = clock if clock is not None else (lambda: int(time.time() * 1000))
        self._entries = OrderedDict()  # type: OrderedDict
        self._lock = threading.RLock()
        self._hits = 0
        self._misses = 0
        self._evictions = 0
        self._expirations = 0

    def get(self, key: CacheKey) -> Optional[CachedResponse]:
        """Return the cached response for ``key``, or ``None`` on a miss."""
        if key is None:
            raise ValueError("key must not be None")
        with self._lock:
            cached = self._entries.get(key)
            if cached is None:
                self._misses += 1
                return None
            if self._is_expired(cached, self._clock()):
                del self._entries[key]
                self._expirations += 1
                self._misses += 1
                return None
            self._entries.move_to_end(key)
            self._hits += 1
            return cached

    def put(self, key: CacheKey, response) -> None:
        """Store a live response under ``key``, stamped with this cache's clock."""
        if key is None:
            raise ValueError("key must not be None")
        if response is None:
            raise ValueError("response must not be None")
        with self._lock:
            self._store(key, CachedResponse.from_response(response, self._clock()))

    def put_cached(self, key: CacheKey, cached: CachedResponse) -> None:
        """Store an already built snapshot under ``key``."""
        if key is None:
            raise ValueError("key must not be None")
        if cached is None:
            raise ValueError("cached must not be None")
        with self._lock:
            self._store(key, cached)

    def _store(self, key: CacheKey, cached: CachedResponse) -> None:
        if key in self._entries:
            self._entries[key] = cached
            self._entries.move_to_end(key)
            return
        if len(self._entries) >= self._max_entries:
            self._entries.popitem(last=False)
            self._evictions += 1
        self._entries[key] = cached

    def clear(self) -> None:
        with self._lock:
            self._entries.clear()

    def evict_expired(self) -> int:
        """Drop every expired entry and report how many went."""
        with self._lock:
            now = self._clock()
            stale = [k for k, v in self._entries.items() if self._is_expired(v, now)]
            for key in stale:
                del self._entries[key]
            self._expirations += len(stale)
            return len(stale)

    def _is_expired(self, cached: CachedResponse, now_ms: int) -> bool:
        return now_ms - cached.stored_at_ms >= self._ttl_ms

    @property
    def size(self) -> int:
        with self._lock:
            return len(self._entries)

    @property
    def hits(self) -> int:
        with self._lock:
            return self._hits

    @property
    def misses(self) -> int:
        with self._lock:
            return self._misses

    @property
    def evictions(self) -> int:
        with self._lock:
            return self._evictions

    @property
    def expirations(self) -> int:
        with self._lock:
            return self._expirations

    @property
    def hit_rate(self) -> float:
        with self._lock:
            total = self._hits + self._misses
            return 0.0 if total == 0 else float(self._hits) / float(total)

    @property
    def max_entries(self) -> int:
        return self._max_entries

    @property
    def ttl_ms(self) -> int:
        return self._ttl_ms
