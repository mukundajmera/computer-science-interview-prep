"""v3-optimized CDN simulator.

Optimizations over v2-extended, each named by the project docs:
1. Chunked large-object caching (PITFALLS #5): large media is cached as
   fixed-size chunks keyed per chunk, and fetch_range pulls only the
   missing byte ranges from the origin instead of a monolithic object -
   a 1 MB view no longer fetches a 10 GB file. When another request is
   already fetching a chunk (the shield returns its COALESCED marker),
   fetch_range falls back to a direct origin range fetch for that
   chunk, so the marker never leaks into object data. A chunk that
   comes back empty is past the end of the object: it is never cached,
   and a range that begins past EOF returns None like a missing object.
2. Tombstone purge with async reclaim (PITFALLS #8): purge stamps an
   in-RAM tombstone that immediately blocks reads (the <150 ms purge
   SLA path), while the cached payload stays resident until the caller
   drains the reclaim queue - no synchronous delete in the purge
   fan-out. A tombstoned entry is never served, not even as stale.
   Tombstones are stamped only for payloads actually resident at the
   edge, and drain_reclaims drops every tombstone it processes, so a
   purge storm against uncached paths cannot grow memory without
   bound. Purge also invalidates the shields' cached copies of the
   object, or a stale shield copy would refill the edge with pre-purge
   bytes on the next fetch.
3. Origin Shield failover (FOLLOW-UPS baseline #2): the edge keeps an
   ordered chain of shields; when the primary errors it fails over to
   the next shield in line, and only when every shield errors does the
   v2 stale-on-error policy apply. fetch, fetch_range and fetch_batch
   all route through the same chain.

v2 behavior is carried over unchanged: cache-key normalization, TTL
expiry with stale-on-error, bounded LRU eviction, and request
coalescing at the shield all keep their v2 semantics so the v1/v2
scenarios pass against this module.
"""

import time
from collections import OrderedDict


class OriginError(Exception):
    """The customer origin is unreachable or erroring (injectable in tests)."""


def normalize_key(path, customer_id="default", allowed_params=None):
    """Build the cache key: customer_id + path + whitelisted, sorted params.

    Parameters not in allowed_params are dropped, so /a?cb=123 and /a?cb=456
    share one cache entry. With no whitelist, all parameters are stripped.
    """
    allowed = set(allowed_params) if allowed_params else set()
    base, sep, query = path.partition("?")
    kept = []
    if sep and query:
        for pair in query.split("&"):
            name, eq, value = pair.partition("=")
            if name and name in allowed:
                kept.append(name + eq + value if eq else name)
    kept.sort()
    normalized = base + ("?" + "&".join(kept) if kept else "")
    return customer_id + ":" + normalized


class _CacheEntry:
    __slots__ = ("value", "stored_at")

    def __init__(self, value, stored_at):
        self.value = value
        self.stored_at = stored_at


class CustomerOrigin:
    def __init__(self):
        self.data_store = {}
        self.fetch_count = 0
        self.range_fetch_count = 0
        self.fail = False

    def put(self, path, data):
        self.data_store[path] = data

    def fetch(self, path):
        self.fetch_count += 1
        if self.fail:
            raise OriginError("origin unreachable")
        return self.data_store.get(path)

    def fetch_range(self, path, start, end):
        """PITFALLS #5: serve one byte range, not the whole object."""
        self.range_fetch_count += 1
        if self.fail:
            raise OriginError("origin unreachable")
        data = self.data_store.get(path)
        if data is None:
            return None
        return data[start:end + 1]


class OriginShield:
    """Same coalescing semantics as v1/v2, plus per-chunk coalescing so
    concurrent range requests for the same chunk collapse into one
    origin range fetch (PITFALLS #1 applied to PITFALLS #5's chunks)."""

    def __init__(self, origin):
        self.origin = origin
        self.cache = {}
        self.in_flight_requests = {}
        self.cache_hit_count = 0
        self.fetch_count = 0

    def fetch(self, path):
        self.fetch_count += 1
        if path in self.cache:
            self.cache_hit_count += 1
            return self.cache[path]

        if path in self.in_flight_requests:
            return "COALESCED"

        self.in_flight_requests[path] = []
        try:
            data = self.origin.fetch(path)
        finally:
            # Always release the in-flight marker, even when the origin
            # errors, or later fetches would be coalesced forever.
            del self.in_flight_requests[path]
        if data is not None:
            self.cache[path] = data
        return data

    def fetch_chunk(self, path, chunk_index, start, end):
        """Coalescing range fetch keyed per chunk."""
        key = "%s#chunk-%d" % (path, chunk_index)
        self.fetch_count += 1
        if key in self.cache:
            self.cache_hit_count += 1
            return self.cache[key]

        if key in self.in_flight_requests:
            return "COALESCED"

        self.in_flight_requests[key] = []
        try:
            data = self.origin.fetch_range(path, start, end)
        finally:
            del self.in_flight_requests[key]
        if data:
            # Truthy, not just non-None: an empty string is a past-EOF
            # chunk, not content, and must never be cached or served.
            self.cache[key] = data
        return data

    def simulate_concurrent_fetches(self, path, num_requests, results):
        self.fetch_count += num_requests
        if path in self.cache:
            self.cache_hit_count += num_requests
            results.extend([self.cache[path]] * num_requests)
            return

        data = self.origin.fetch(path)
        if data is not None:
            self.cache[path] = data
        results.extend([data] * num_requests)


class EdgeNode:
    def __init__(self, shield, ttl=60.0, stale_window=300.0, max_entries=10000,
                 clock=None, chunk_size=2 * 1024 * 1024):
        if ttl < 0:
            raise ValueError("ttl must be >= 0")
        if stale_window < 0:
            raise ValueError("stale_window must be >= 0")
        if max_entries < 1:
            raise ValueError("max_entries must be >= 1")
        if chunk_size < 1:
            raise ValueError("chunk_size must be >= 1")
        # FOLLOW-UPS baseline #2: an ordered failover chain. A single
        # shield (the v2 calling convention) is a chain of one.
        if isinstance(shield, (list, tuple)):
            if not shield:
                raise ValueError("shield chain must not be empty")
            self.shields = list(shield)
        else:
            self.shields = [shield]
        self.ttl = ttl
        self.stale_window = stale_window
        self.max_entries = max_entries
        self._clock = clock if clock is not None else time.time
        self.chunk_size = chunk_size
        self.cache = OrderedDict()  # normalized key -> _CacheEntry, LRU ordered
        self.tombstones = {}  # normalized key -> tombstoned_at
        self.cache_hit_count = 0
        self.stale_served_count = 0
        self.failover_count = 0

    # -- internal helpers -------------------------------------------------

    def _is_fresh(self, entry):
        return self._clock() - entry.stored_at <= self.ttl

    def _lookup_fresh(self, key):
        if key in self.tombstones:
            return None  # purged: reads are blocked until revalidation
        entry = self.cache.get(key)
        if entry is None:
            return None
        if self._is_fresh(entry):
            self.cache.move_to_end(key)  # LRU: a fresh hit refreshes recency
            self.cache_hit_count += 1
            return entry.value
        return None

    def _store(self, key, data):
        self.tombstones.pop(key, None)  # fresh content replaces the tombstone
        self.cache[key] = _CacheEntry(data, self._clock())
        self.cache.move_to_end(key)
        while len(self.cache) > self.max_entries:
            self.cache.popitem(last=False)  # evict least-recently-used

    def _serve_stale_if_allowed(self, key):
        """v2 stale-on-error, narrowed by PITFALLS #8: a tombstoned entry
        is never served, because a purge means the content must go away."""
        if key in self.tombstones:
            return None
        entry = self.cache.get(key)
        if entry is not None and (
            self._clock() - entry.stored_at <= self.ttl + self.stale_window
        ):
            self.stale_served_count += 1
            return entry.value
        return None

    def _fetch_via_chain(self, fetch_one):
        """Try each shield in order; raise the last error when all fail."""
        last_error = None
        for index, shield in enumerate(self.shields):
            try:
                data = fetch_one(shield)
            except OriginError as error:
                last_error = error
                continue
            if index > 0:
                self.failover_count += 1
            return data
        raise last_error

    # -- public API --------------------------------------------------------

    def fetch(self, path, customer_id="default", allowed_params=None):
        key = normalize_key(path, customer_id, allowed_params)

        fresh = self._lookup_fresh(key)
        if fresh is not None:
            return fresh

        normalized_path = key.split(":", 1)[1]
        try:
            data = self._fetch_via_chain(lambda shield: shield.fetch(normalized_path))
        except OriginError:
            stale = self._serve_stale_if_allowed(key)
            if stale is not None:
                return stale
            raise
        if data is not None and data != "COALESCED":
            self._store(key, data)
        return data

    def fetch_batch(self, path, count, results, customer_id="default",
                    allowed_params=None):
        key = normalize_key(path, customer_id, allowed_params)
        fresh = self._lookup_fresh(key)
        if fresh is not None:
            results.extend([fresh] * count)
            return

        normalized_path = key.split(":", 1)[1]
        try:
            # The batch path fails over through the same shield chain as
            # fetch and fetch_range.
            self._fetch_via_chain(
                lambda shield: shield.simulate_concurrent_fetches(
                    normalized_path, count, results))
        except OriginError:
            stale = self._serve_stale_if_allowed(key)
            if stale is not None:
                results.extend([stale] * count)
                return
            raise
        if results and results[0] is not None:
            self._store(key, results[0])

    def fetch_range(self, path, start, end, customer_id="default",
                    allowed_params=None):
        """PITFALLS #5: fetch only the chunks covering [start, end]."""
        if start < 0:
            raise ValueError("start must be >= 0")
        if end < start:
            raise ValueError("end must be >= start")
        base_key = normalize_key(path, customer_id, allowed_params)
        normalized_path = base_key.split(":", 1)[1]
        first_chunk = start // self.chunk_size
        last_chunk = end // self.chunk_size

        chunks = []
        for index in range(first_chunk, last_chunk + 1):
            chunk_key = "%s#chunk-%d" % (base_key, index)
            chunk_start = index * self.chunk_size
            chunk_end = chunk_start + self.chunk_size - 1

            fresh = self._lookup_fresh(chunk_key)
            if fresh is not None:
                chunks.append(fresh)
                continue

            def fetch_chunk_or_direct(shield, index=index,
                                      chunk_start=chunk_start, chunk_end=chunk_end):
                data = shield.fetch_chunk(normalized_path, index, chunk_start, chunk_end)
                if data == "COALESCED":
                    # Another request is mid-fetch on this chunk: take the
                    # bytes straight from the origin so the coalescing
                    # marker never leaks into the assembled object.
                    data = shield.origin.fetch_range(normalized_path, chunk_start, chunk_end)
                return data

            try:
                data = self._fetch_via_chain(fetch_chunk_or_direct)
            except OriginError:
                stale = self._serve_stale_if_allowed(chunk_key)
                if stale is not None:
                    chunks.append(stale)
                    continue
                raise
            if data is None:
                return None  # the object does not exist
            if data == "":
                # Past the end of the object: never cache an empty chunk.
                if not chunks:
                    return None  # the range itself starts past EOF
                break  # assemble only the chunks that exist
            self._store(chunk_key, data)
            chunks.append(data)

        body = "".join(chunks)
        offset = start - first_chunk * self.chunk_size
        if offset >= len(body):
            return None  # the range begins past the end of the object
        return body[offset:offset + (end - start + 1)]

    def purge(self, path, customer_id="default", allowed_params=None):
        """PITFALLS #8: stamp an in-RAM tombstone that blocks reads
        immediately; the payload is reclaimed by drain_reclaims().
        Chunk entries for the same object are tombstoned with it.
        Tombstones are stamped only for payloads resident at the edge,
        so purging a path that was never cached costs no memory. The
        shields' cached copies are invalidated too, or the next fetch
        would refill the edge with pre-purge bytes."""
        key = normalize_key(path, customer_id, allowed_params)
        now = self._clock()
        chunk_prefix = key + "#chunk-"
        for cached_key in list(self.cache):
            if cached_key == key or cached_key.startswith(chunk_prefix):
                self.tombstones[cached_key] = now
        normalized_path = key.split(":", 1)[1]
        shield_chunk_prefix = normalized_path + "#chunk-"
        for shield in self.shields:
            shield.cache.pop(normalized_path, None)
            for shield_key in [k for k in shield.cache
                               if k.startswith(shield_chunk_prefix)]:
                del shield.cache[shield_key]

    def drain_reclaims(self):
        """Physically drop tombstoned payloads (the async reclaim step).
        Every processed tombstone is dropped - including one whose
        payload was already LRU-evicted - so the tombstone map stays
        bounded. Returns the reclaimed keys."""
        reclaimed = []
        for key in list(self.tombstones):
            if key in self.cache:
                del self.cache[key]
                reclaimed.append(key)
            del self.tombstones[key]
        return reclaimed
