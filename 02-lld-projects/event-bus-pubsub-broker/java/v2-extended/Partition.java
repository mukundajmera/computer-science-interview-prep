import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe append-only message log for a single topic partition.
 *
 * <p>Each appended message receives a strictly monotonic, zero-based offset equal to its
 * log index. Retaining messages in memory allows late-joining or temporarily disconnected
 * consumer groups to catch up from their last delivered offset.
 *
 * <p>Time Complexity: O(1) amortized for {@link #append}, O(K) for {@link #readFrom(long)}
 * where K is the number of unread messages returned.
 * Space Complexity: O(N) where N is the number of retained messages in this partition.
 */
public class Partition {

    private final int id;
    private final List<Message> log;
    private final ReentrantReadWriteLock lock;

    /**
     * Creates an empty partition with the given zero-based identifier.
     *
     * @param id zero-based partition index
     */
    public Partition(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("Partition id must be non-negative");
        }
        this.id = id;
        this.log = new ArrayList<>();
        this.lock = new ReentrantReadWriteLock();
    }

    public int getId() {
        return id;
    }

    /**
     * Atomically assigns the next monotonic offset and appends a new message to the log.
     *
     * @param messageId unique message identifier
     * @param topicName owning topic name
     * @param payload non-null message payload
     * @param key optional routing key
     * @param timestampMillis timestamp in epoch milliseconds
     * @return the persisted immutable {@link Message} with its assigned partition and offset
     */
    public Message append(
            String messageId,
            String topicName,
            String payload,
            String key,
            long timestampMillis) {
        lock.writeLock().lock();
        try {
            long offset = log.size();
            Message message = new Message(
                    messageId, topicName, payload, key, timestampMillis, id, offset);
            log.add(message);
            return message;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Returns an immutable snapshot of all messages with {@code offset >= startOffset}.
     *
     * @param startOffset zero-based starting offset (inclusive)
     * @return ordered list of retained messages from {@code startOffset} onward
     */
    public List<Message> readFrom(long startOffset) {
        if (startOffset < 0) {
            throw new IllegalArgumentException("Start offset must be non-negative");
        }
        lock.readLock().lock();
        try {
            if (startOffset >= log.size()) {
                return Collections.emptyList();
            }
            return Collections.unmodifiableList(
                    new ArrayList<>(log.subList((int) startOffset, log.size())));
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Returns the total number of messages appended to this partition.
     *
     * @return current log size (also the next offset to be assigned)
     */
    public int size() {
        lock.readLock().lock();
        try {
            return log.size();
        } finally {
            lock.readLock().unlock();
        }
    }
}
