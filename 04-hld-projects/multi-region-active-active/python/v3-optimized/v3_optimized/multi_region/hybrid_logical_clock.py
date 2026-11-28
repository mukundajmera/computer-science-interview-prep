"""v3 parity alias: the v2 drift-bounded HLC is unchanged."""
from v2_extended.multi_region.hybrid_logical_clock import (
    HybridLogicalClock as _V2HybridLogicalClock,
)


class HybridLogicalClock(_V2HybridLogicalClock):
    """v2 parity: same algorithm, same max_drift_ms clamp. No new state."""
