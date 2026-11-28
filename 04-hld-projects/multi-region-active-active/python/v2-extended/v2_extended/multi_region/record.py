from typing import Any
from v2_extended.multi_region.hybrid_logical_clock import HybridLogicalClock


class Record:
    """v2 record: identical shape to v1 (id, data, hlc, origin region,
    tombstone). The record was not the weakness the docs name; the
    changes live in the clock (drift bound) and the database (bounded
    queues, metrics)."""

    def __init__(self, id: str, data: Any, hlc: HybridLogicalClock, origin_region: str, tombstone: bool = False):
        self.id = id
        self.data = data
        self.hlc = hlc
        self.origin_region = origin_region
        self.tombstone = tombstone
