package v2_extended.multi_region;

/**
 * v2 item 3 (FOLLOW-UPS): replication metrics hooks.
 *
 * Counter sink for replication events - the minimum needed to alert on
 * replication lag across regions. Tests and callers read the counters;
 * a production hook would forward them to a metrics system.
 */
public class ReplicationMetrics {
    private int writes = 0;
    private int replications = 0;
    private int queueOverflows = 0;
    private int driftClamps = 0;

    public synchronized void onWrite(String region) {
        writes++;
    }

    public synchronized void onReplicate(String source, String target) {
        replications++;
    }

    public synchronized void onQueueOverflow(String region, String peer) {
        queueOverflows++;
    }

    public synchronized void onDriftClamp(String region) {
        driftClamps++;
    }

    public int getWrites() {
        return writes;
    }

    public int getReplications() {
        return replications;
    }

    public int getQueueOverflows() {
        return queueOverflows;
    }

    public int getDriftClamps() {
        return driftClamps;
    }
}
