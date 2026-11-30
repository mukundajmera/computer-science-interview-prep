"""v3-optimized TAO social graph engine. v1 and v2 keep their own files
untouched; v3's step-ups are the ones the project's backlog calls for:

1. Cache tiers with leader/follower invalidation modeled explicitly:
   the invalidation bus (Wormhole in DESIGN.md) is a first-class object
   with a per-follower pending queue, so bus lag is visible: a follower
   whose bus is lagging keeps serving its cached copy until the event
   is delivered.
2. Association-list range queries backed by a time-ordered index
   (TimeOrderedIndex): edges live in a per-(id1, atype, bucket) index
   ordered by (timestamp, id2), so assoc_range costs O(log n + k)
   instead of the O(n) materialize-and-filter scan v1/v2 use.

Supernode virtual bucketing (10 buckets when id1 >= 1000) and the
(timestamp desc, id2 desc) edge ordering are the v1/v2 conventions,
unchanged.
"""

import bisect
from collections import deque


def _edge_key(assoc):
    return (assoc.timestamp, assoc.id2)


def _sort_edges(edges):
    return sorted(edges, key=lambda a: (a.timestamp, a.id2), reverse=True)


class ObjectNode:
    def __init__(self, id, otype, data):
        self.id = id
        self.otype = otype
        self.data = data


class Association:
    def __init__(self, id1, atype, id2, timestamp, data):
        self.id1 = id1
        self.atype = atype
        self.id2 = id2
        self.timestamp = timestamp
        self.data = data


class TimeOrderedIndex:
    """Per-association-list time-ordered index. Edges are keyed by
    (timestamp, id2) in a sorted key list so a range query touches only
    the window it returns: O(log n + k) instead of scanning the list."""

    def __init__(self):
        self._keys = []          # sorted (timestamp, id2) ascending
        self._edges = {}         # (timestamp, id2) -> Association

    def add(self, assoc):
        key = _edge_key(assoc)
        bisect.insort(self._keys, key)
        self._edges[key] = assoc

    def remove(self, timestamp, id2):
        key = (timestamp, id2)
        if key in self._edges:
            del self._edges[key]
            idx = bisect.bisect_left(self._keys, key)
            if idx < len(self._keys) and self._keys[idx] == key:
                self._keys.pop(idx)

    def range(self, start_time, end_time):
        """Edges with start_time <= timestamp <= end_time, newest first."""
        lo = bisect.bisect_left(self._keys, (start_time, float('-inf')))
        hi = bisect.bisect_right(self._keys, (end_time, float('inf')))
        return [self._edges[k] for k in reversed(self._keys[lo:hi])]

    def all(self):
        """All indexed edges, newest first."""
        return [self._edges[k] for k in reversed(self._keys)]

    def size(self):
        return len(self._keys)


class InvalidationBus:
    """The asynchronous invalidation bus (Wormhole). Leader publishes an
    event per write; a follower with a live bus is invalidated
    immediately, a lagging one on reconnect."""

    class Event:
        def __init__(self, id1, atype):
            self.id1 = id1
            self.atype = atype

    def __init__(self):
        self._pending = {}  # follower -> deque of Events

    def subscribe(self, follower):
        self._pending.setdefault(follower, deque())

    def publish(self, event):
        for follower, queue in self._pending.items():
            if follower.is_bus_live():
                follower.invalidate(event.id1, event.atype)
            else:
                queue.append(event)

    def deliver_pending(self, follower):
        """Deliver queued events to one follower (called when it reconnects)."""
        queue = self._pending.get(follower, deque())
        delivered = 0
        while queue:
            event = queue.popleft()
            follower.invalidate(event.id1, event.atype)
            delivered += 1
        return delivered


class Database:
    def __init__(self):
        self.objects = {}
        self._indexes = {}
        self._versions = {}

    def add_object(self, obj):
        self.objects[obj.id] = obj

    def get_object(self, id):
        return self.objects.get(id)

    def _is_supernode(self, id1):
        return id1 >= 1000

    def _get_bucket_id(self, id1, id2):
        if self._is_supernode(id1):
            return abs(id2) % 10  # 10 virtual buckets
        return 0

    def _key_for(self, id1, atype, bucket_id):
        return f"{id1}:{atype}:{bucket_id}"

    def _bump_version(self, id1, atype):
        key = f"{id1}:{atype}"
        self._versions[key] = self._versions.get(key, 0) + 1
        return self._versions[key]

    def get_version(self, id1, atype):
        return self._versions.get(f"{id1}:{atype}", 0)

    def add_association(self, assoc):
        key = self._key_for(assoc.id1, assoc.atype, self._get_bucket_id(assoc.id1, assoc.id2))
        self._indexes.setdefault(key, TimeOrderedIndex()).add(assoc)
        return self._bump_version(assoc.id1, assoc.atype)

    def delete_association(self, id1, atype, id2):
        key = self._key_for(id1, atype, self._get_bucket_id(id1, id2))
        index = self._indexes.get(key)
        if index is not None:
            for edge in index.all():
                if edge.id2 == id2:
                    index.remove(edge.timestamp, edge.id2)
        return self._bump_version(id1, atype)

    def _indexes_for(self, id1, atype):
        buckets = 10 if self._is_supernode(id1) else 1
        return [self._indexes[self._key_for(id1, atype, i)]
                for i in range(buckets)
                if self._key_for(id1, atype, i) in self._indexes]

    def get_associations(self, id1, atype):
        results = []
        for index in self._indexes_for(id1, atype):
            results.extend(index.all())
        return _sort_edges(results)

    def assoc_range(self, id1, atype, start_time, end_time):
        """Index-backed range query: O(log n + k) per bucket, not a full scan."""
        results = []
        for index in self._indexes_for(id1, atype):
            results.extend(index.range(start_time, end_time))
        return _sort_edges(results)

    def assoc_count(self, id1, atype):
        return sum(index.size() for index in self._indexes_for(id1, atype))


class LeaderCache:
    """Leader cache (L2): fronts the database and publishes invalidations."""

    def __init__(self, db, bus):
        self._db = db
        self._bus = bus
        self._cache = {}

    def _list_key(self, id1, atype):
        return f"{id1}:{atype}"

    def add_association(self, assoc):
        version = self._db.add_association(assoc)
        self._cache.pop(self._list_key(assoc.id1, assoc.atype), None)
        self._bus.publish(InvalidationBus.Event(assoc.id1, assoc.atype))
        return version

    def delete_association(self, id1, atype, id2):
        version = self._db.delete_association(id1, atype, id2)
        self._cache.pop(self._list_key(id1, atype), None)
        self._bus.publish(InvalidationBus.Event(id1, atype))
        return version

    def get_associations(self, id1, atype):
        key = self._list_key(id1, atype)
        if key not in self._cache:
            self._cache[key] = self._db.get_associations(id1, atype)
        return self._cache[key]

    def assoc_range(self, id1, atype, start_time, end_time):
        """Ranges are served straight from the index tier, never cached whole."""
        return self._db.assoc_range(id1, atype, start_time, end_time)

    def assoc_count(self, id1, atype):
        return self._db.assoc_count(id1, atype)

    def get_version(self, id1, atype):
        return self._db.get_version(id1, atype)


class FollowerCache:
    """Follower cache (L1): caches lists locally and indexes them for ranges."""

    class CacheEntry:
        def __init__(self, edges, version):
            self.edges = edges
            self.index = TimeOrderedIndex()
            self.version = version
            for edge in edges:
                self.index.add(edge)

    def __init__(self, leader, bus):
        self._leader = leader
        self._cache = {}
        self._bus_live = True
        bus.subscribe(self)

    def is_bus_live(self):
        return self._bus_live

    def set_bus_live(self, live):
        self._bus_live = live

    def invalidate(self, id1, atype):
        self._cache.pop(f"{id1}:{atype}", None)

    def add_association(self, assoc):
        return self._leader.add_association(assoc)

    def delete_association(self, id1, atype, id2):
        return self._leader.delete_association(id1, atype, id2)

    def _entry_for(self, id1, atype):
        key = f"{id1}:{atype}"
        entry = self._cache.get(key)
        if entry is None:
            entry = FollowerCache.CacheEntry(
                list(self._leader.get_associations(id1, atype)),
                self._leader.get_version(id1, atype))
            self._cache[key] = entry
        return entry

    def get_associations(self, id1, atype):
        return list(self._entry_for(id1, atype).edges)

    def assoc_range(self, id1, atype, start_time, end_time):
        """Served from the follower's own index copy: O(log n + k) on a hit."""
        return self._entry_for(id1, atype).index.range(start_time, end_time)

    def cached_lists(self):
        return len(self._cache)


class GraphEngine:
    """Wiring plus the bus-reconnect operation."""

    def __init__(self):
        self.db = Database()
        self.bus = InvalidationBus()
        self.leader = LeaderCache(self.db, self.bus)
        self.follower = FollowerCache(self.leader, self.bus)

    def reconnect_bus(self):
        """Reconnect a lagging follower: flush every queued invalidation."""
        self.follower.set_bus_live(True)
        return self.bus.deliver_pending(self.follower)
