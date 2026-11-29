import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * At-least-once group with bounded retries and dead-letter routing (v2,
 * spec item "retry and dead-letter topics").
 *
 * <p>Builds on {@link AcknowledgingConsumerGroup}: a failed message is
 * redelivered by the next poll() until it succeeds or exhausts maxAttempts,
 * and is then appended to a dead-letter partition (payload preserved,
 * original coordinates recorded) and acked so the group moves past the
 * poison message. If the dead-letter partition REJECTS the append (a
 * BoundedPartition at capacity), the message is neither acked nor
 * recorded: it stays pending and the batch stops, so a full DLQ blocks
 * the group instead of silently losing messages. Attempts are keyed by
 * message id and cleared on resolution.
 *
 * <p>Cross-language: identical attempt/DLQ/ack semantics as the Python
 * v2-extended RetryingConsumerGroup.
 */
public final class RetryingConsumerGroup {

    /** Record of a message routed to the dead-letter partition. */
    public static final class DeadLetter {
        private final String messageId;
        private final String originalTopic;
        private final int originalPartitionId;
        private final long originalOffset;
        private final int attempts;
        private final String lastError;

        private DeadLetter(String messageId, String originalTopic, int originalPartitionId,
                           long originalOffset, int attempts, String lastError) {
            this.messageId = messageId;
            this.originalTopic = originalTopic;
            this.originalPartitionId = originalPartitionId;
            this.originalOffset = originalOffset;
            this.attempts = attempts;
            this.lastError = lastError;
        }

        public String getMessageId() { return messageId; }
        public String getOriginalTopic() { return originalTopic; }
        public int getOriginalPartitionId() { return originalPartitionId; }
        public long getOriginalOffset() { return originalOffset; }
        public int getAttempts() { return attempts; }
        public String getLastError() { return lastError; }
    }

    private final AcknowledgingConsumerGroup group;
    private final int maxAttempts;
    private final Map<String, Integer> attempts = new HashMap<>();
    private final List<DeadLetter> deadLetters = new ArrayList<>();
    private final Object lock = new Object();

    public RetryingConsumerGroup(String groupId, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
        this.group = new AcknowledgingConsumerGroup(groupId);
        this.maxAttempts = maxAttempts;
    }

    public String getGroupId() {
        return group.getGroupId();
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public AcknowledgingConsumerGroup getGroup() {
        return group;
    }

    public void addConsumer(Consumer consumer) {
        group.addConsumer(consumer);
    }

    public List<Consumer> getConsumers() {
        return group.getConsumers();
    }

    public long committedOffset(int partitionId) {
        return group.committedOffset(partitionId);
    }

    /** All messages routed to the dead-letter partition so far. */
    public List<DeadLetter> getDeadLetters() {
        synchronized (lock) {
            return new ArrayList<>(deadLetters);
        }
    }

    /**
     * Dispatches up to maxMessages with retry/dead-letter handling; returns
     * how many were successfully consumed this call. Stops at the first
     * message that fails without exhausting its attempts (it will be
     * redelivered, and order is preserved); a message exhausting
     * maxAttempts is dead-lettered and skipped.
     */
    public int poll(Partition partition, Partition dlqPartition, int maxMessages) {
        if (dlqPartition == null) {
            throw new IllegalArgumentException("dlqPartition must not be null");
        }
        return pollInternal(partition, maxMessages,
                message -> dlqPartition.append(message.getId(),
                        message.getTopicName() + ".DLQ", message.getPayload(),
                        message.getKey(), message.getTimestampMillis()));
    }

    /**
     * Same with a BOUNDED dead-letter partition: a full DLQ stops the
     * batch without loss (the message is neither acked nor recorded).
     */
    public int poll(Partition partition, BoundedPartition dlqPartition, int maxMessages) {
        if (dlqPartition == null) {
            throw new IllegalArgumentException("dlqPartition must not be null");
        }
        return pollInternal(partition, maxMessages,
                message -> dlqPartition.append(message.getId(),
                        message.getTopicName() + ".DLQ", message.getPayload(),
                        message.getKey(), message.getTimestampMillis()));
    }

    private int pollInternal(Partition partition, int maxMessages, DlqSink dlqSink) {
        if (maxMessages < 1) {
            throw new IllegalArgumentException("maxMessages must be at least 1");
        }
        synchronized (lock) {
            List<Consumer> consumers = group.getConsumers();
            if (consumers.isEmpty()) {
                return 0;
            }
            long nextOffset = group.committedOffset(partition.getId());
            List<Message> pending = partition.readFrom(nextOffset);
            int delivered = 0;
            int cursor = 0;
            for (Message message : pending) {
                if (delivered >= maxMessages) {
                    break;
                }
                Consumer target = consumers.get(cursor % consumers.size());
                cursor++;
                group.noteDelivered(partition.getId(), message.getOffset());
                try {
                    target.consume(message);
                } catch (RuntimeException e) {
                    int count = attempts.getOrDefault(message.getId(), 0) + 1;
                    attempts.put(message.getId(), count);
                    if (count >= maxAttempts) {
                        if (!deadLetter(dlqSink, message, count, e)) {
                            // DLQ full (bounded partition rejected the
                            // append): NOT acked, NOT recorded - the
                            // message stays pending and the batch stops,
                            // so nothing is silently lost.
                            break;
                        }
                        group.ack(partition.getId(), message.getOffset());
                        attempts.remove(message.getId());
                        continue;
                    }
                    break;  // retry later; preserve order behind it
                }
                attempts.remove(message.getId());
                group.ack(partition.getId(), message.getOffset());
                delivered++;
            }
            return delivered;
        }
    }

    /** Appends one message to the dead-letter partition; null when full. */
    private interface DlqSink {
        Message append(Message message);
    }

    /**
     * Routes to the dead-letter partition (naming convention:
     * "<original topic>.DLQ"); false when the DLQ rejected the append
     * (a BoundedPartition at capacity), in which case nothing is
     * recorded.
     */
    private boolean deadLetter(DlqSink dlqSink, Message message,
                               int attemptsUsed, RuntimeException error) {
        Message appended = dlqSink.append(message);
        if (appended == null) {
            return false;
        }
        deadLetters.add(new DeadLetter(
                message.getId(),
                message.getTopicName(),
                message.getPartitionId(),
                message.getOffset(),
                attemptsUsed,
                error.getClass().getSimpleName() + ": " + error.getMessage()));
        return true;
    }
}
