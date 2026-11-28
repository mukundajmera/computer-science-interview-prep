"""v3-optimized multi-region database, on top of the merged v2.

v2's behavior is preserved (bounded queues, drift-bounded HLC, metrics);
v3 closes the two corruption gaps v2's own header documents as
limitations, plus the traveling-session gap FOLLOW-UPS.md #1 names:

1. Far-future LWW quarantine (PITFALLS clock-drift): v2's drift clamp
   bounds only the LOCAL clock's forward jump - a remote record whose
   physical timestamp is implausibly far ahead still WINS last-writer-
   wins and silently overwrites newer local data. v3 quarantines such
   records instead of merging them: the local value survives, the
   quarantine is counted (observable, so ops can alert on the skewed
   peer), and the skewed write never becomes visible. Trade-off: the
   quarantined write is lost rather than corrected - exactly the choice
   the pitfall demands when the alternative is silent corruption.
2. Anti-entropy repair after a partition heals (see
   anti_entropy_repair.py): v2 drops queued records on overflow and
   documents that the peer then silently misses those writes forever.
   v3's repair pass converges two replicas by exchanging the winning
   record for every divergent key (LWW is commutative and idempotent,
   so one pass suffices), with healed records counted.
3. Session consistency for a traveling user (see session_guard.py):
   FOLLOW-UPS.md #1's US->EU mid-session move keeps read-your-writes by
   catching the new region up to the session's write watermark before
   serving it.
"""
import threading
from typing import Callable, List, Optional

from v2_extended.multi_region.region_database import (
    RegionDatabase as _V2RegionDatabase,
    ReplicationMetrics as _V2ReplicationMetrics,
    current_time_ms,
)
from v2_extended.multi_region.record import Record


class ReplicationMetricsV3(_V2ReplicationMetrics):
    """v2 counters plus the v3 events: quarantines and repairs."""

    def __init__(self):
        super().__init__()
        self.quarantines = 0
        self.repair_passes = 0
        self.records_healed = 0
        self._v3_lock = threading.Lock()

    def on_quarantine(self, region: str) -> None:
        with self._v3_lock:
            self.quarantines += 1

    def on_repair(self, source: str, target: str, healed: int) -> None:
        with self._v3_lock:
            self.repair_passes += 1
            self.records_healed += healed


class RegionDatabaseV3(_V2RegionDatabase):
    """v2 database plus the far-future LWW quarantine (item 1).

    A record is quarantined when its HLC physical component is more than
    max_drift_ms ahead of the local physical clock: accepting it would
    let a skewed peer's write win LWW over legitimately newer local
    writes (the silent corruption PITFALLS describes). v2's drift clamp
    cannot prevent this - it only bounds the local clock, not the record
    comparison. Quarantined records are dropped before the merge and
    counted both on the database and on a v3 metrics sink (when one is
    attached; a plain v2 sink still receives all v2 events).
    """

    def __init__(self, region_name: str, peer_regions: List[str],
                 queue_capacity: Optional[int] = None,
                 metrics: Optional[_V2ReplicationMetrics] = None,
                 clock_source: Callable[[], int] = current_time_ms,
                 max_drift_ms: int = 60_000):
        super().__init__(region_name, peer_regions, queue_capacity,
                         metrics, clock_source, max_drift_ms)
        self._quarantine_clock_source = clock_source
        self._quarantine_max_drift_ms = max_drift_ms
        self.quarantined_records = 0

    def apply_replication(self, incoming_record: Record):
        ceiling = self._quarantine_clock_source() + self._quarantine_max_drift_ms
        if incoming_record.hlc.physical_time > ceiling:
            # Skewed far-future write: do NOT merge and do NOT advance
            # the local clock toward it; count it so the skew is visible.
            self.quarantined_records += 1
            on_quarantine = getattr(self.metrics, "on_quarantine", None)
            if on_quarantine is not None:
                on_quarantine(self.region_name)
            return
        super().apply_replication(incoming_record)
