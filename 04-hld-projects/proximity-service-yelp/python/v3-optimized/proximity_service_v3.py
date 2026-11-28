"""
v3-optimized proximity service.

Improvements over v2-extended (each has dedicated tests):

1. Adaptive cell splitting for dense areas (FOLLOW-UPS.md #3's primary
   suggestion, which v2 deferred to pagination): the index holds cells
   at base precision 6, but a leaf cell whose population passes
   max_cell_size is split one precision deeper (members are re-indexed
   by their longer geohashes), recursively up to max_precision. A split
   cell whose subtree population drains to merge_threshold
   (max_cell_size // 2, hysteresis against oscillation) is merged back.
   A small-radius query over a dense area then examines only the
   matching subcells instead of a whole Manhattan cell;
   last_query_candidates_examined exposes the difference.

2. High-frequency location updates with striped locking (FOLLOW-UPS.md
   "Moving targets" variant): update_location(business_id, lat, lon)
   moves a known business in place (unknown id raises ValueError), and
   v2's single global write lock is replaced by one lock per shard,
   taken in sorted order when a move spans shards. Concurrent updates
   in different regions no longer serialize, and a search locks only
   the shards its 9 cells touch. Metrics live under their own lock, so
   unlike v2 a search never takes a write lock just to count itself.
   Counters are approximate under concurrency (single-word, non-atomic
   updates): observability, not accounting.

3. Bounded query-result cache with cell-precise invalidation
   (PITFALLS.md #4: reads tolerate brief staleness, and the cache is a
   rebuildable accelerator, not the store): search results are cached
   per (center cell, radius, filters) as ranked snapshots, with a TTL
   backstop and an LRU cap at cache_max_entries. Each entry records
   the query cells it covered, and a write invalidates exactly the
   entries whose coverage overlaps the written cell - a business added
   a moment after a cached query is visible in the very next one.
   cache_hits / cache_misses / cache_evictions / cache_invalidations
   are counted.

Shared-state discipline: every index structure is shard-local - a
cell's split markers and population entries live under its shard's
first character and are only ever mutated while holding THAT shard's
lock - and the global businesses map is only mutated while holding the
shard locks of the business's old and new locations (one lock for a
same-shard write, both in sorted order for a move). Lock order
(deadlock freedom): shard locks are taken in sorted shard order; the
meta lock (shard map structure) and the cache lock are each taken
alone, and only ever AFTER shard locks, never before. The cache
is cache-aside: a read racing a write can replay a snapshot taken
just before the write until the TTL or the next write in those cells
(PITFALLS.md #4 accepts this); the reverse race - a stale result
re-cached after the write's invalidation - is closed with per-shard
version stamps, and each skip is counted in cache_races_skipped.
"""

import threading
import time
from collections import OrderedDict
from dataclasses import dataclass
from typing import Dict, List, Optional, Set, Tuple

import geohash_util_v3


@dataclass
class Business:
    id: str
    lat: float
    lon: float
    category: str = ""
    rating: float = 0.0
    open_now: bool = True


class ProximityService:
    def __init__(self, max_cell_size: int = 500, max_precision: int = 12,
                 cache_max_entries: int = 1024, cache_ttl_seconds: float = 30.0):
        if max_cell_size < 1:
            raise ValueError("max_cell_size must be positive")
        if cache_max_entries < 0:
            raise ValueError("cache_max_entries must be >= 0")
        self.base_precision = 6
        self.max_cell_size = max_cell_size
        self.merge_threshold = max(1, max_cell_size // 2)
        self.max_precision = max_precision
        self.cache_max_entries = cache_max_entries
        self.cache_ttl_seconds = cache_ttl_seconds

        self.businesses: Dict[str, Business] = {}
        # Shard key (first geohash character) -> {leaf cell: business ids}.
        # Leaf cells only: a split cell's members live under its children.
        self.shards: Dict[str, Dict[str, Set[str]]] = {}
        # Both shard-local (keyed by the first geohash character, like
        # the cells they describe) and only mutated under that shard's
        # lock: split markers and subtree population for every prefix
        # from base precision down. Prefixes of a cell share its first
        # character, so this partition is exact.
        self.split_cells: Dict[str, Set[str]] = {}
        self.population: Dict[str, Dict[str, int]] = {}
        # Improvement #2: one lock per shard, created under the meta lock.
        self._shard_locks: Dict[str, threading.RLock] = {}
        self._meta_lock = threading.RLock()
        self._shard_versions: Dict[str, int] = {}

        # Improvement #3: LRU cache + reverse index query cell -> keys.
        self._cache: "OrderedDict[tuple, tuple]" = OrderedDict()
        self._cache_cells: Dict[str, Set[tuple]] = {}
        self._cache_lock = threading.Lock()

        self._metrics_lock = threading.Lock()
        self.queries_run = 0
        self.last_query_shards_touched = 0
        self.last_query_candidates_examined = 0
        self.splits = 0
        self.merges = 0
        self.cache_hits = 0
        self.cache_misses = 0
        self.cache_evictions = 0
        self.cache_invalidations = 0
        self.cache_races_skipped = 0

    # -- validation and small helpers -------------------------------------

    @staticmethod
    def _validate_coordinates(lat: float, lon: float):
        if not -90.0 <= lat <= 90.0:
            raise ValueError("latitude out of range: %r" % (lat,))
        if not -180.0 <= lon <= 180.0:
            raise ValueError("longitude out of range: %r" % (lon,))

    @staticmethod
    def _shard_key(geohash: str) -> str:
        return geohash[0]

    def _get_shard_lock(self, shard_key: str) -> threading.RLock:
        """Read path: stripe lock only - a search never creates shard maps."""
        with self._meta_lock:
            lock = self._shard_locks.get(shard_key)
            if lock is None:
                lock = self._shard_locks[shard_key] = threading.RLock()
            return lock

    def _ensure_shard(self, shard_key: str) -> threading.RLock:
        """Write path: the shard map exists by the time its lock is held."""
        with self._meta_lock:
            lock = self._shard_locks.get(shard_key)
            if lock is None:
                lock = self._shard_locks[shard_key] = threading.RLock()
            if shard_key not in self.shards:
                self.shards[shard_key] = {}
            return lock

    def _get_precision_for_radius(self, radius_km: float) -> int:
        if radius_km <= 0.15: return 7
        if radius_km <= 1.2: return 6
        if radius_km <= 5.0: return 5
        if radius_km <= 40.0: return 4
        if radius_km <= 150.0: return 3
        if radius_km <= 1200.0: return 2
        return 1

    # -- index internals (call with the owning shard locks held) ----------

    def _leaf_cell_for(self, lat: float, lon: float) -> str:
        """The unsplit cell holding a point: descend past split cells.
        Call with the cell's shard lock held (split markers are
        shard-local)."""
        cell = geohash_util_v3.encode(lat, lon, self.base_precision)
        split = self.split_cells.get(cell[0], ())
        while cell in split:
            cell = geohash_util_v3.encode(lat, lon, len(cell) + 1)
        return cell

    def _bump_population(self, cell: str, delta: int):
        population = self.population.setdefault(cell[0], {})
        for depth in range(self.base_precision, len(cell) + 1):
            prefix = cell[:depth]
            new_value = population.get(prefix, 0) + delta
            if new_value == 0:
                del population[prefix]
            else:
                population[prefix] = new_value

    def _split_cell(self, cell: str):
        inner = self.shards[cell[0]]
        members = inner.pop(cell)
        self.split_cells.setdefault(cell[0], set()).add(cell)
        self.splits += 1
        population = self.population.setdefault(cell[0], {})
        child_cells = set()
        for business_id in members:
            b = self.businesses[business_id]
            child = geohash_util_v3.encode(b.lat, b.lon, len(cell) + 1)
            inner.setdefault(child, set()).add(business_id)
            population[child] = population.get(child, 0) + 1
            child_cells.add(child)
        for child in child_cells:
            self._maybe_split(child)

    def _maybe_split(self, cell: str):
        while (cell not in self.split_cells.get(cell[0], ())
               and len(self.shards[cell[0]].get(cell, ())) > self.max_cell_size
               and len(cell) < self.max_precision):
            self._split_cell(cell)

    def _merge_cell(self, cell: str):
        """Fold a split cell's subtree back into one leaf at `cell`."""
        inner = self.shards[cell[0]]
        members = set()
        for leaf in [l for l in inner if l.startswith(cell) and len(l) > len(cell)]:
            members |= inner[leaf]
            del inner[leaf]
        # Drop population entries for every removed descendant, leaves
        # and split subtrees alike; population[cell] stays as the total.
        # All of this touches only this shard's maps, under its lock.
        population = self.population.setdefault(cell[0], {})
        for prefix in [p for p in population
                       if p.startswith(cell) and len(p) > len(cell)]:
            del population[prefix]
        split = self.split_cells.get(cell[0], set())
        self.split_cells[cell[0]] = {s for s in split if not s.startswith(cell)}
        inner[cell] = members
        self.merges += 1

    def _maybe_merge_ancestors(self, cell: str):
        split = self.split_cells.get(cell[0], ())
        population = self.population.get(cell[0], {})
        for depth in range(len(cell) - 1, self.base_precision - 1, -1):
            ancestor = cell[:depth]
            if ancestor in split and \
                    population.get(ancestor, 0) <= self.merge_threshold:
                self._merge_cell(ancestor)

    def _insert_locked(self, business: Business):
        cell = self._leaf_cell_for(business.lat, business.lon)
        # setdefault: an upsert's remove step may have just reclaimed the
        # emptied shard map; the shard lock is held, so this is safe.
        inner = self.shards.setdefault(cell[0], {})
        inner.setdefault(cell, set()).add(business.id)
        self._bump_population(cell, 1)
        self._maybe_split(cell)

    def _remove_locked(self, business_id: str) -> Optional[str]:
        """Remove if present. Returns the removed business's base geohash."""
        b = self.businesses.get(business_id)
        if b is None:
            return None
        cell = self._leaf_cell_for(b.lat, b.lon)
        inner = self.shards.get(cell[0], {})
        ids = inner.get(cell)
        if ids is not None:
            ids.discard(business_id)
            if not ids:
                del inner[cell]
        self._bump_population(cell, -1)
        self._maybe_merge_ancestors(cell)
        del self.businesses[business_id]
        if not inner and cell[0] in self.shards:
            # Reclaim the empty shard (meta lock after the shard lock).
            with self._meta_lock:
                if not self.shards.get(cell[0]):
                    del self.shards[cell[0]]
        return geohash_util_v3.encode(b.lat, b.lon, self.base_precision)

    # -- write path ---------------------------------------------------------

    def add_business(self, business: Business):
        self._validate_coordinates(business.lat, business.lon)
        old = self.businesses.get(business.id)  # peek; re-checked under lock
        new_geohash = geohash_util_v3.encode(business.lat, business.lon,
                                             self.base_precision)
        while True:
            shard_keys = {new_geohash[0]}
            if old is not None:
                shard_keys.add(geohash_util_v3.encode(old.lat, old.lon,
                                                      self.base_precision)[0])
            locks = [self._ensure_shard(sk) for sk in sorted(shard_keys)]
            for lock in locks:
                lock.acquire()
            try:
                current = self.businesses.get(business.id)
                if current is not old:
                    old = current
                    continue  # moved under us; retry with the new shard set
                written = []
                if current is not None:
                    written.append(self._remove_locked(business.id))
                self.businesses[business.id] = business
                self._insert_locked(business)
                written.append(new_geohash)
                for sk in shard_keys:
                    self._shard_versions[sk] = self._shard_versions.get(sk, 0) + 1
            finally:
                for lock in reversed(locks):
                    lock.release()
            break
        self._invalidate_written([g for g in written if g])

    def remove_business(self, business_id: str):
        old = self.businesses.get(business_id)
        written = None
        while old is not None:
            shard_key = geohash_util_v3.encode(old.lat, old.lon,
                                               self.base_precision)[0]
            lock = self._get_shard_lock(shard_key)
            lock.acquire()
            try:
                current = self.businesses.get(business_id)
                if current is not old:
                    old = current
                    continue  # moved or removed under us; re-resolve
                written = self._remove_locked(business_id)
                self._shard_versions[shard_key] = self._shard_versions.get(shard_key, 0) + 1
            finally:
                lock.release()
            break
        if written:
            self._invalidate_written([written])

    def update_location(self, business_id: str, lat: float, lon: float):
        """Improvement #2: move a known business in place."""
        self._validate_coordinates(lat, lon)
        old = self.businesses.get(business_id)
        if old is None:
            raise ValueError("unknown business: %r" % (business_id,))
        new_geohash = geohash_util_v3.encode(lat, lon, self.base_precision)
        while True:
            shard_keys = sorted({
                geohash_util_v3.encode(old.lat, old.lon, self.base_precision)[0],
                new_geohash[0],
            })
            locks = [self._ensure_shard(sk) for sk in shard_keys]
            for lock in locks:
                lock.acquire()
            try:
                current = self.businesses.get(business_id)
                if current is None:
                    raise ValueError("unknown business: %r" % (business_id,))
                if current is not old:
                    old = current
                    continue
                written = [self._remove_locked(business_id)]
                moved = Business(id=business_id, lat=lat, lon=lon,
                                 category=current.category,
                                 rating=current.rating,
                                 open_now=current.open_now)
                self.businesses[business_id] = moved
                self._insert_locked(moved)
                written.append(new_geohash)
                for sk in shard_keys:
                    self._shard_versions[sk] = self._shard_versions.get(sk, 0) + 1
            finally:
                for lock in reversed(locks):
                    lock.release()
            break
        self._invalidate_written([g for g in written if g])

    # -- cache internals (call with _cache_lock held) ----------------------

    def _drop_cache_entry(self, key) -> bool:
        entry = self._cache.pop(key, None)
        if entry is None:
            return False
        for cell in entry[2]:
            keys = self._cache_cells.get(cell)
            if keys is not None:
                keys.discard(key)
                if not keys:
                    del self._cache_cells[cell]
        return True

    def _invalidate_written(self, geohashes: List[str]):
        if self.cache_max_entries == 0 or not geohashes:
            return
        with self._cache_lock:
            doomed = set()
            for query_cell in list(self._cache_cells):
                for g in geohashes:
                    if query_cell.startswith(g) or g.startswith(query_cell):
                        doomed |= self._cache_cells[query_cell]
                        break
            for key in doomed:
                if self._drop_cache_entry(key):
                    self.cache_invalidations += 1

    # -- read path ----------------------------------------------------------

    def _search(self, lat: float, lon: float, radius_km: float,
                category: Optional[str] = None,
                min_rating: Optional[float] = None,
                open_now: Optional[bool] = None) -> List[Business]:
        self._validate_coordinates(lat, lon)
        precision = self._get_precision_for_radius(radius_km)
        center = geohash_util_v3.encode(lat, lon, precision)
        query_cells = [center] + geohash_util_v3.get_neighbors(center)

        key = None
        if self.cache_max_entries > 0:
            key = (center, float(radius_km), category, min_rating, open_now)
            now = time.monotonic()
            with self._cache_lock:
                entry = self._cache.get(key)
                if entry is not None and entry[0] >= now:
                    self._cache.move_to_end(key)
                    with self._metrics_lock:
                        self.cache_hits += 1
                    return list(entry[1])
                if entry is not None:
                    self._drop_cache_entry(key)  # TTL expiry
                    with self._metrics_lock:
                        self.cache_evictions += 1
                with self._metrics_lock:
                    self.cache_misses += 1

        shard_keys = sorted({cell[0] for cell in query_cells})
        locks = [self._get_shard_lock(sk) for sk in shard_keys]
        for lock in locks:
            lock.acquire()
        try:
            results = []
            seen = set()
            examined = 0
            touched = set()
            for query_cell in query_cells:
                inner = self.shards.get(query_cell[0])
                if not inner:
                    continue
                touched.add(query_cell[0])
                for leaf, business_ids in inner.items():
                    # A leaf either sits inside the query cell or, when
                    # the query is finer than the base precision, wraps it.
                    if not (leaf.startswith(query_cell) or query_cell.startswith(leaf)):
                        continue
                    for business_id in business_ids:
                        if business_id in seen:
                            continue
                        seen.add(business_id)
                        examined += 1
                        b = self.businesses[business_id]
                        if category is not None and b.category != category:
                            continue
                        if min_rating is not None and b.rating < min_rating:
                            continue
                        if open_now is not None and b.open_now != open_now:
                            continue
                        dist = geohash_util_v3.haversine_distance(lat, lon, b.lat, b.lon)
                        if dist <= radius_km:
                            results.append((dist, b))
            versions = {sk: self._shard_versions.get(sk, 0) for sk in touched}
            with self._metrics_lock:
                self.queries_run += 1
                self.last_query_shards_touched = len(touched)
                self.last_query_candidates_examined = examined
        finally:
            for lock in reversed(locks):
                lock.release()

        results.sort(key=lambda x: x[0])
        ranked = [b for _, b in results]

        if key is not None:
            now = time.monotonic()
            with self._cache_lock:
                current_versions = {sk: self._shard_versions.get(sk, 0)
                                    for sk in touched}
                if current_versions != versions:
                    # The index moved under the scan; caching this
                    # snapshot would re-hide the write (cache-aside race).
                    with self._metrics_lock:
                        self.cache_races_skipped += 1
                    return ranked
                self._cache[key] = (now + self.cache_ttl_seconds, ranked,
                                    frozenset(query_cells))
                for query_cell in query_cells:
                    self._cache_cells.setdefault(query_cell, set()).add(key)
                while len(self._cache) > self.cache_max_entries:
                    old_key = next(iter(self._cache))
                    self._drop_cache_entry(old_key)
                    with self._metrics_lock:
                        self.cache_evictions += 1
        return ranked

    def get_nearby_businesses(self, lat: float, lon: float, radius_km: float) -> List[Business]:
        """v1-compatible: every match within the radius, distance-ranked."""
        return self._search(lat, lon, radius_km)

    def search_nearby(self, lat: float, lon: float, radius_km: float,
                      category: Optional[str] = None,
                      min_rating: Optional[float] = None,
                      open_now: Optional[bool] = None,
                      page_size: Optional[int] = None,
                      page: int = 1) -> Dict[str, object]:
        """v2-compatible filtered, paginated search (the cache stores the
        full ranked match list; pagination slices the snapshot)."""
        if page < 1:
            raise ValueError("page must be >= 1")
        if page_size is not None and page_size <= 0:
            raise ValueError("page_size must be positive")

        matches = self._search(lat, lon, radius_km, category, min_rating, open_now)
        total = len(matches)

        if page_size is not None:
            start = (page - 1) * page_size
            matches = matches[start:start + page_size]

        return {
            "businesses": matches,
            "total": total,
            "page": page,
            "page_size": page_size,
        }

    # -- test hooks -----------------------------------------------------------

    def shard_count(self) -> int:
        with self._meta_lock:
            return len(self.shards)

    def leaf_cell_count(self) -> int:
        total = 0
        with self._meta_lock:
            inners = list(self.shards.values())
        for inner in inners:
            total += len(inner)
        return total

    def cache_size(self) -> int:
        with self._cache_lock:
            return len(self._cache)

    def validate_invariants(self) -> List[str]:
        """Diagnostic for tests and ops: structural checks over the index
        and the cache. Returns a list of problems; empty means consistent.
        Call when quiescent (no concurrent writers)."""
        problems = []
        members = {}
        with self._meta_lock:
            shard_items = list(self.shards.items())
        for shard_key, inner in shard_items:
            if not inner:
                problems.append("empty shard map: %s" % shard_key)
            shard_split = self.split_cells.get(shard_key, ())
            for leaf, ids in inner.items():
                if leaf in shard_split:
                    problems.append("split cell still holds members: %s" % leaf)
                if not ids:
                    problems.append("empty leaf cell: %s" % leaf)
                if leaf[0] != shard_key:
                    problems.append("cell %s filed under shard %s" % (leaf, shard_key))
                if len(ids) > self.max_cell_size and len(leaf) < self.max_precision \
                        and leaf not in shard_split:
                    problems.append("oversized unsplit cell below max precision: %s" % leaf)
                for business_id in ids:
                    if business_id in members:
                        problems.append("business in two cells: %s" % business_id)
                    members[business_id] = leaf
                    b = self.businesses.get(business_id)
                    if b is None:
                        problems.append("orphaned id: %s" % business_id)
                    else:
                        expected = geohash_util_v3.encode(b.lat, b.lon, len(leaf))
                        if expected != leaf:
                            problems.append("business %s in wrong cell %s (want %s)"
                                            % (business_id, leaf, expected))
        for business_id, b in self.businesses.items():
            if business_id not in members:
                problems.append("business missing from index: %s" % business_id)
        # Population maps must equal the exact recomputed subtree counts.
        recomputed: Dict[str, Dict[str, int]] = {}
        for business_id, leaf in members.items():
            shard_pop = recomputed.setdefault(leaf[0], {})
            for depth in range(self.base_precision, len(leaf) + 1):
                prefix = leaf[:depth]
                shard_pop[prefix] = shard_pop.get(prefix, 0) + 1
        actual = {sk: pop for sk, pop in self.population.items() if pop}
        if recomputed != actual:
            problems.append("population map drift: %r != %r"
                            % (actual, recomputed))
        for shard_key, split in self.split_cells.items():
            shard_pop = self.population.get(shard_key, {})
            for cell in split:
                if shard_pop.get(cell, 0) <= self.merge_threshold:
                    problems.append("mergeable split cell not merged: %s" % cell)
                if len(cell) >= self.max_precision:
                    problems.append("split cell at max precision: %s" % cell)
        # Cache: bounded, and the reverse index mirrors the LRU exactly.
        with self._cache_lock:
            if len(self._cache) > self.cache_max_entries:
                problems.append("cache over capacity: %d > %d"
                                % (len(self._cache), self.cache_max_entries))
            forward = set()
            for key, entry in self._cache.items():
                for query_cell in entry[2]:
                    forward.add((query_cell, key))
            reverse = set()
            for query_cell, keys in self._cache_cells.items():
                if not keys:
                    problems.append("empty reverse-index cell: %s" % query_cell)
                for key in keys:
                    reverse.add((query_cell, key))
            if forward != reverse:
                problems.append("cache reverse index drift")
        return problems
