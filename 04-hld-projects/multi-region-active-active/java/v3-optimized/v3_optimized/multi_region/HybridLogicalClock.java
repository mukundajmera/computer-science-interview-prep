package v3_optimized.multi_region;

/**
 * v3 parity alias: the v2 drift-bounded HLC is unchanged. No new state.
 */
public class HybridLogicalClock extends v2_extended.multi_region.HybridLogicalClock {
    public HybridLogicalClock(long physicalTime, int logicalCounter) {
        super(physicalTime, logicalCounter);
    }

    public HybridLogicalClock(long physicalTime, int logicalCounter, long maxDriftMs) {
        super(physicalTime, logicalCounter, maxDriftMs);
    }
}
