/**
 * A capacity-capped view over a v1 Partition (v2, FOLLOW-UPS.md #1).
 *
 * <p>v1 partitions grow without bound, so a slow or offline consumer lets the
 * broker OOM. BoundedPartition caps the retained log and REJECTS the newest
 * append when full (the producer sees the rejection and can slow down).
 * Drop-oldest is deliberately NOT offered: v1 offsets are log indices, so
 * evicting from the front would silently re-key every retained offset.
 *
 * <p>Cross-language: identical capacity, rejection and counter semantics as
 * the Python v2-extended BoundedPartition.
 */
public final class BoundedPartition {

    private final Partition partition;
    private final int maxSize;
    private final Object lock = new Object();
    private long rejectedCount = 0;

    public BoundedPartition(Partition partition, int maxSize) {
        if (partition == null) {
            throw new IllegalArgumentException("partition must not be null");
        }
        if (maxSize < 1) {
            throw new IllegalArgumentException("maxSize must be at least 1");
        }
        this.partition = partition;
        this.maxSize = maxSize;
    }

    public int getId() {
        return partition.getId();
    }

    public int getMaxSize() {
        return maxSize;
    }

    /** Appends rejected because the partition was full. */
    public long getRejectedCount() {
        synchronized (lock) {
            return rejectedCount;
        }
    }

    /** Appends if under capacity; returns null (and counts) when full. */
    public Message append(String messageId, String topicName, String payload,
                          String key, long timestampMillis) {
        synchronized (lock) {
            if (partition.size() >= maxSize) {
                rejectedCount++;
                return null;
            }
            return partition.append(messageId, topicName, payload, key, timestampMillis);
        }
    }

    public java.util.List<Message> readFrom(long startOffset) {
        return partition.readFrom(startOffset);
    }

    public int size() {
        return partition.size();
    }
}
