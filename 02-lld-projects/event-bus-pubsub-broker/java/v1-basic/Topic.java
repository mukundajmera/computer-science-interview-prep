import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Logical message channel split into one or more ordered {@link Partition} logs.
 *
 * <p>Uses a pluggable {@link PartitionStrategy} to map each published message to a target
 * partition while preserving per-partition ordering.
 *
 * <p>Time Complexity: O(P) to initialize P partitions; O(1) partition lookup by index.
 * Space Complexity: O(P + M) where M is the total number of retained messages across partitions.
 */
public class Topic {

    private final String name;
    private final List<Partition> partitions;
    private final PartitionStrategy partitionStrategy;

    /**
     * Creates a topic with the given partition count and partitioning strategy.
     *
     * @param name non-blank topic name
     * @param partitionCount number of partitions (must be {@code >= 1})
     * @param partitionStrategy strategy for choosing the target partition
     */
    public Topic(String name, int partitionCount, PartitionStrategy partitionStrategy) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Topic name must not be null or blank");
        }
        if (partitionCount < 1) {
            throw new IllegalArgumentException("Partition count must be at least 1");
        }
        if (partitionStrategy == null) {
            throw new IllegalArgumentException("Partition strategy must not be null");
        }
        this.name = name;
        this.partitionStrategy = partitionStrategy;
        List<Partition> created = new ArrayList<>(partitionCount);
        for (int i = 0; i < partitionCount; i++) {
            created.add(new Partition(i));
        }
        this.partitions = Collections.unmodifiableList(created);
    }

    public String getName() {
        return name;
    }

    public int getPartitionCount() {
        return partitions.size();
    }

    public PartitionStrategy getPartitionStrategy() {
        return partitionStrategy;
    }

    public List<Partition> getPartitions() {
        return partitions;
    }

    public Partition getPartition(int partitionId) {
        return partitions.get(partitionId);
    }

    /**
     * Selects a partition using the configured strategy and appends a new message to it.
     *
     * @param messageId unique message identifier
     * @param payload non-null message payload
     * @param key optional routing key
     * @param timestampMillis timestamp in epoch milliseconds
     * @return the persisted {@link Message} with assigned partition and offset
     */
    public Message publish(String messageId, String payload, String key, long timestampMillis) {
        int partitionId = partitionStrategy.selectPartition(key, partitions.size());
        return partitions.get(partitionId)
                .append(messageId, name, payload, key, timestampMillis);
    }
}
