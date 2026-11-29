import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A topic whose partitions enforce {@link BoundedPartition} capacity (v2,
 * FOLLOW-UPS.md #1).
 *
 * <p>publish() never throws on a full partition: it returns a
 * {@link PublishResult} with {@code accepted == false} and a human-readable
 * reason, so producers can react (slow down, retry later, or shed load).
 * Mirrors v1 Topic's API. Cross-language: same semantics as the Python
 * v2-extended BoundedTopic.
 */
public final class BoundedTopic {

    /** Outcome of a bounded publish: accepted carries the Message, rejected a reason. */
    public static final class PublishResult {
        private final boolean accepted;
        private final Message message;
        private final String reason;

        private PublishResult(boolean accepted, Message message, String reason) {
            this.accepted = accepted;
            this.message = message;
            this.reason = reason;
        }

        public boolean isAccepted() { return accepted; }
        public Message getMessage() { return message; }
        public String getReason() { return reason; }
    }

    private final String name;
    private final PartitionStrategy partitionStrategy;
    private final List<BoundedPartition> partitions;

    public BoundedTopic(String name, int partitionCount,
                        PartitionStrategy partitionStrategy, int maxPartitionSize) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Topic name must not be empty or blank");
        }
        if (partitionCount < 1) {
            throw new IllegalArgumentException("partitionCount must be at least 1");
        }
        if (partitionStrategy == null) {
            throw new IllegalArgumentException("partitionStrategy must not be null");
        }
        this.name = name;
        this.partitionStrategy = partitionStrategy;
        List<BoundedPartition> built = new ArrayList<>();
        for (int i = 0; i < partitionCount; i++) {
            built.add(new BoundedPartition(new Partition(i), maxPartitionSize));
        }
        this.partitions = Collections.unmodifiableList(built);
    }

    public String getName() {
        return name;
    }

    public int getPartitionCount() {
        return partitions.size();
    }

    public List<BoundedPartition> getPartitions() {
        return partitions;
    }

    public BoundedPartition getPartition(int partitionId) {
        return partitions.get(partitionId);
    }

    /** Routes via the strategy and appends, rejecting when full. */
    public PublishResult publish(String messageId, String payload, String key,
                                 long timestampMillis) {
        int partitionId = partitionStrategy.selectPartition(key, partitions.size());
        BoundedPartition partition = partitions.get(partitionId);
        Message message = partition.append(messageId, name, payload, key, timestampMillis);
        if (message == null) {
            return new PublishResult(false, null,
                    "partition " + partitionId + " full (max " + partition.getMaxSize()
                            + " messages)");
        }
        return new PublishResult(true, message, null);
    }
}
