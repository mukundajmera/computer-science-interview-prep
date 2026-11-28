package v3_optimized.multi_region;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

import v2_extended.multi_region.Record;
import v2_extended.multi_region.RegionDatabase;
import v2_extended.multi_region.ReplicationMetrics;

/**
 * v3-optimized multi-region database, on top of the merged v2.
 *
 * v2's behavior is preserved (bounded queues, drift-bounded HLC,
 * metrics); v3 closes the corruption gaps v2's own header documents as
 * limitations:
 *
 * 1. Far-future LWW quarantine (this class): v2's drift clamp bounds
 *    only the LOCAL clock's forward jump - a remote record whose
 *    physical timestamp is implausibly far ahead still WINS last-writer-
 *    wins and silently overwrites newer local data. v3 quarantines such
 *    records instead of merging them: the local value survives, the
 *    quarantine is counted (observable, so ops can alert on the skewed
 *    peer), and the skewed write never becomes visible. Trade-off: the
 *    quarantined write is lost rather than corrected - exactly the
 *    choice the pitfall demands when the alternative is silent
 *    corruption.
 * 2. Anti-entropy repair after a partition heals: see AntiEntropyRepair.
 * 3. Session consistency for a traveling user: see SessionGuard.
 */
public class RegionDatabaseV3 extends RegionDatabase {

    private final String regionNameV3;
    private final LongSupplier quarantineClockSource;
    private final long quarantineMaxDriftMs;
    private final AtomicInteger quarantinedRecords = new AtomicInteger();
    // Superset of the keys the store holds (a record that loses the LWW
    // merge is still tracked - harmless for repair, which re-reads).
    // v2's store map is private, so v3 maintains this index itself.
    private final Set<String> knownIds = ConcurrentHashMap.newKeySet();

    public RegionDatabaseV3(String regionName, List<String> peerRegions) {
        this(regionName, peerRegions, null, new ReplicationMetricsV3(),
                System::currentTimeMillis, DEFAULT_MAX_DRIFT_MS);
    }

    public RegionDatabaseV3(String regionName, List<String> peerRegions, Integer queueCapacity,
                            ReplicationMetrics metrics, LongSupplier clockSource, long maxDriftMs) {
        super(regionName, peerRegions, queueCapacity, metrics, clockSource, maxDriftMs);
        this.regionNameV3 = regionName; // v2 keeps its copy private
        this.quarantineClockSource = clockSource;
        this.quarantineMaxDriftMs = maxDriftMs;
    }

    @Override
    public HybridLogicalClock write(String id, String data) {
        // Return type widens to the v3 alias; behavior identical.
        v2_extended.multi_region.HybridLogicalClock clock = super.write(id, data);
        knownIds.add(id);
        return new HybridLogicalClock(clock.getPhysicalTime(), clock.getLogicalCounter(),
                quarantineMaxDriftMs);
    }

    @Override
    public void applyReplication(Record incomingRecord) {
        long ceiling = quarantineClockSource.getAsLong() + quarantineMaxDriftMs;
        if (incomingRecord.getHlc().getPhysicalTime() > ceiling) {
            // Skewed far-future write: do NOT merge and do NOT advance
            // the local clock toward it; count it so the skew is visible.
            quarantinedRecords.incrementAndGet();
            ReplicationMetrics metrics = getMetrics();
            if (metrics instanceof ReplicationMetricsV3) {
                ((ReplicationMetricsV3) metrics).onQuarantine(regionNameV3);
            }
            return;
        }
        super.applyReplication(incomingRecord);
        knownIds.add(incomingRecord.getId());
    }

    /** Region name (v2 keeps its copy private; repair metrics need it). */
    public String getRegionNameForRepair() {
        return regionNameV3;
    }

    public int getQuarantinedRecords() {
        return quarantinedRecords.get();
    }

    /** Snapshot of every key this replica has ever accepted (repair aid). */
    public Set<String> getKnownIds() {
        return new java.util.HashSet<>(knownIds);
    }
}
