/**
 * Strategy interface for mapping an incoming message key to a target partition index.
 *
 * <p>Decouples topic routing policy from {@link Topic} and {@link Broker} so callers can
 * swap key-hash, round-robin, or custom partitioning schemes without modifying broker code.
 */
public interface PartitionStrategy {

    /**
     * Selects a zero-based partition index in {@code [0, partitionCount - 1]}.
     *
     * @param key optional routing key; may be {@code null}
     * @param partitionCount total number of partitions in the topic (must be {@code >= 1})
     * @return chosen partition index
     * @throws IllegalArgumentException if {@code partitionCount < 1}
     */
    int selectPartition(String key, int partitionCount);
}
