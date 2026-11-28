import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Coordinates a set of competing {@link Consumer} instances subscribed to a topic.
 *
 * <p>Each message in a partition is delivered to exactly one consumer in the group using
 * round-robin selection, while per-partition offsets ensure ordered delivery and backlog
 * catch-up without replaying already-delivered messages.
 *
 * <p>Lock ordering invariant: {@link ConsumerGroup} acquires its own monitor before calling
 * {@link Partition#readFrom(long)}, whereas {@link Partition#append} never calls into
 * {@link ConsumerGroup}. This strict hierarchy prevents deadlocks under concurrent publishing.
 *
 * <p>Time Complexity: O(1) per consumer add; O(C) for removal where C is group size;
 * O(K) for {@link #deliverPending(Partition)} where K is the number of unread messages.
 * Space Complexity: O(C + P) where P is the number of tracked partitions.
 */
public class ConsumerGroup {

    private final String groupId;
    private final List<Consumer> consumers;
    private final Map<Integer, Long> nextOffsetByPartition;
    private long roundRobinCursor;

    /**
     * Creates an empty consumer group.
     *
     * @param groupId non-blank group identifier
     */
    public ConsumerGroup(String groupId) {
        if (groupId == null || groupId.isBlank()) {
            throw new IllegalArgumentException("Group id must not be null or blank");
        }
        this.groupId = groupId;
        this.consumers = new ArrayList<>();
        this.nextOffsetByPartition = new HashMap<>();
        this.roundRobinCursor = 0L;
    }

    public String getGroupId() {
        return groupId;
    }

    /**
     * Registers a consumer in this group if not already present.
     *
     * @param consumer consumer instance to add
     * @throws IllegalArgumentException if consumer or its id is null/blank
     */
    public synchronized void addConsumer(Consumer consumer) {
        if (consumer == null || consumer.getId() == null || consumer.getId().isBlank()) {
            throw new IllegalArgumentException("Consumer and consumer id must not be null or blank");
        }
        for (Consumer existing : consumers) {
            if (existing.getId().equals(consumer.getId())) {
                return;
            }
        }
        consumers.add(consumer);
    }

    /**
     * Removes the consumer with the specified id from this group.
     *
     * @param consumerId identifier of the consumer to remove
     * @return {@code true} if a matching consumer was removed, {@code false} otherwise
     */
    public synchronized boolean removeConsumer(String consumerId) {
        if (consumerId == null) {
            return false;
        }
        return consumers.removeIf(c -> c.getId().equals(consumerId));
    }

    public synchronized List<Consumer> getConsumers() {
        return Collections.unmodifiableList(new ArrayList<>(consumers));
    }

    public synchronized boolean isEmpty() {
        return consumers.isEmpty();
    }

    /**
     * Returns the next unread offset for the given partition (0 if never consumed).
     *
     * @param partitionId zero-based partition index
     * @return next offset to deliver
     */
    public synchronized long getNextOffset(int partitionId) {
        return nextOffsetByPartition.getOrDefault(partitionId, 0L);
    }

    /**
     * Delivers all unread messages from {@code partition} to active consumers in this group,
     * advancing the group's offset monotonically and isolating consumer exceptions.
     *
     * @param partition source partition log
     * @return number of messages dispatched in this call
     */
    public synchronized int deliverPending(Partition partition) {
        if (consumers.isEmpty()) {
            return 0;
        }
        int partitionId = partition.getId();
        long nextOffset = nextOffsetByPartition.getOrDefault(partitionId, 0L);
        List<Message> pending = partition.readFrom(nextOffset);
        int delivered = 0;

        for (Message message : pending) {
            if (consumers.isEmpty()) {
                break;
            }
            int index = (int) Math.floorMod(roundRobinCursor, consumers.size());
            Consumer target = consumers.get(index);
            roundRobinCursor++;
            nextOffsetByPartition.put(partitionId, message.getOffset() + 1);
            delivered++;
            try {
                target.consume(message);
            } catch (Exception ignored) {
                // Fault isolation: a failing consumer must not break delivery to other groups.
            }
        }
        return delivered;
    }
}
