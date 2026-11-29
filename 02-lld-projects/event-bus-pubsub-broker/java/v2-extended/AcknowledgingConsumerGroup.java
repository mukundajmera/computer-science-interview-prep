import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Competing-consumers group with explicit offset acknowledgement (v2,
 * FOLLOW-UPS.md #2).
 *
 * <p>v1's ConsumerGroup advances a partition's offset BEFORE the consumer
 * callback runs, so a crash or exception right after delivery loses the
 * message for the group. This group delivers WITHOUT advancing: the committed
 * offset moves only when {@link #ack} confirms an offset, and un-acked
 * messages are redelivered by the next {@link #poll} (at-least-once).
 *
 * <p>Cross-language: identical poll/ack/redelivery semantics as the Python
 * v2-extended AcknowledgingConsumerGroup.
 */
public class AcknowledgingConsumerGroup {

    private final String groupId;
    private final List<Consumer> consumers = new ArrayList<>();
    private long roundRobinCursor = 0;
    private final Map<Integer, Long> committed = new HashMap<>();
    private final Map<Integer, Long> deliveredHw = new HashMap<>();
    // Java monitors are reentrant, so a consumer callback may ack() or
    // committedOffset() inline during poll() without deadlocking (the
    // Python twin uses an RLock for the same reason).
    private final Object lock = new Object();

    public AcknowledgingConsumerGroup(String groupId) {
        if (groupId == null || groupId.isBlank()) {
            throw new IllegalArgumentException("groupId must not be empty or blank");
        }
        this.groupId = groupId;
    }

    public String getGroupId() {
        return groupId;
    }

    public void addConsumer(Consumer consumer) {
        if (consumer == null) {
            throw new IllegalArgumentException("consumer must not be null");
        }
        synchronized (lock) {
            consumers.add(consumer);
        }
    }

    public List<Consumer> getConsumers() {
        synchronized (lock) {
            return new ArrayList<>(consumers);
        }
    }

    /** Next un-acked offset for partitionId (0 if nothing acked). */
    public long committedOffset(int partitionId) {
        synchronized (lock) {
            return committed.getOrDefault(partitionId, 0L);
        }
    }

    /** Highest offset actually handed to a consumer (-1 if none). */
    public long deliveredHighWater(int partitionId) {
        synchronized (lock) {
            return deliveredHw.getOrDefault(partitionId, -1L);
        }
    }

    /**
     * Advances the delivered high-water mark. Called by poll() for every
     * dispatched message and by wrappers (e.g. the retrying group) that
     * dispatch through their own loop.
     */
    public void noteDelivered(int partitionId, long offset) {
        synchronized (lock) {
            long current = deliveredHw.getOrDefault(partitionId, -1L);
            if (offset > current) {
                deliveredHw.put(partitionId, offset);
            }
        }
    }

    /**
     * Dispatches up to maxMessages unread messages; returns how many.
     * Stops at the first consumer exception so per-partition order is
     * preserved; the failed message and everything after it stay un-acked
     * and redeliver on the next poll.
     */
    public int poll(Partition partition, int maxMessages) {
        if (maxMessages < 1) {
            throw new IllegalArgumentException("maxMessages must be at least 1");
        }
        synchronized (lock) {
            if (consumers.isEmpty()) {
                return 0;
            }
            long nextOffset = committed.getOrDefault(partition.getId(), 0L);
            List<Message> pending = partition.readFrom(nextOffset);
            int dispatched = 0;
            for (Message message : pending) {
                if (dispatched >= maxMessages) {
                    break;
                }
                Consumer target = consumers.get((int) (roundRobinCursor % consumers.size()));
                roundRobinCursor++;
                noteDelivered(partition.getId(), message.getOffset());
                try {
                    target.consume(message);
                } catch (RuntimeException e) {
                    break;
                }
                dispatched++;
            }
            return dispatched;
        }
    }

    /**
     * Commits that every message up to and including offset is done.
     * Throws IllegalArgumentException for an offset the group never
     * delivered (round-1 review fix): a stale or buggy ack must not
     * silently skip unseen messages, which would break at-least-once.
     */
    public void ack(int partitionId, long offset) {
        if (partitionId < 0) {
            throw new IllegalArgumentException("partitionId must be non-negative");
        }
        if (offset < 0) {
            throw new IllegalArgumentException("offset must be non-negative");
        }
        synchronized (lock) {
            if (offset > deliveredHw.getOrDefault(partitionId, -1L)) {
                throw new IllegalArgumentException(
                        "offset " + offset + " was never delivered to group " + groupId);
            }
            long current = committed.getOrDefault(partitionId, 0L);
            if (offset + 1 > current) {
                committed.put(partitionId, offset + 1);
            }
        }
    }
}
