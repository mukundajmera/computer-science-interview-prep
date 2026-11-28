"""v3 parity alias: the record shape was not the weakness the docs name."""
from v2_extended.multi_region.record import Record as _V2Record


class Record(_V2Record):
    """v2 parity: id, data, hlc, origin region, tombstone. No new state."""
