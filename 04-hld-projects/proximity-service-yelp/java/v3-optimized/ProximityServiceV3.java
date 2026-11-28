import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * v3-optimized proximity service. Standalone class: v2's fields are
 * private, so v3 re-implements the base behavior and adds its three
 * improvements (each has dedicated tests):
 *
 * 1. Adaptive cell splitting for dense areas (FOLLOW-UPS.md #3's
 *    primary suggestion, which v2 deferred to pagination): the index
 *    holds cells at base precision 6, but a leaf cell whose population
 *    passes maxCellSize is split one precision deeper (members are
 *    re-indexed by their longer geohashes), recursively up to
 *    maxPrecision. A split cell whose subtree population drains to
 *    mergeThreshold (maxCellSize / 2, hysteresis against oscillation)
 *    is merged back. A small-radius query over a dense area then
 *    examines only the matching subcells instead of a whole Manhattan
 *    cell; lastQueryCandidatesExamined exposes the difference.
 *
 * 2. High-frequency location updates with striped locking
 *    (FOLLOW-UPS.md "Moving targets" variant): updateLocation moves a
 *    known business in place (unknown id raises
 *    IllegalArgumentException), and v2's single global write lock is
 *    replaced by one lock per shard, taken in sorted order when a move
 *    spans shards. Concurrent updates in different regions no longer
 *    serialize, and a search locks only the shards its 9 cells touch.
 *    Metrics are volatile fields, so unlike v2 a search never takes a
 *    write lock just to count itself. Counters are approximate under
 *    concurrency (non-atomic read-modify-write): observability, not
 *    accounting.
 *
 * 3. Bounded query-result cache with cell-precise invalidation
 *    (PITFALLS.md #4: reads tolerate brief staleness, and the cache is
 *    a rebuildable accelerator, not the store): search results are
 *    cached per (center cell, radius, filters) as ranked snapshots,
 *    with a TTL backstop and an LRU cap at cacheMaxEntries. Each entry
 *    records the query cells it covered, and a write invalidates
 *    exactly the entries whose coverage overlaps the written cell - a
 *    business added a moment after a cached query is visible in the
 *    very next one. cacheHits / cacheMisses / cacheEvictions /
 *    cacheInvalidations are counted.
 *
 * Shared-state discipline: every index structure is shard-local - a
 * cell's split markers and population entries live under its shard's
 * first character and are only ever mutated while holding THAT shard's
 * lock - and the global businesses map is only mutated while holding
 * the shard locks of the business's old and new locations (one lock
 * for a same-shard write, both in sorted order for a move). Lock order
 * (deadlock freedom): shard locks are taken in sorted shard order; the
 * meta lock (shard map structure) and the cache lock are each taken
 * alone, and only ever AFTER shard locks, never before. The
 * cache is cache-aside: a read racing a write can replay a snapshot
 * taken just before the write until the TTL or the next write in
 * those cells (PITFALLS.md #4 accepts this); the reverse race - a
 * stale result re-cached after the write's invalidation - is closed
 * with per-shard version stamps, and each skip is counted in
 * cacheRacesSkipped.
 */
public class ProximityServiceV3 {
    private final int basePrecision = 6;
    private final int maxCellSize;
    private final int mergeThreshold;
    private final int maxPrecision;
    private final int cacheMaxEntries;
    private final long cacheTtlNanos;

    private final Map<String, BusinessV3> businesses = new HashMap<>();
    // Shard key (first geohash character) -> {leaf cell: business ids}.
    // Leaf cells only: a split cell's members live under its children.
    private final Map<String, Map<String, Set<String>>> shards = new HashMap<>();
    // Both shard-local (keyed by the first geohash character, like the
    // cells they describe) and only mutated under that shard's lock:
    // split markers and subtree population for every prefix from base
    // precision down. Prefixes of a cell share its first character, so
    // this partition is exact.
    private final Map<String, Set<String>> splitCells = new HashMap<>();
    private final Map<String, Map<String, Integer>> population = new HashMap<>();
    // Improvement #2: one lock per shard, created under the meta lock.
    private final Map<String, ReentrantLock> shardLocks = new HashMap<>();
    private final Object metaLock = new Object();
    private final Map<String, Long> shardVersions = new ConcurrentHashMap<>();

    // Improvement #3: LRU cache + reverse index query cell -> keys.
    private final LinkedHashMap<CacheKey, CacheEntry> cache =
            new LinkedHashMap<>(16, 0.75f, true);
    private final Map<String, Set<CacheKey>> cacheCells = new HashMap<>();
    private final Object cacheLock = new Object();

    // Metrics (volatile: written under the owning locks, read anywhere).
    private volatile long queriesRun = 0;
    private volatile int lastQueryShardsTouched = 0;
    private volatile int lastQueryCandidatesExamined = 0;
    private volatile long splits = 0;
    private volatile long merges = 0;
    private volatile long cacheHits = 0;
    private volatile long cacheMisses = 0;
    private volatile long cacheEvictions = 0;
    private volatile long cacheInvalidations = 0;
    private volatile long cacheRacesSkipped = 0;

    private static final class CacheKey {
        final String center;
        final double radiusKm;
        final String category;
        final Double minRating;
        final Boolean openNow;

        CacheKey(String center, double radiusKm, String category,
                 Double minRating, Boolean openNow) {
            this.center = center;
            this.radiusKm = radiusKm;
            this.category = category;
            this.minRating = minRating;
            this.openNow = openNow;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof CacheKey)) {
                return false;
            }
            CacheKey k = (CacheKey) o;
            return radiusKm == k.radiusKm
                    && center.equals(k.center)
                    && Objects.equals(category, k.category)
                    && Objects.equals(minRating, k.minRating)
                    && Objects.equals(openNow, k.openNow);
        }

        @Override
        public int hashCode() {
            return Objects.hash(center, radiusKm, category, minRating, openNow);
        }
    }

    private static final class CacheEntry {
        final long expiresAtNanos;
        final List<BusinessV3> ranked;
        final Set<String> coverage;

        CacheEntry(long expiresAtNanos, List<BusinessV3> ranked, Set<String> coverage) {
            this.expiresAtNanos = expiresAtNanos;
            this.ranked = ranked;
            this.coverage = coverage;
        }
    }

    private static class DistanceAndBusiness {
        final double distance;
        final BusinessV3 business;

        DistanceAndBusiness(double distance, BusinessV3 business) {
            this.distance = distance;
            this.business = business;
        }
    }

    public static class SearchPage {
        public final List<BusinessV3> businesses;
        public final int total;
        public final int page;
        public final Integer pageSize;

        public SearchPage(List<BusinessV3> businesses, int total, int page, Integer pageSize) {
            this.businesses = businesses;
            this.total = total;
            this.page = page;
            this.pageSize = pageSize;
        }
    }

    public ProximityServiceV3() {
        this(500, 12, 1024, 30.0);
    }

    public ProximityServiceV3(int maxCellSize, int maxPrecision,
                              int cacheMaxEntries, double cacheTtlSeconds) {
        if (maxCellSize < 1) {
            throw new IllegalArgumentException("maxCellSize must be positive");
        }
        if (cacheMaxEntries < 0) {
            throw new IllegalArgumentException("cacheMaxEntries must be >= 0");
        }
        this.maxCellSize = maxCellSize;
        this.mergeThreshold = Math.max(1, maxCellSize / 2);
        this.maxPrecision = maxPrecision;
        this.cacheMaxEntries = cacheMaxEntries;
        this.cacheTtlNanos = (long) (cacheTtlSeconds * 1_000_000_000L);
    }

    // -- validation and small helpers --------------------------------------

    private static void validateCoordinates(double lat, double lon) {
        if (lat < -90.0 || lat > 90.0) {
            throw new IllegalArgumentException("latitude out of range: " + lat);
        }
        if (lon < -180.0 || lon > 180.0) {
            throw new IllegalArgumentException("longitude out of range: " + lon);
        }
    }

    /** Read path: stripe lock only - a search never creates shard maps. */
    private ReentrantLock getShardLock(String shardKey) {
        synchronized (metaLock) {
            ReentrantLock lock = shardLocks.get(shardKey);
            if (lock == null) {
                lock = new ReentrantLock();
                shardLocks.put(shardKey, lock);
            }
            return lock;
        }
    }

    /** Write path: the shard map exists by the time its lock is held. */
    private ReentrantLock ensureShard(String shardKey) {
        synchronized (metaLock) {
            ReentrantLock lock = shardLocks.get(shardKey);
            if (lock == null) {
                lock = new ReentrantLock();
                shardLocks.put(shardKey, lock);
            }
            shards.computeIfAbsent(shardKey, k -> new HashMap<>());
            return lock;
        }
    }

    private int getPrecisionForRadius(double radiusKm) {
        if (radiusKm <= 0.15) return 7;
        if (radiusKm <= 1.2) return 6;
        if (radiusKm <= 5.0) return 5;
        if (radiusKm <= 40.0) return 4;
        if (radiusKm <= 150.0) return 3;
        if (radiusKm <= 1200.0) return 2;
        return 1;
    }

    // -- index internals (call with the owning shard locks held) ------------

    /** The unsplit cell holding a point: descend past split cells.
     * Call with the cell's shard lock held (split markers are
     * shard-local). */
    private String leafCellFor(double lat, double lon) {
        String cell = GeohashUtilV3.encode(lat, lon, basePrecision);
        Set<String> split = splitCells.getOrDefault(cell.substring(0, 1), java.util.Collections.emptySet());
        while (split.contains(cell)) {
            cell = GeohashUtilV3.encode(lat, lon, cell.length() + 1);
        }
        return cell;
    }

    private void bumpPopulation(String cell, int delta) {
        Map<String, Integer> shardPopulation =
                population.computeIfAbsent(cell.substring(0, 1), k -> new HashMap<>());
        for (int depth = basePrecision; depth <= cell.length(); depth++) {
            String prefix = cell.substring(0, depth);
            int newValue = shardPopulation.getOrDefault(prefix, 0) + delta;
            if (newValue == 0) {
                shardPopulation.remove(prefix);
            } else {
                shardPopulation.put(prefix, newValue);
            }
        }
    }

    private void splitCell(String cell) {
        Map<String, Set<String>> inner = shards.get(cell.substring(0, 1));
        Set<String> members = inner.remove(cell);
        splitCells.computeIfAbsent(cell.substring(0, 1), k -> new HashSet<>()).add(cell);
        splits++;
        Map<String, Integer> shardPopulation =
                population.computeIfAbsent(cell.substring(0, 1), k -> new HashMap<>());
        Set<String> childCells = new HashSet<>();
        for (String businessId : members) {
            BusinessV3 b = businesses.get(businessId);
            String child = GeohashUtilV3.encode(b.getLat(), b.getLon(), cell.length() + 1);
            inner.computeIfAbsent(child, k -> new HashSet<>()).add(businessId);
            shardPopulation.merge(child, 1, Integer::sum);
            childCells.add(child);
        }
        for (String child : childCells) {
            maybeSplit(child);
        }
    }

    private void maybeSplit(String cell) {
        while (!splitCells.getOrDefault(cell.substring(0, 1), java.util.Collections.emptySet()).contains(cell)) {
            Set<String> ids = shards.get(cell.substring(0, 1)).get(cell);
            if (ids == null || ids.size() <= maxCellSize || cell.length() >= maxPrecision) {
                return;
            }
            splitCell(cell);
        }
    }

    /** Fold a split cell's subtree back into one leaf at `cell`. */
    private void mergeCell(String cell) {
        Map<String, Set<String>> inner = shards.get(cell.substring(0, 1));
        Set<String> members = new HashSet<>();
        for (String leaf : new ArrayList<>(inner.keySet())) {
            if (leaf.startsWith(cell) && leaf.length() > cell.length()) {
                members.addAll(inner.get(leaf));
                inner.remove(leaf);
            }
        }
        // Drop population entries for every removed descendant, leaves
        // and split subtrees alike; population[cell] stays as the total.
        // All of this touches only this shard's maps, under its lock.
        Map<String, Integer> shardPopulation =
                population.computeIfAbsent(cell.substring(0, 1), k -> new HashMap<>());
        for (String prefix : new ArrayList<>(shardPopulation.keySet())) {
            if (prefix.startsWith(cell) && prefix.length() > cell.length()) {
                shardPopulation.remove(prefix);
            }
        }
        Set<String> shardSplit = splitCells.get(cell.substring(0, 1));
        if (shardSplit != null) {
            shardSplit.removeIf(s -> s.startsWith(cell));
        }
        inner.put(cell, members);
        merges++;
    }

    private void maybeMergeAncestors(String cell) {
        Set<String> split = splitCells.getOrDefault(cell.substring(0, 1), java.util.Collections.emptySet());
        Map<String, Integer> shardPopulation =
                population.getOrDefault(cell.substring(0, 1), java.util.Collections.emptyMap());
        for (int depth = cell.length() - 1; depth >= basePrecision; depth--) {
            String ancestor = cell.substring(0, depth);
            if (split.contains(ancestor)
                    && shardPopulation.getOrDefault(ancestor, 0) <= mergeThreshold) {
                mergeCell(ancestor);
            }
        }
    }

    private void insertLocked(BusinessV3 business) {
        String cell = leafCellFor(business.getLat(), business.getLon());
        // computeIfAbsent: an upsert's remove step may have just
        // reclaimed the emptied shard map; the shard lock is held.
        shards.computeIfAbsent(cell.substring(0, 1), k -> new HashMap<>())
                .computeIfAbsent(cell, k -> new HashSet<>())
                .add(business.getId());
        bumpPopulation(cell, 1);
        maybeSplit(cell);
    }

    /** Remove if present. Returns the removed business's base geohash. */
    private String removeLocked(String businessId) {
        BusinessV3 b = businesses.get(businessId);
        if (b == null) {
            return null;
        }
        String cell = leafCellFor(b.getLat(), b.getLon());
        Map<String, Set<String>> inner = shards.get(cell.substring(0, 1));
        if (inner != null) {
            Set<String> ids = inner.get(cell);
            if (ids != null) {
                ids.remove(businessId);
                if (ids.isEmpty()) {
                    inner.remove(cell);
                }
            }
        }
        bumpPopulation(cell, -1);
        maybeMergeAncestors(cell);
        businesses.remove(businessId);
        if (inner != null && inner.isEmpty()) {
            // Reclaim the empty shard (meta lock after the shard lock).
            synchronized (metaLock) {
                Map<String, Set<String>> current = shards.get(cell.substring(0, 1));
                if (current != null && current.isEmpty()) {
                    shards.remove(cell.substring(0, 1));
                }
            }
        }
        return GeohashUtilV3.encode(b.getLat(), b.getLon(), basePrecision);
    }

    // -- write path -----------------------------------------------------------

    public void addBusiness(BusinessV3 business) {
        validateCoordinates(business.getLat(), business.getLon());
        BusinessV3 old = businesses.get(business.getId());  // peek; re-checked under lock
        String newGeohash = GeohashUtilV3.encode(business.getLat(), business.getLon(), basePrecision);
        List<String> written = new ArrayList<>();
        while (true) {
            Set<String> shardKeySet = new HashSet<>();
            shardKeySet.add(newGeohash.substring(0, 1));
            if (old != null) {
                shardKeySet.add(GeohashUtilV3.encode(old.getLat(), old.getLon(), basePrecision).substring(0, 1));
            }
            List<String> shardKeys = new ArrayList<>(shardKeySet);
            java.util.Collections.sort(shardKeys);
            List<ReentrantLock> locks = new ArrayList<>();
            for (String sk : shardKeys) {
                locks.add(ensureShard(sk));
            }
            for (ReentrantLock lock : locks) {
                lock.lock();
            }
            try {
                BusinessV3 current = businesses.get(business.getId());
                if (current != old) {
                    old = current;
                    continue;  // moved under us; retry with the new shard set
                }
                written.clear();
                if (current != null) {
                    written.add(removeLocked(business.getId()));
                }
                businesses.put(business.getId(), business);
                insertLocked(business);
                written.add(newGeohash);
                for (String sk : shardKeys) {
                    shardVersions.merge(sk, 1L, Long::sum);
                }
            } finally {
                for (int i = locks.size() - 1; i >= 0; i--) {
                    locks.get(i).unlock();
                }
            }
            break;
        }
        invalidateWritten(written);
    }

    public void removeBusiness(String businessId) {
        BusinessV3 old = businesses.get(businessId);
        String written = null;
        while (old != null) {
            String shardKey = GeohashUtilV3.encode(old.getLat(), old.getLon(), basePrecision)
                    .substring(0, 1);
            // Non-creating (mirrors the Python remove path): a remove miss
            // must not materialize an empty shard map.
            ReentrantLock lock = getShardLock(shardKey);
            lock.lock();
            try {
                BusinessV3 current = businesses.get(businessId);
                if (current != old) {
                    old = current;
                    continue;  // moved or removed under us; re-resolve
                }
                written = removeLocked(businessId);
                shardVersions.merge(shardKey, 1L, Long::sum);
            } finally {
                lock.unlock();
            }
            break;
        }
        if (written != null) {
            List<String> one = new ArrayList<>();
            one.add(written);
            invalidateWritten(one);
        }
    }

    /** Improvement #2: move a known business in place. */
    public void updateLocation(String businessId, double lat, double lon) {
        validateCoordinates(lat, lon);
        BusinessV3 old = businesses.get(businessId);
        if (old == null) {
            throw new IllegalArgumentException("unknown business: " + businessId);
        }
        String newGeohash = GeohashUtilV3.encode(lat, lon, basePrecision);
        List<String> written = new ArrayList<>();
        while (true) {
            Set<String> shardKeySet = new HashSet<>();
            shardKeySet.add(GeohashUtilV3.encode(old.getLat(), old.getLon(), basePrecision).substring(0, 1));
            shardKeySet.add(newGeohash.substring(0, 1));
            List<String> shardKeys = new ArrayList<>(shardKeySet);
            java.util.Collections.sort(shardKeys);
            List<ReentrantLock> locks = new ArrayList<>();
            for (String sk : shardKeys) {
                locks.add(ensureShard(sk));
            }
            for (ReentrantLock lock : locks) {
                lock.lock();
            }
            try {
                BusinessV3 current = businesses.get(businessId);
                if (current == null) {
                    throw new IllegalArgumentException("unknown business: " + businessId);
                }
                if (current != old) {
                    old = current;
                    continue;
                }
                written.clear();
                written.add(removeLocked(businessId));
                BusinessV3 moved = new BusinessV3(businessId, lat, lon,
                        current.getCategory(), current.getRating(), current.isOpenNow());
                businesses.put(businessId, moved);
                insertLocked(moved);
                written.add(newGeohash);
                for (String sk : shardKeys) {
                    shardVersions.merge(sk, 1L, Long::sum);
                }
            } finally {
                for (int i = locks.size() - 1; i >= 0; i--) {
                    locks.get(i).unlock();
                }
            }
            break;
        }
        invalidateWritten(written);
    }

    // -- cache internals (call with cacheLock held) ---------------------------

    private boolean dropCacheEntry(CacheKey key) {
        CacheEntry entry = cache.remove(key);
        if (entry == null) {
            return false;
        }
        for (String cell : entry.coverage) {
            Set<CacheKey> keys = cacheCells.get(cell);
            if (keys != null) {
                keys.remove(key);
                if (keys.isEmpty()) {
                    cacheCells.remove(cell);
                }
            }
        }
        return true;
    }

    private void invalidateWritten(List<String> geohashes) {
        if (cacheMaxEntries == 0 || geohashes.isEmpty()) {
            return;
        }
        synchronized (cacheLock) {
            Set<CacheKey> doomed = new HashSet<>();
            for (String queryCell : new ArrayList<>(cacheCells.keySet())) {
                for (String g : geohashes) {
                    if (g != null && (queryCell.startsWith(g) || g.startsWith(queryCell))) {
                        doomed.addAll(cacheCells.get(queryCell));
                        break;
                    }
                }
            }
            for (CacheKey key : doomed) {
                if (dropCacheEntry(key)) {
                    cacheInvalidations++;
                }
            }
        }
    }

    // -- read path ------------------------------------------------------------

    private List<BusinessV3> searchInternal(double lat, double lon, double radiusKm,
                                            String category, Double minRating, Boolean openNow) {
        validateCoordinates(lat, lon);
        int precision = getPrecisionForRadius(radiusKm);
        String center = GeohashUtilV3.encode(lat, lon, precision);
        List<String> queryCells = new ArrayList<>();
        queryCells.add(center);
        queryCells.addAll(GeohashUtilV3.getNeighbors(center));

        CacheKey key = null;
        if (cacheMaxEntries > 0) {
            key = new CacheKey(center, radiusKm, category, minRating, openNow);
            long now = System.nanoTime();
            synchronized (cacheLock) {
                CacheEntry entry = cache.get(key);
                if (entry != null && entry.expiresAtNanos >= now) {
                    cacheHits++;
                    return new ArrayList<>(entry.ranked);
                }
                if (entry != null) {
                    dropCacheEntry(key);  // TTL expiry
                    cacheEvictions++;
                }
                cacheMisses++;
            }
        }

        Set<String> shardKeySet = new HashSet<>();
        for (String cell : queryCells) {
            shardKeySet.add(cell.substring(0, 1));
        }
        List<String> shardKeys = new ArrayList<>(shardKeySet);
        java.util.Collections.sort(shardKeys);
        List<ReentrantLock> locks = new ArrayList<>();
        for (String sk : shardKeys) {
            locks.add(getShardLock(sk));
        }
        List<DistanceAndBusiness> results = new ArrayList<>();
        Set<String> touched = new HashSet<>();
        Map<String, Long> versions = new HashMap<>();
        for (ReentrantLock lock : locks) {
            lock.lock();
        }
        try {
            Set<String> seen = new HashSet<>();
            int examined = 0;
            for (String queryCell : queryCells) {
                Map<String, Set<String>> inner = shards.get(queryCell.substring(0, 1));
                if (inner == null || inner.isEmpty()) {
                    continue;
                }
                touched.add(queryCell.substring(0, 1));
                for (Map.Entry<String, Set<String>> entry : inner.entrySet()) {
                    String leaf = entry.getKey();
                    // A leaf either sits inside the query cell or, when
                    // the query is finer than the base precision, wraps it.
                    if (!leaf.startsWith(queryCell) && !queryCell.startsWith(leaf)) {
                        continue;
                    }
                    for (String businessId : entry.getValue()) {
                        if (!seen.add(businessId)) {
                            continue;
                        }
                        examined++;
                        BusinessV3 b = businesses.get(businessId);
                        if (category != null && !category.equals(b.getCategory())) {
                            continue;
                        }
                        if (minRating != null && b.getRating() < minRating) {
                            continue;
                        }
                        if (openNow != null && b.isOpenNow() != openNow) {
                            continue;
                        }
                        double dist = GeohashUtilV3.haversineDistance(lat, lon, b.getLat(), b.getLon());
                        if (dist <= radiusKm) {
                            results.add(new DistanceAndBusiness(dist, b));
                        }
                    }
                }
            }
            for (String sk : touched) {
                versions.put(sk, shardVersions.getOrDefault(sk, 0L));
            }
            queriesRun++;
            lastQueryShardsTouched = touched.size();
            lastQueryCandidatesExamined = examined;
        } finally {
            for (int i = locks.size() - 1; i >= 0; i--) {
                locks.get(i).unlock();
            }
        }

        results.sort((a, b) -> Double.compare(a.distance, b.distance));
        List<BusinessV3> ranked = new ArrayList<>();
        for (DistanceAndBusiness dab : results) {
            ranked.add(dab.business);
        }

        if (key != null) {
            long now = System.nanoTime();
            synchronized (cacheLock) {
                Map<String, Long> currentVersions = new HashMap<>();
                for (String sk : touched) {
                    currentVersions.put(sk, shardVersions.getOrDefault(sk, 0L));
                }
                if (!currentVersions.equals(versions)) {
                    // The index moved under the scan; caching this
                    // snapshot would re-hide the write (cache-aside race).
                    cacheRacesSkipped++;
                    return ranked;
                }
                cache.put(key, new CacheEntry(now + cacheTtlNanos, ranked,
                        new HashSet<>(queryCells)));
                for (String queryCell : queryCells) {
                    cacheCells.computeIfAbsent(queryCell, k -> new HashSet<>()).add(key);
                }
                while (cache.size() > cacheMaxEntries) {
                    CacheKey oldest = cache.keySet().iterator().next();
                    dropCacheEntry(oldest);
                    cacheEvictions++;
                }
            }
        }
        return ranked;
    }

    /** v1-compatible: every match within the radius, distance-ranked. */
    public List<BusinessV3> getNearbyBusinesses(double lat, double lon, double radiusKm) {
        return searchInternal(lat, lon, radiusKm, null, null, null);
    }

    /**
     * v2-compatible filtered, paginated search (the cache stores the
     * full ranked match list; pagination slices the snapshot).
     */
    public SearchPage searchNearby(double lat, double lon, double radiusKm,
                                   String category, Double minRating, Boolean openNow,
                                   Integer pageSize, int page) {
        if (page < 1) {
            throw new IllegalArgumentException("page must be >= 1");
        }
        if (pageSize != null && pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive");
        }

        List<BusinessV3> matches = searchInternal(lat, lon, radiusKm, category, minRating, openNow);
        int total = matches.size();

        if (pageSize != null) {
            int start = (page - 1) * pageSize;
            int end = Math.min(start + pageSize, matches.size());
            matches = start >= matches.size() ? new ArrayList<>() : new ArrayList<>(matches.subList(start, end));
        }

        return new SearchPage(matches, total, page, pageSize);
    }

    // -- test hooks -------------------------------------------------------------

    public int shardCount() {
        synchronized (metaLock) {
            return shards.size();
        }
    }

    public int cacheSize() {
        synchronized (cacheLock) {
            return cache.size();
        }
    }

    public long getQueriesRun() {
        return queriesRun;
    }

    public int getLastQueryShardsTouched() {
        return lastQueryShardsTouched;
    }

    public int getLastQueryCandidatesExamined() {
        return lastQueryCandidatesExamined;
    }

    public long getSplits() {
        return splits;
    }

    public long getMerges() {
        return merges;
    }

    public long getCacheHits() {
        return cacheHits;
    }

    public long getCacheMisses() {
        return cacheMisses;
    }

    public long getCacheEvictions() {
        return cacheEvictions;
    }

    public long getCacheInvalidations() {
        return cacheInvalidations;
    }

    public long getCacheRacesSkipped() {
        return cacheRacesSkipped;
    }

    /** Test hook: business record by id (or null). */
    public BusinessV3 getBusiness(String businessId) {
        return businesses.get(businessId);
    }

    /** Test hook: leaf-cell lengths across all shards. */
    public List<Integer> leafCellLengths() {
        List<Integer> lengths = new ArrayList<>();
        synchronized (metaLock) {
            for (Map<String, Set<String>> inner : shards.values()) {
                for (String leaf : inner.keySet()) {
                    lengths.add(leaf.length());
                }
            }
        }
        return lengths;
    }

    /** Test hook: reverse-index reference count (bounded with the cache). */
    public int cacheReverseReferenceCount() {
        synchronized (cacheLock) {
            int total = 0;
            for (Set<CacheKey> keys : cacheCells.values()) {
                total += keys.size();
            }
            return total;
        }
    }

    /**
     * Diagnostic for tests and ops: structural checks over the index and
     * the cache. Returns a list of problems; empty means consistent.
     * Call when quiescent (no concurrent writers).
     */
    public List<String> validateInvariants() {
        List<String> problems = new ArrayList<>();
        Map<String, String> members = new HashMap<>();
        Map<String, Map<String, Set<String>>> shardSnapshot;
        synchronized (metaLock) {
            shardSnapshot = new HashMap<>(shards);
        }
        for (Map.Entry<String, Map<String, Set<String>>> shardEntry : shardSnapshot.entrySet()) {
            String shardKey = shardEntry.getKey();
            Map<String, Set<String>> inner = shardEntry.getValue();
            if (inner.isEmpty()) {
                problems.add("empty shard map: " + shardKey);
            }
            Set<String> shardSplit = splitCells.getOrDefault(shardKey, java.util.Collections.emptySet());
            for (Map.Entry<String, Set<String>> cellEntry : inner.entrySet()) {
                String leaf = cellEntry.getKey();
                Set<String> ids = cellEntry.getValue();
                if (shardSplit.contains(leaf)) {
                    problems.add("split cell still holds members: " + leaf);
                }
                if (ids.isEmpty()) {
                    problems.add("empty leaf cell: " + leaf);
                }
                if (!leaf.substring(0, 1).equals(shardKey)) {
                    problems.add("cell " + leaf + " filed under shard " + shardKey);
                }
                if (ids.size() > maxCellSize && leaf.length() < maxPrecision
                        && !shardSplit.contains(leaf)) {
                    problems.add("oversized unsplit cell below max precision: " + leaf);
                }
                for (String businessId : ids) {
                    if (members.containsKey(businessId)) {
                        problems.add("business in two cells: " + businessId);
                    }
                    members.put(businessId, leaf);
                    BusinessV3 b = businesses.get(businessId);
                    if (b == null) {
                        problems.add("orphaned id: " + businessId);
                    } else {
                        String expected = GeohashUtilV3.encode(b.getLat(), b.getLon(), leaf.length());
                        if (!expected.equals(leaf)) {
                            problems.add("business " + businessId + " in wrong cell " + leaf
                                    + " (want " + expected + ")");
                        }
                    }
                }
            }
        }
        for (String businessId : businesses.keySet()) {
            if (!members.containsKey(businessId)) {
                problems.add("business missing from index: " + businessId);
            }
        }
        // Population maps must equal the exact recomputed subtree counts.
        Map<String, Map<String, Integer>> recomputed = new HashMap<>();
        for (Map.Entry<String, String> member : members.entrySet()) {
            String leaf = member.getValue();
            Map<String, Integer> shardPop =
                    recomputed.computeIfAbsent(leaf.substring(0, 1), k -> new HashMap<>());
            for (int depth = basePrecision; depth <= leaf.length(); depth++) {
                String prefix = leaf.substring(0, depth);
                shardPop.merge(prefix, 1, Integer::sum);
            }
        }
        Map<String, Map<String, Integer>> actual = new HashMap<>();
        for (Map.Entry<String, Map<String, Integer>> e : population.entrySet()) {
            if (!e.getValue().isEmpty()) {
                actual.put(e.getKey(), e.getValue());
            }
        }
        if (!recomputed.equals(actual)) {
            problems.add("population map drift");
        }
        for (Map.Entry<String, Set<String>> shardSplit : splitCells.entrySet()) {
            Map<String, Integer> shardPop = population.getOrDefault(
                    shardSplit.getKey(), java.util.Collections.emptyMap());
            for (String cell : shardSplit.getValue()) {
                if (shardPop.getOrDefault(cell, 0) <= mergeThreshold) {
                    problems.add("mergeable split cell not merged: " + cell);
                }
                if (cell.length() >= maxPrecision) {
                    problems.add("split cell at max precision: " + cell);
                }
            }
        }
        // Cache: bounded, and the reverse index mirrors the LRU exactly.
        synchronized (cacheLock) {
            if (cache.size() > cacheMaxEntries) {
                problems.add("cache over capacity: " + cache.size() + " > " + cacheMaxEntries);
            }
            Map<String, Set<CacheKey>> forward = new HashMap<>();
            for (Map.Entry<CacheKey, CacheEntry> e : cache.entrySet()) {
                for (String queryCell : e.getValue().coverage) {
                    forward.computeIfAbsent(queryCell, k -> new HashSet<>()).add(e.getKey());
                }
            }
            for (Map.Entry<String, Set<CacheKey>> e : cacheCells.entrySet()) {
                if (e.getValue().isEmpty()) {
                    problems.add("empty reverse-index cell: " + e.getKey());
                }
            }
            if (!forward.equals(cacheCells)) {
                problems.add("cache reverse index drift");
            }
        }
        return problems;
    }
}
