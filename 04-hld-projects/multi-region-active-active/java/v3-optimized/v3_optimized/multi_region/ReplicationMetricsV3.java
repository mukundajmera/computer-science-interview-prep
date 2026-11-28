package v3_optimized.multi_region;

/**
 * v2 counters plus the v3 events: quarantines and repairs.
 */
public class ReplicationMetricsV3 extends v2_extended.multi_region.ReplicationMetrics {
    private int quarantines = 0;
    private int repairPasses = 0;
    private int recordsHealed = 0;

    public synchronized void onQuarantine(String region) {
        quarantines++;
    }

    public synchronized void onRepair(String source, String target, int healed) {
        repairPasses++;
        recordsHealed += healed;
    }

    public synchronized int getQuarantines() {
        return quarantines;
    }

    public synchronized int getRepairPasses() {
        return repairPasses;
    }

    public synchronized int getRecordsHealed() {
        return recordsHealed;
    }
}
