package v2_extended.multi_region;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Queue;
import java.util.ArrayDeque;
import java.util.function.LongSupplier;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * v2 RegionDatabase. Same LWW + HLC + region tie-breaker + partition
 * simulation as v1 (the parity tests run the v1 scenarios against this
 * class). v2 adds three doc-named improvements:
 *
 * 1. Bounded replication queues (PITFALLS: a long partition makes an
 *    unbounded per-peer queue grow without limit). With a non-null
 *    queueCapacity each queue holds at most that many records; on
 *    overflow the oldest pending record is dropped and counted, so a
 *    prolonged partition cannot exhaust memory the way an unbounded
 *    queue exhausts a broker's disk. Lag stays observable via lag()
 *    instead of silently growing. A null capacity keeps v1's unbounded
 *    behavior. Limitation: dropping is lossy. After a partition heals,
 *    the peer has silently missed the dropped writes - there is no
 *    anti-entropy resync in this simulator. The divergence is
 *    observable: droppedRecords and the queue-overflow metric count
 *    every drop, so an operator can trigger a repair.
 * 2. Clock drift bound + injectable clock source (PITFALLS: physical
 *    clock drift silently corrupts LWW). All physical times come from
 *    an injectable source so drift is testable instead of relying on
 *    unsynchronized NTP time, and the HLC clamps remote clocks that run
 *    more than maxDriftMs ahead of the local physical clock. Scope:
 *    the clamp only bounds the LOCAL clock's forward jump. A far-future
 *    remote timestamp can still win last-writer-wins on any replica, so
 *    this limits local clock damage rather than eliminating the LWW
 *    drift pitfall itself.
 * 3. Replication metrics hooks (FOLLOW-UPS): a ReplicationMetrics sink
 *    receives write, replicate, overflow and drift events - the minimum
 *    needed to alert on replication lag across regions.
 *
 * lag() reports the records still queued for a peer: the replication-
 * lag signal FOLLOW-UPS asks to monitor.
 */
public class RegionDatabase {
    public static final long DEFAULT_MAX_DRIFT_MS = 60_000L;

    private final String regionName;
    private final Map<String, Record> store;
    private final HybridLogicalClock clock;
    private final Map<String, Queue<Record>> replicationQueues; // Target Region -> Queue
    private boolean isPartitioned;
    private final Integer queueCapacity;
    private final AtomicInteger droppedRecords = new AtomicInteger();
    private final ReplicationMetrics metrics;
    private final LongSupplier clockSource;

    /** v1-compatible constructor: unbounded queues, wall-clock time. */
    public RegionDatabase(String regionName, List<String> peerRegions) {
        this(regionName, peerRegions, null, new ReplicationMetrics(),
                System::currentTimeMillis, DEFAULT_MAX_DRIFT_MS);
    }

    public RegionDatabase(String regionName, List<String> peerRegions, Integer queueCapacity,
                          ReplicationMetrics metrics, LongSupplier clockSource, long maxDriftMs) {
        if (queueCapacity != null && queueCapacity < 1) {
            throw new IllegalArgumentException("queueCapacity must be >= 1");
        }
        this.regionName = regionName;
        this.store = new ConcurrentHashMap<>();
        this.clockSource = clockSource;
        this.clock = new HybridLogicalClock(clockSource.getAsLong(), 0, maxDriftMs);
        this.replicationQueues = new ConcurrentHashMap<>();
        for (String peer : peerRegions) {
            replicationQueues.put(peer, new ArrayDeque<>());
        }
        this.isPartitioned = false;
        this.queueCapacity = queueCapacity;
        this.metrics = metrics;
    }

    public void setPartitioned(boolean partitioned) {
        this.isPartitioned = partitioned;
    }

    public HybridLogicalClock write(String id, String data) {
        clock.tick(clockSource.getAsLong());

        Record record = new Record(id, data, clock.cloneClock(), regionName, false);
        store.put(id, record);

        // Enqueue for replication; a full queue drops the OLDEST
        // pending record (newest writes are the freshest state). Every
        // queue mutation and read in this class holds that queue's
        // monitor, so a concurrent write/replicateTo cannot corrupt
        // the deque (v1 used ConcurrentLinkedQueue; the bounded
        // check-then-act here needs a real critical section).
        for (Map.Entry<String, Queue<Record>> entry : replicationQueues.entrySet()) {
            Queue<Record> queue = entry.getValue();
            synchronized (queue) {
                if (queueCapacity != null && queue.size() >= queueCapacity) {
                    queue.poll();
                    droppedRecords.incrementAndGet();
                    metrics.onQueueOverflow(regionName, entry.getKey());
                }
                queue.add(record);
            }
        }

        metrics.onWrite(regionName);
        return clock.cloneClock();
    }

    public Record read(String id) {
        synchronized (this) {
            return store.get(id);
        }
    }

    /**
     * Records still queued for a peer: the replication-lag signal
     * FOLLOW-UPS asks to monitor.
     */
    public int lag(String peer) {
        Queue<Record> queue = replicationQueues.get(peer);
        if (queue == null) {
            return 0;
        }
        synchronized (queue) {
            return queue.size();
        }
    }

    public int getDroppedRecords() {
        return droppedRecords.get();
    }

    // Process incoming replication
    public void applyReplication(Record incomingRecord) {
        int clampsBefore = clock.getDriftClampedCount();
        clock.update(incomingRecord.getHlc(), clockSource.getAsLong());
        if (clock.getDriftClampedCount() != clampsBefore) {
            metrics.onDriftClamp(regionName);
        }

        store.compute(incomingRecord.getId(), (id, existingRecord) -> {
            if (existingRecord == null) {
                return incomingRecord;
            }

            int comparison = incomingRecord.getHlc().compareTo(existingRecord.getHlc());
            if (comparison > 0) {
                return incomingRecord;
            } else if (comparison == 0) {
                // Tie breaker using region name
                if (incomingRecord.getOriginRegion().compareTo(existingRecord.getOriginRegion()) > 0) {
                    return incomingRecord;
                } else {
                    return existingRecord;
                }
            } else {
                return existingRecord; // Existing is newer
            }
        });
    }

    public void replicateTo(RegionDatabase targetDb) {
        if (this.isPartitioned || targetDb.isPartitioned) {
            return; // Network partition simulation
        }

        Queue<Record> queue = replicationQueues.get(targetDb.regionName);
        if (queue != null) {
            // Drain under the queue's monitor (writers mutate the same
            // deque under it), then apply outside it: holding the lock
            // while calling into the target would deadlock two regions
            // replicating to each other.
            java.util.List<Record> drained = new java.util.ArrayList<>();
            synchronized (queue) {
                while (!queue.isEmpty()) {
                    drained.add(queue.poll());
                }
            }
            for (Record record : drained) {
                targetDb.applyReplication(record);
                metrics.onReplicate(regionName, targetDb.regionName);
            }
        }
    }

    public HybridLogicalClock getClock() {
        return clock;
    }

    public ReplicationMetrics getMetrics() {
        return metrics;
    }
}
