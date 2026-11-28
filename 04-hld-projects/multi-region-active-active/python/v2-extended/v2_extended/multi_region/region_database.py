"""v2-extended multi-region database, a step up from v1 with three
doc-named improvements:

1. Bounded replication queues (PITFALLS): per-peer queues have a
   configurable capacity. On overflow the oldest record is dropped and
   counted, so a prolonged partition cannot exhaust memory the way an
   unbounded queue exhausts a broker's disk. Lag stays observable via
   lag() instead of silently growing. Limitation: dropping is lossy.
   After the partition heals, the peer has silently missed the dropped
   writes - there is no anti-entropy resync in this simulator. The
   divergence is observable: dropped_records and the queue-overflow
   metric count every drop, so an operator can trigger a repair.
2. Clock-drift bound (PITFALLS): the HLC clamps remote clocks that run
   more than max_drift_ms ahead of the local physical clock, and the
   database takes an injectable clock source so drift is testable
   instead of relying on unsynchronized NTP time. Scope: the clamp only
   bounds the LOCAL clock's forward jump. A far-future remote timestamp
   can still win last-writer-wins on any replica, so this limits local
   clock damage rather than eliminating the LWW drift pitfall itself.
3. Replication metrics hooks (FOLLOW-UPS): a ReplicationMetrics sink
   receives write, replicate, overflow and drift events, the minimum
   needed to alert on replication lag across regions.
"""
import threading
import time
from collections import deque
from typing import Callable, Dict, List, Optional

from v2_extended.multi_region.hybrid_logical_clock import HybridLogicalClock
from v2_extended.multi_region.record import Record


def current_time_ms() -> int:
    return int(time.time() * 1000)


class ReplicationMetrics:
    """Counter sink for replication events. Tests and callers read the
    counters; a production hook would forward them to a metrics system."""

    def __init__(self):
        self.writes = 0
        self.replications = 0
        self.queue_overflows = 0
        self.drift_clamps = 0
        self._lock = threading.Lock()

    def on_write(self, region: str) -> None:
        with self._lock:
            self.writes += 1

    def on_replicate(self, source: str, target: str) -> None:
        with self._lock:
            self.replications += 1

    def on_queue_overflow(self, region: str, peer: str) -> None:
        with self._lock:
            self.queue_overflows += 1

    def on_drift_clamp(self, region: str) -> None:
        with self._lock:
            self.drift_clamps += 1


class RegionDatabase:
    def __init__(self, region_name: str, peer_regions: List[str],
                 queue_capacity: Optional[int] = None,
                 metrics: Optional[ReplicationMetrics] = None,
                 clock_source: Callable[[], int] = current_time_ms,
                 max_drift_ms: int = 60_000):
        if queue_capacity is not None and queue_capacity < 1:
            raise ValueError("queue_capacity must be >= 1")
        self.region_name = region_name
        self.store: Dict[str, Record] = {}
        self.clock_source = clock_source
        self.clock = HybridLogicalClock(clock_source(), 0, max_drift_ms)
        # None capacity keeps v1's unbounded behavior.
        self.queue_capacity = queue_capacity
        self.replication_queues: Dict[str, deque] = {
            peer: deque() for peer in peer_regions}
        self.dropped_records = 0
        self.metrics = metrics if metrics is not None else ReplicationMetrics()
        self.is_partitioned = False
        self._lock = threading.Lock()

    def set_partitioned(self, partitioned: bool):
        self.is_partitioned = partitioned

    def write(self, record_id: str, data: str) -> HybridLogicalClock:
        self.clock.tick(self.clock_source())
        record = Record(record_id, data, self.clock.clone_clock(), self.region_name)

        with self._lock:
            self.store[record_id] = record
            for peer, q in self.replication_queues.items():
                if self.queue_capacity is not None and len(q) >= self.queue_capacity:
                    q.popleft()  # drop the oldest; the backlog is bounded
                    self.dropped_records += 1
                    self.metrics.on_queue_overflow(self.region_name, peer)
                q.append(record)
        self.metrics.on_write(self.region_name)
        return self.clock.clone_clock()

    def read(self, record_id: str) -> Record:
        with self._lock:
            return self.store.get(record_id)

    def lag(self, peer: str) -> int:
        """Records still queued for a peer: the replication-lag signal
        FOLLOW-UPS asks to monitor. Unknown peers report 0 (mirrors the
        Java implementation)."""
        with self._lock:
            queue = self.replication_queues.get(peer)
            return len(queue) if queue is not None else 0

    def apply_replication(self, incoming_record: Record):
        before = self.clock.drift_clamped_count
        self.clock.update(incoming_record.hlc, self.clock_source())
        if self.clock.drift_clamped_count != before:
            self.metrics.on_drift_clamp(self.region_name)

        with self._lock:
            existing_record = self.store.get(incoming_record.id)
            if existing_record is None:
                self.store[incoming_record.id] = incoming_record
                return

            if incoming_record.hlc > existing_record.hlc:
                self.store[incoming_record.id] = incoming_record
            elif incoming_record.hlc == existing_record.hlc:
                if incoming_record.origin_region > existing_record.origin_region:
                    self.store[incoming_record.id] = incoming_record

    def replicate_to(self, target_db: 'RegionDatabase'):
        if self.is_partitioned or target_db.is_partitioned:
            return

        target_queue = self.replication_queues.get(target_db.region_name)
        if target_queue is None:
            return
        # Drain under the lock (writers mutate the same deque under it),
        # then apply outside it: holding self._lock while calling into
        # target_db would deadlock two regions replicating to each other.
        with self._lock:
            drained = list(target_queue)
            target_queue.clear()
        for record in drained:
            target_db.apply_replication(record)
            self.metrics.on_replicate(self.region_name, target_db.region_name)
