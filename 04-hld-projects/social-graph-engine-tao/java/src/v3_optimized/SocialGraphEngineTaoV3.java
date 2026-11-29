package v3_optimized;

import java.util.*;

/**
 * v3-optimized TAO social graph engine. v1 and v2 keep their own files
 * untouched; v3's step-ups are the ones the project's backlog calls for:
 *
 * 1. Cache tiers with leader/follower invalidation modeled explicitly:
 *    the invalidation bus (Wormhole in DESIGN.md) is a first-class object
 *    with a per-follower pending queue, so bus lag is visible: a follower
 *    whose bus is lagging keeps serving its cached copy until the event
 *    is delivered.
 * 2. Association-list range queries backed by a time-ordered index
 *    (TimeOrderedIndex): edges live in a per-(id1, atype, bucket) index
 *    ordered by (timestamp, id2), so assocRange costs O(log n + k)
 *    instead of the O(n) materialize-and-filter scan v1/v2 use.
 *
 * Supernode virtual bucketing (10 buckets when id1 >= 1000) and the
 * (timestamp desc, id2 desc) edge ordering are the v1/v2 conventions,
 * unchanged.
 */
public class SocialGraphEngineTaoV3 {

    public static class ObjectNode {
        public long id;
        public int otype;
        public String data;

        public ObjectNode(long id, int otype, String data) {
            this.id = id;
            this.otype = otype;
            this.data = data;
        }
    }

    public static class Association {
        public long id1;
        public int atype;
        public long id2;
        public long timestamp;
        public String data;

        public Association(long id1, int atype, long id2, long timestamp, String data) {
            this.id1 = id1;
            this.atype = atype;
            this.id2 = id2;
            this.timestamp = timestamp;
            this.data = data;
        }
    }

    // Canonical edge order across the project: newest first, id2 desc on ties.
    private static int compareEdges(Association a, Association b) {
        int cmp = Long.compare(b.timestamp, a.timestamp);
        return cmp != 0 ? cmp : Long.compare(b.id2, a.id2);
    }

    /**
     * Per-association-list time-ordered index. Edges are keyed by
     * (timestamp, id2) in a TreeMap so a range query touches only the
     * window it returns: O(log n + k) instead of scanning the list.
     */
    public static class TimeOrderedIndex {
        private final TreeMap<Long, TreeMap<Long, Association>> byTime = new TreeMap<>();
        private int size;

        public void add(Association assoc) {
            byTime.computeIfAbsent(assoc.timestamp, t -> new TreeMap<>()).put(assoc.id2, assoc);
            size++;
        }

        public void remove(long timestamp, long id2) {
            TreeMap<Long, Association> bucket = byTime.get(timestamp);
            if (bucket != null && bucket.remove(id2) != null) {
                size--;
                if (bucket.isEmpty()) {
                    byTime.remove(timestamp);
                }
            }
        }

        /** Edges with startTime <= timestamp <= endTime, newest first. */
        public List<Association> range(long startTime, long endTime) {
            List<Association> results = new ArrayList<>();
            for (TreeMap<Long, Association> bucket
                    : byTime.subMap(startTime, true, endTime, true).descendingMap().values()) {
                results.addAll(bucket.descendingMap().values());
            }
            return results;
        }

        /** All indexed edges, newest first. */
        public List<Association> all() {
            List<Association> results = new ArrayList<>();
            for (TreeMap<Long, Association> bucket : byTime.descendingMap().values()) {
                results.addAll(bucket.descendingMap().values());
            }
            return results;
        }

        public int size() {
            return size;
        }
    }

    /**
     * The asynchronous invalidation bus (Wormhole). Leader publishes an
     * event per write; a follower with a live bus is invalidated
     * immediately, a lagging one on reconnect.
     */
    public static class InvalidationBus {
        public static class Event {
            public final long id1;
            public final int atype;

            public Event(long id1, int atype) {
                this.id1 = id1;
                this.atype = atype;
            }
        }

        private final Map<FollowerCache, Deque<Event>> pending = new HashMap<>();

        public void subscribe(FollowerCache follower) {
            pending.putIfAbsent(follower, new ArrayDeque<>());
        }

        public void publish(Event event) {
            for (Map.Entry<FollowerCache, Deque<Event>> entry : pending.entrySet()) {
                if (entry.getKey().isBusLive()) {
                    entry.getKey().invalidate(event.id1, event.atype);
                } else {
                    entry.getValue().add(event);
                }
            }
        }

        /** Deliver queued events to one follower (called when it reconnects). */
        public int deliverPending(FollowerCache follower) {
            Deque<Event> queue = pending.getOrDefault(follower, new ArrayDeque<>());
            int delivered = 0;
            Event event;
            while ((event = queue.poll()) != null) {
                follower.invalidate(event.id1, event.atype);
                delivered++;
            }
            return delivered;
        }
    }

    public static class Database {
        public Map<Long, ObjectNode> objects = new HashMap<>();
        private final Map<String, TimeOrderedIndex> indexes = new HashMap<>();
        private final Map<String, Long> versions = new HashMap<>();

        public void addObject(ObjectNode obj) {
            objects.put(obj.id, obj);
        }

        public ObjectNode getObject(long id) {
            return objects.get(id);
        }

        private boolean isSupernode(long id1) {
            return id1 >= 1000;
        }

        private int getBucketId(long id1, long id2) {
            if (isSupernode(id1)) {
                return (int) (Math.abs(id2) % 10); // 10 virtual buckets
            }
            return 0;
        }

        private String keyFor(long id1, int atype, int bucketId) {
            return id1 + ":" + atype + ":" + bucketId;
        }

        private long bumpVersion(long id1, int atype) {
            String key = id1 + ":" + atype;
            long version = versions.getOrDefault(key, 0L) + 1;
            versions.put(key, version);
            return version;
        }

        public long getVersion(long id1, int atype) {
            return versions.getOrDefault(id1 + ":" + atype, 0L);
        }

        public long addAssociation(Association assoc) {
            String key = keyFor(assoc.id1, assoc.atype, getBucketId(assoc.id1, assoc.id2));
            indexes.computeIfAbsent(key, k -> new TimeOrderedIndex()).add(assoc);
            return bumpVersion(assoc.id1, assoc.atype);
        }

        public long deleteAssociation(long id1, int atype, long id2) {
            String key = keyFor(id1, atype, getBucketId(id1, id2));
            TimeOrderedIndex index = indexes.get(key);
            if (index != null) {
                for (Association edge : new ArrayList<>(index.all())) {
                    if (edge.id2 == id2) {
                        index.remove(edge.timestamp, edge.id2);
                    }
                }
            }
            return bumpVersion(id1, atype);
        }

        private List<TimeOrderedIndex> indexesFor(long id1, int atype) {
            List<TimeOrderedIndex> found = new ArrayList<>();
            int buckets = isSupernode(id1) ? 10 : 1;
            for (int i = 0; i < buckets; i++) {
                TimeOrderedIndex index = indexes.get(keyFor(id1, atype, i));
                if (index != null) {
                    found.add(index);
                }
            }
            return found;
        }

        public List<Association> getAssociations(long id1, int atype) {
            List<Association> results = new ArrayList<>();
            for (TimeOrderedIndex index : indexesFor(id1, atype)) {
                results.addAll(index.all());
            }
            results.sort(SocialGraphEngineTaoV3::compareEdges);
            return results;
        }

        /** Index-backed range query: O(log n + k) per bucket, not a full scan. */
        public List<Association> assocRange(long id1, int atype, long startTime, long endTime) {
            List<Association> results = new ArrayList<>();
            for (TimeOrderedIndex index : indexesFor(id1, atype)) {
                results.addAll(index.range(startTime, endTime));
            }
            results.sort(SocialGraphEngineTaoV3::compareEdges);
            return results;
        }

        public int assocCount(long id1, int atype) {
            int count = 0;
            for (TimeOrderedIndex index : indexesFor(id1, atype)) {
                count += index.size();
            }
            return count;
        }
    }

    /** Leader cache (L2): fronts the database and publishes invalidations. */
    public static class LeaderCache {
        private final Database db;
        private final InvalidationBus bus;
        private final Map<String, List<Association>> cache = new HashMap<>();

        public LeaderCache(Database db, InvalidationBus bus) {
            this.db = db;
            this.bus = bus;
        }

        private String listKey(long id1, int atype) {
            return id1 + ":" + atype;
        }

        public long addAssociation(Association assoc) {
            long version = db.addAssociation(assoc);
            cache.remove(listKey(assoc.id1, assoc.atype));
            bus.publish(new InvalidationBus.Event(assoc.id1, assoc.atype));
            return version;
        }

        public long deleteAssociation(long id1, int atype, long id2) {
            long version = db.deleteAssociation(id1, atype, id2);
            cache.remove(listKey(id1, atype));
            bus.publish(new InvalidationBus.Event(id1, atype));
            return version;
        }

        public List<Association> getAssociations(long id1, int atype) {
            return cache.computeIfAbsent(listKey(id1, atype), k -> db.getAssociations(id1, atype));
        }

        /** Ranges are served straight from the index tier, never cached whole. */
        public List<Association> assocRange(long id1, int atype, long startTime, long endTime) {
            return db.assocRange(id1, atype, startTime, endTime);
        }

        public int assocCount(long id1, int atype) {
            return db.assocCount(id1, atype);
        }

        public long getVersion(long id1, int atype) {
            return db.getVersion(id1, atype);
        }
    }

    /** Follower cache (L1): caches lists locally and indexes them for ranges. */
    public static class FollowerCache {
        public static class CacheEntry {
            public final List<Association> edges;
            public final TimeOrderedIndex index = new TimeOrderedIndex();
            public final long version;

            public CacheEntry(List<Association> edges, long version) {
                this.edges = edges;
                this.version = version;
                for (Association edge : edges) {
                    index.add(edge);
                }
            }
        }

        private final LeaderCache leader;
        private final Map<String, CacheEntry> cache = new HashMap<>();
        private boolean busLive = true;

        public FollowerCache(LeaderCache leader, InvalidationBus bus) {
            this.leader = leader;
            bus.subscribe(this);
        }

        public boolean isBusLive() {
            return busLive;
        }

        public void setBusLive(boolean live) {
            this.busLive = live;
        }

        public void invalidate(long id1, int atype) {
            cache.remove(id1 + ":" + atype);
        }

        public long addAssociation(Association assoc) {
            return leader.addAssociation(assoc);
        }

        public long deleteAssociation(long id1, int atype, long id2) {
            return leader.deleteAssociation(id1, atype, id2);
        }

        private CacheEntry entryFor(long id1, int atype) {
            String key = id1 + ":" + atype;
            CacheEntry entry = cache.get(key);
            if (entry == null) {
                entry = new CacheEntry(
                        new ArrayList<>(leader.getAssociations(id1, atype)),
                        leader.getVersion(id1, atype));
                cache.put(key, entry);
            }
            return entry;
        }

        public List<Association> getAssociations(long id1, int atype) {
            return new ArrayList<>(entryFor(id1, atype).edges);
        }

        /** Served from the follower's own index copy: O(log n + k) on a hit. */
        public List<Association> assocRange(long id1, int atype, long startTime, long endTime) {
            return entryFor(id1, atype).index.range(startTime, endTime);
        }

        public int cachedLists() {
            return cache.size();
        }
    }

    /** Wiring plus the bus-reconnect operation. */
    public static class GraphEngine {
        public final Database db;
        public final LeaderCache leader;
        public final FollowerCache follower;
        public final InvalidationBus bus;

        public GraphEngine() {
            this.db = new Database();
            this.bus = new InvalidationBus();
            this.leader = new LeaderCache(db, bus);
            this.follower = new FollowerCache(leader, bus);
        }

        /** Reconnect a lagging follower: flush every queued invalidation. */
        public int reconnectBus() {
            follower.setBusLive(true);
            return bus.deliverPending(follower);
        }
    }
}
