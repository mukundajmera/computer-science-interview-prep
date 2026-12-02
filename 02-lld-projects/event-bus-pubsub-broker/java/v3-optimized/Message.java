import java.util.Objects;

/**
 * Immutable event record stored in a {@link Partition} and delivered to consumers.
 *
 * <p>Immutability ensures messages can be safely shared across multiple consumer groups
 * and concurrent publisher threads without defensive copying.
 *
 * <p>Time Complexity: O(1) for construction and all accessors.
 * Space Complexity: O(1) excluding payload and key string sizes.
 */
public final class Message {

    private final String id;
    private final String topicName;
    private final String payload;
    private final String key;
    private final long timestampMillis;
    private final int partitionId;
    private final long offset;

    /**
     * Creates an immutable message assigned to a specific partition and offset.
     *
     * @param id unique message identifier
     * @param topicName destination topic name
     * @param payload non-null message body
     * @param key optional routing key (nullable for round-robin partitioning)
     * @param timestampMillis creation timestamp in epoch milliseconds from the broker clock
     * @param partitionId zero-based partition index
     * @param offset zero-based monotonic offset within the partition
     */
    public Message(
            String id,
            String topicName,
            String payload,
            String key,
            long timestampMillis,
            int partitionId,
            long offset) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Message id must not be null or blank");
        }
        if (topicName == null || topicName.isBlank()) {
            throw new IllegalArgumentException("Topic name must not be null or blank");
        }
        if (payload == null) {
            throw new IllegalArgumentException("Payload must not be null");
        }
        if (partitionId < 0) {
            throw new IllegalArgumentException("Partition id must be non-negative");
        }
        if (offset < 0) {
            throw new IllegalArgumentException("Offset must be non-negative");
        }
        this.id = id;
        this.topicName = topicName;
        this.payload = payload;
        this.key = key;
        this.timestampMillis = timestampMillis;
        this.partitionId = partitionId;
        this.offset = offset;
    }

    public String getId() {
        return id;
    }

    public String getTopicName() {
        return topicName;
    }

    public String getPayload() {
        return payload;
    }

    public String getKey() {
        return key;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }

    public int getPartitionId() {
        return partitionId;
    }

    public long getOffset() {
        return offset;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Message)) {
            return false;
        }
        Message that = (Message) other;
        return timestampMillis == that.timestampMillis
                && partitionId == that.partitionId
                && offset == that.offset
                && id.equals(that.id)
                && topicName.equals(that.topicName)
                && payload.equals(that.payload)
                && Objects.equals(key, that.key);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, topicName, payload, key, timestampMillis, partitionId, offset);
    }

    @Override
    public String toString() {
        return "Message{"
                + "id='" + id + '\''
                + ", topic='" + topicName + '\''
                + ", partition=" + partitionId
                + ", offset=" + offset
                + ", key=" + (key == null ? "null" : "'" + key + "'")
                + ", payload='" + payload + '\''
                + ", ts=" + timestampMillis
                + '}';
    }
}
