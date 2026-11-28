package v3_optimized.multi_region;

import java.util.HashSet;
import java.util.Set;

import v2_extended.multi_region.Record;

/**
 * v3 optimization 2: anti-entropy repair after a partition heals.
 *
 * v2's bounded replication queues drop the OLDEST record on overflow and
 * document the consequence: the peer then silently misses those writes
 * forever - there is no resync. One repair pass closes that gap.
 *
 * LWW with the (hlc, originRegion) order is commutative, associative and
 * idempotent, so exchanging the winning record for every divergent key
 * converges both replicas in a single pass regardless of how the
 * divergence happened (dropped queue entries, lost messages, a peer that
 * was down). Records move through applyReplication, so every ingress
 * rule applies unchanged - including the v3 far-future quarantine, which
 * means a skewed record cannot smuggle itself into a healthy region via
 * a repair. Healed records are counted on the receiving side's metrics.
 */
public class AntiEntropyRepair {

    /** The exact order v2's applyReplication merge uses. */
    private static boolean wins(Record challenger, Record holder) {
        int comparison = challenger.getHlc().compareTo(holder.getHlc());
        if (comparison != 0) {
            return comparison > 0;
        }
        return challenger.getOriginRegion().compareTo(holder.getOriginRegion()) > 0;
    }

    /**
     * One repair pass between two regions; returns records healed.
     * Healed = records applied to a replica that did not already hold
     * that exact winner. After the pass, every key held by either
     * replica holds the same winning record on both (unless the winner
     * tripped the far-future quarantine, which is counted there).
     */
    public static int repair(RegionDatabaseV3 first, RegionDatabaseV3 second) {
        Set<String> keys = new HashSet<>(first.getKnownIds());
        keys.addAll(second.getKnownIds());
        int healed = 0;
        for (String key : keys) {
            Record firstRecord = first.read(key);
            Record secondRecord = second.read(key);
            if (firstRecord != null
                    && (secondRecord == null || wins(firstRecord, secondRecord))) {
                healed += deliver(firstRecord, first, second);
            } else if (secondRecord != null
                    && (firstRecord == null || wins(secondRecord, firstRecord))) {
                healed += deliver(secondRecord, second, first);
            }
            // Equal winners on both sides: nothing to heal.
        }
        return healed;
    }

    /**
     * Apply one winning record; 1 when it landed, 0 when the receiver's
     * far-future quarantine refused it (counted there, so the divergence
     * stays observable instead of being hidden by the repair counter).
     */
    private static int deliver(Record record, RegionDatabaseV3 sender,
                               RegionDatabaseV3 receiver) {
        int quarantinedBefore = receiver.getQuarantinedRecords();
        receiver.applyReplication(record);
        if (receiver.getQuarantinedRecords() != quarantinedBefore) {
            return 0;
        }
        if (receiver.getMetrics() instanceof ReplicationMetricsV3) {
            ((ReplicationMetricsV3) receiver.getMetrics()).onRepair(
                    sender.getRegionNameForRepair(), receiver.getRegionNameForRepair(), 1);
        }
        return 1;
    }
}
