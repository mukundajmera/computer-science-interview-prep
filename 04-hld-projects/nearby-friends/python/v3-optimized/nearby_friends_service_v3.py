"""
v3-optimized nearby friends service.

Improvements over v2-extended (each has dedicated tests):

1. Movement-threshold publish suppression (DESIGN.md "Battery Saver"
   variant; DESIGN.md sizing names the 1.33M/s fan-out - not ingest -
   as the bottleneck): an accepted update whose displacement from the
   user's last PUBLISHED position is below min_publish_distance_miles
   refreshes the stored location (TTL stays fresh and reconnect
   snapshots stay accurate) and is persisted to history, but is NOT
   fanned out. Comparing against the last published position - not the
   last stored one - keeps subscriber-visible staleness bounded by the
   threshold even when the user creeps in small steps. A last-published
   position older than the TTL counts as absent: the first update after
   a quiet gap always publishes, because a subscriber's view of the
   user has expired by then (v2 would fan out too). The saved pushes
   are counted in suppressed_publishes. Default None: v2 behavior,
   every accepted update publishes.

2. Bounded location cache (bounded memory; the 10-minute TTL of FR3):
   when max_active_users is set, the active-user table evicts entries
   whose update is older than the TTL (via an injectable clock) and,
   when more distinct users than the cap are active, evicts the least
   recently updated ones, so the table stays within the cap under both
   an idle build-up of stale entries and a spray of fresh users. The
   suppression side-state (_last_published) is trimmed alongside, so
   every per-user map stays within the cap; a user whose entry was
   evicted re-publishes as fresh on their next update (bounded
   staleness is the trade-off for a hard bound). Eviction is lazy (on
   writes), Redis-style, and each scan is O(cap) because the table is
   capped. evicted_entries counts both paths. Default None: v2
   behavior, unbounded.

3. Bounded history sink with back-pressure (FR4 historical persistence,
   PITFALLS.md #4's async durable path): every accepted update -
   published or suppressed, never an out-of-order or invalid one - is
   recorded to a bounded pending queue that flush() drains in batches,
   mirroring the Kafka -> Cassandra worker. When the queue is full the
   oldest pending entry is dropped (recent locations are the valuable
   ones for analytics) and counted in dropped_records, so the loss is
   observable; DESIGN.md already accepts occasional packet loss.
"""

import math
import time
from collections import deque
from threading import Lock
from typing import Callable, Dict, List, Optional

from nearby_friends_service_v2 import LocationUpdate as LocationUpdateV2
from nearby_friends_service_v2 import NearbyFriendsService as NearbyFriendsServiceV2
from nearby_friends_service_v2 import PubSubBus as PubSubBusV2
from nearby_friends_service_v2 import TTL_SECONDS


class LocationUpdate(LocationUpdateV2):
    """v3 value shape: identical to v2 (state-free alias)."""


class PubSubBus(PubSubBusV2):
    """v3 bus: v2 behavior unchanged, per-channel metrics inherited."""


class LocationHistorySink:
    """Bounded pending queue + batched flush (improvement #3).

    Invariants: recorded == flushed + pending_count + dropped_records.
    """

    def __init__(self, max_pending: int):
        if max_pending < 1:
            raise ValueError("max_pending must be at least 1")
        self.max_pending = max_pending
        self._pending = deque()
        self.batches: List[List[LocationUpdateV2]] = []
        self.recorded = 0
        self.dropped_records = 0
        self.flushed = 0
        self._lock = Lock()

    def record(self, update: LocationUpdateV2):
        with self._lock:
            if len(self._pending) >= self.max_pending:
                self._pending.popleft()  # drop oldest: recent history is the valuable part
                self.dropped_records += 1
            self._pending.append(update)
            self.recorded += 1

    def flush(self, max_batch: int) -> List[LocationUpdateV2]:
        """Drain up to max_batch pending records as one batch (the async
        worker's write to the durable store)."""
        with self._lock:
            batch: List[LocationUpdateV2] = []
            while self._pending and len(batch) < max_batch:
                batch.append(self._pending.popleft())
            if batch:
                self.batches.append(batch)
                self.flushed += len(batch)
            return batch

    @property
    def pending_count(self) -> int:
        with self._lock:
            return len(self._pending)


class NearbyFriendsService(NearbyFriendsServiceV2):
    """v2 behavior plus suppression (1), a bounded cache (2) and a
    history sink (3)."""

    def __init__(self,
                 pub_sub_bus: PubSubBusV2,
                 throttle_interval_seconds: Optional[float] = None,
                 clock: Callable[[], float] = time.time,
                 min_publish_distance_miles: Optional[float] = None,
                 max_active_users: Optional[int] = None,
                 history_sink: Optional[LocationHistorySink] = None):
        super().__init__(pub_sub_bus, throttle_interval_seconds)
        if max_active_users is not None and max_active_users < 1:
            raise ValueError("max_active_users must be at least 1")
        if min_publish_distance_miles is not None and min_publish_distance_miles <= 0:
            raise ValueError("min_publish_distance_miles must be positive")
        self._clock = clock
        self._min_publish_distance_miles = min_publish_distance_miles
        self._max_active_users = max_active_users
        self._history_sink = history_sink
        self._last_published: Dict[str, LocationUpdateV2] = {}
        self.suppressed_publishes = 0
        self.evicted_entries = 0

    def update_location(self, user_id: str, latitude: float, longitude: float, timestamp: float):
        # Validation and the out-of-order guard are v2's, re-stated here
        # because improvement #1 must interpose between the store and the
        # publish (super's method does both).
        self._validate_coordinates(latitude, longitude)
        update = LocationUpdate(user_id, latitude, longitude, timestamp)
        with self.lock:
            existing = self.active_user_locations.get(user_id)
            if existing is not None and update.timestamp < existing.timestamp:
                return  # out-of-order: not stored, not published, not in history
            self.active_user_locations[user_id] = update
            self._evict_locked()
        if self._history_sink is not None:
            self._history_sink.record(update)
        with self.lock:
            last_published = self._last_published.get(user_id)
            if last_published is not None and timestamp - last_published.timestamp >= TTL_SECONDS:
                # The subscriber-side view has expired: publish as if
                # there were no prior published position.
                last_published = None
            if (self._min_publish_distance_miles is not None
                    and last_published is not None
                    and self.calculate_haversine_distance(
                        last_published.latitude, last_published.longitude,
                        latitude, longitude) < self._min_publish_distance_miles):
                # Improvement #1: stored and persisted, just not fanned out.
                self.suppressed_publishes += 1
                return
            self._last_published[user_id] = update
        self.pub_sub_bus.publish(user_id, update)

    def _evict_locked(self):
        """Improvement #2: keep the active table within max_active_users.

        Path 1 removes entries older than the TTL (idle build-up); path 2
        evicts the least recently updated entries while over the cap
        (fresh-user spray). Caller must hold self.lock.
        """
        if self._max_active_users is None:
            return
        now = self._clock()
        stale = [uid for uid, u in self.active_user_locations.items()
                 if u.timestamp < now - TTL_SECONDS]
        for uid in stale:
            del self.active_user_locations[uid]
            self._last_published.pop(uid, None)  # keep side-state bounded too
            self.evicted_entries += 1
        while len(self.active_user_locations) > self._max_active_users:
            oldest_uid = min(self.active_user_locations,
                             key=lambda k: self.active_user_locations[k].timestamp)
            del self.active_user_locations[oldest_uid]
            self._last_published.pop(oldest_uid, None)  # keep side-state bounded too
            self.evicted_entries += 1
