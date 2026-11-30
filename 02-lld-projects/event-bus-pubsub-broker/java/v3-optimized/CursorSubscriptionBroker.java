import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v3-optimized broker: partitioned topics, bounded queues with
 * backpressure, and a per-subscriber cursor.
 *
 * v1 delivers through consumer-group shared offsets; v2 caps partitions
 * with reject-newest backpressure because its index-based offsets cannot
 * survive eviction. v3's cursors are ABSOLUTE offsets, so a full
 * partition may evict its oldest message once every subscriber's cursor
 * has passed it - and only then. A publish that would drop an unconsumed
 * message is rejected: that rejection is the backpressure signal, now
 * driven by the slowest subscriber instead of by raw capacity.
 *
 * Polling advances the subscriber's cursor (poll-commits), matching the
 * at-most-once cursor semantics Kafka exposes with auto-commit.
 */
public final class CursorSubscriptionBroker {

    /** One bounded partition whose retention is cursor-aware. */
    static final class CursorPartition {
        private final int id;
        private final int maxSize;
        private final Deque<Message> log = new ArrayDeque<>();
        private long baseOffset = 0;
        private long nextOffset = 0;
        private long rejectedCount = 0;

        CursorPartition(int id, int maxSize) {
            this.id = id;
            this.maxSize = maxSize;
        }

        int getId() { return id; }
        long getBaseOffset() { return baseOffset; }
        long getNextOffset() { return nextOffset; }
        long getRejectedCount() { return rejectedCount; }
        int size() { return log.size(); }

        /**
         * Append, evicting the oldest retained message only when every
         * subscriber cursor has passed it. Returns null (backpressure)
         * when eviction would drop an unconsumed message.
         */
        Message append(String messageId, String topicName, String payload, String key,
                       long timestampMillis, long minSubscriberCursor) {
            if (log.size() >= maxSize) {
                if (minSubscriberCursor <= baseOffset) {
                    rejectedCount++;
                    return null; // slowest subscriber still needs the oldest message
                }
                log.pollFirst();
                baseOffset++;
            }
            Message message = new Message(messageId, topicName, payload, key, timestampMillis, id, nextOffset++);
            log.addLast(message);
            return message;
        }

        /** Messages at or after the absolute cursor, oldest first. */
        List<Message> readFrom(long cursor, int maxMessages) {
            List<Message> out = new ArrayList<>();
            for (Message message : log) {
                if (message.getOffset() >= cursor) {
                    out.add(message);
                    if (out.size() >= maxMessages) break;
                }
            }
            return out;
        }
    }

    private final String topicName;
    private final int partitionCount;
    private final List<CursorPartition> partitions = new ArrayList<>();
    private final Map<String, long[]> cursors = new HashMap<>();
    private long roundRobin = 0;
    private long sequence = 0;
    private long clockMillis = 0;

    public CursorSubscriptionBroker(String topicName, int partitionCount, int maxPartitionSize) {
        if (partitionCount < 1) throw new IllegalArgumentException("partitionCount must be >= 1");
        this.topicName = topicName;
        this.partitionCount = partitionCount;
        for (int i = 0; i < partitionCount; i++) {
            partitions.add(new CursorPartition(i, maxPartitionSize));
        }
    }

    /** Keyed messages hash to one partition (ordering per key); keyless round-robin. */
    private int partitionFor(String key) {
        if (key != null) {
            return (int) (Math.abs((long) key.hashCode()) % partitionCount);
        }
        return (int) (roundRobin++ % partitionCount);
    }

    private long minCursor(int partitionId) {
        long min = Long.MAX_VALUE;
        for (long[] subscriberCursors : cursors.values()) {
            min = Math.min(min, subscriberCursors[partitionId]);
        }
        return min == Long.MAX_VALUE ? partitions.get(partitionId).getNextOffset() : min;
    }

    /** Publish; returns the Message, or null when backpressure rejected it. */
    public Message publish(String payload, String key) {
        int partitionId = partitionFor(key);
        CursorPartition partition = partitions.get(partitionId);
        synchronized (partition) {
            return partition.append("msg-" + (++sequence), topicName, payload, key,
                    ++clockMillis, minCursor(partitionId));
        }
    }

    /** Register a subscriber; fromBeginning starts its cursors at the retained base. */
    public void subscribe(String subscriberId, boolean fromBeginning) {
        long[] subscriberCursors = new long[partitionCount];
        for (int i = 0; i < partitionCount; i++) {
            subscriberCursors[i] = fromBeginning
                    ? partitions.get(i).getBaseOffset()
                    : partitions.get(i).getNextOffset();
        }
        cursors.put(subscriberId, subscriberCursors);
    }

    /** Poll up to maxMessagesPerPartition per partition; advances the cursor past what it returns. */
    public List<Message> poll(String subscriberId, int maxMessagesPerPartition) {
        long[] subscriberCursors = cursors.get(subscriberId);
        if (subscriberCursors == null) throw new IllegalStateException("unknown subscriber: " + subscriberId);
        List<Message> out = new ArrayList<>();
        for (CursorPartition partition : partitions) {
            synchronized (partition) {
                List<Message> messages = partition.readFrom(subscriberCursors[partition.getId()], maxMessagesPerPartition);
                if (!messages.isEmpty()) {
                    subscriberCursors[partition.getId()] = messages.get(messages.size() - 1).getOffset() + 1;
                    out.addAll(messages);
                }
            }
        }
        return out;
    }

    /** Unconsumed message count for one subscriber on one partition. */
    public long lag(String subscriberId, int partitionId) {
        long[] subscriberCursors = cursors.get(subscriberId);
        if (subscriberCursors == null) throw new IllegalStateException("unknown subscriber: " + subscriberId);
        return partitions.get(partitionId).getNextOffset() - subscriberCursors[partitionId];
    }

    public long rejectedCount(int partitionId) {
        return partitions.get(partitionId).getRejectedCount();
    }

    public long baseOffset(int partitionId) {
        return partitions.get(partitionId).getBaseOffset();
    }
}
