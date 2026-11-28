"""v3 optimization 3: read-your-writes for a traveling session
(FOLLOW-UPS.md #1).

A user who writes in the US and hops to the EU mid-session must not lose
their own writes to replication lag. The guard tracks the keys the
session has written (plus a monotonic watermark of its latest write);
when the session attaches in a new region, `attach` catches that region
up by read-repairing the source's CURRENT record for every written key -
the same records async replication would eventually deliver, pulled
synchronously at the moment consistency is required.

Read-your-writes means seeing the session's write OR a newer value for
the same key: the store keeps only the LWW winner per key, so when
another writer overwrites the session's key after the session's last
write, `attach` delivers that newer record rather than nothing.
Filtering by the watermark instead would strand the key entirely, since
the newer record sits above the watermark. The repair never invents
data and never rolls anything back: only records the source actually
holds for the session's own keys are applied, through the normal
replication merge, so quarantine and LWW rules still hold.
"""
import threading
from typing import Dict, Optional, Set

from v2_extended.multi_region.hybrid_logical_clock import HybridLogicalClock
from v3_optimized.multi_region.region_database import RegionDatabaseV3


class SessionGuard:
    """Tracks per-session written keys and performs catch-up on region
    switch."""

    def __init__(self):
        self._watermarks: Dict[str, HybridLogicalClock] = {}
        self._written_keys: Dict[str, Set[str]] = {}
        self._lock = threading.Lock()

    def note_write(self, session_id: str, key: str, clock: HybridLogicalClock):
        """Record one of the session's writes (watermark stays
        monotonic)."""
        with self._lock:
            current = self._watermarks.get(session_id)
            if current is None or clock > current:
                self._watermarks[session_id] = clock.clone_clock()
            self._written_keys.setdefault(session_id, set()).add(key)

    def watermark(self, session_id: str) -> Optional[HybridLogicalClock]:
        with self._lock:
            current = self._watermarks.get(session_id)
            return current.clone_clock() if current is not None else None

    def attach(self, session_id: str, source_db: RegionDatabaseV3,
               target_db: RegionDatabaseV3) -> int:
        """Catch target_db up on every key the session has written.

        Applies the source's current record for each written key,
        whatever its HLC: read-your-writes is satisfied by the session's
        own write or any newer value for the same key, and the source
        store only ever holds the LWW winner for a key. Returns the
        number of records applied. A session with no recorded writes
        needs no catch-up.
        """
        with self._lock:
            keys = set(self._written_keys.get(session_id, ()))
        applied = 0
        for key in keys:
            record = source_db.read(key)
            if record is None:
                continue
            before = target_db.read(key)
            target_db.apply_replication(record)
            after = target_db.read(key)
            if after is not before:
                applied += 1
        return applied
