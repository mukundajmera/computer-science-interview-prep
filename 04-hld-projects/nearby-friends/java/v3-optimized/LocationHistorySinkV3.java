import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * v3 improvement #3: bounded history sink with back-pressure (FR4
 * historical persistence, PITFALLS.md #4's async durable path).
 *
 * Every accepted update - published or suppressed, never an
 * out-of-order or invalid one - is recorded to a bounded pending queue
 * that flush() drains in batches, mirroring the Kafka -> Cassandra
 * worker. When the queue is full the oldest pending entry is dropped
 * (recent locations are the valuable ones for analytics) and counted,
 * so the loss is observable; DESIGN.md already accepts occasional
 * packet loss.
 *
 * Invariant: recorded == flushed + pendingCount + droppedRecords.
 */
public class LocationHistorySinkV3 {

    private final int maxPending;
    private final ArrayDeque<LocationUpdateV2> pending = new ArrayDeque<>();
    private final List<List<LocationUpdateV2>> batches = new ArrayList<>();
    private long recorded = 0;
    private long droppedRecords = 0;
    private long flushed = 0;

    public LocationHistorySinkV3(int maxPending) {
        if (maxPending < 1) {
            throw new IllegalArgumentException("maxPending must be at least 1");
        }
        this.maxPending = maxPending;
    }

    public synchronized void record(LocationUpdateV2 update) {
        if (pending.size() >= maxPending) {
            pending.pollFirst(); // drop oldest: recent history is the valuable part
            droppedRecords++;
        }
        pending.addLast(update);
        recorded++;
    }

    /**
     * Drain up to maxBatch pending records as one batch (the async
     * worker's write to the durable store).
     */
    public synchronized List<LocationUpdateV2> flush(int maxBatch) {
        List<LocationUpdateV2> batch = new ArrayList<>();
        while (!pending.isEmpty() && batch.size() < maxBatch) {
            batch.add(pending.pollFirst());
        }
        if (!batch.isEmpty()) {
            batches.add(batch);
            flushed += batch.size();
        }
        return batch;
    }

    public synchronized int pendingCount() {
        return pending.size();
    }

    public synchronized long getRecorded() {
        return recorded;
    }

    public synchronized long getDroppedRecords() {
        return droppedRecords;
    }

    public synchronized long getFlushed() {
        return flushed;
    }

    /** Batches drained so far (stand-in for the durable store). */
    public synchronized List<List<LocationUpdateV2>> getBatches() {
        return new ArrayList<>(batches);
    }
}
