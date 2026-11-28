import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Central in-memory Pub-Sub Broker mediating {@link Producer}s, {@link Topic}s, and
 * {@link ConsumerGroup}s.
 *
 * <p>In v1-basic, {@link #publish(String, String, String)} appends to the target partition
 * and dispatches synchronously on the caller's thread so behavior is deterministic and
 * straightforward to test without sleeps. Asynchronous worker-pool dispatch is deferred to v2.
 *
 * <p>Supports both constructor injection (recommended for isolated tests with a fixed
 * {@link Clock}) and a resettable default singleton via {@link #getInstance()} and
 * {@link #resetInstance()}.
 *
 * <p>Time Complexity: O(1) topic create/lookup; O(T log T) for {@link #listTopics()};
 * O(G) per publish where G is the number of subscribed consumer groups on the topic.
 * Space Complexity: O(T * P + M + G * C) across topics, partitions, retained messages, and consumers.
 */
public class Broker {

    private static final String SOLO_GROUP_PREFIX = "__solo__:";
    private static volatile Broker instance;

    private final Clock clock;
    private final ConcurrentHashMap<String, Topic> topics;
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, ConsumerGroup>> groupsByTopic;
    private final AtomicLong messageSequence;

    /**
     * Creates a broker backed by the system UTC clock.
     */
    public Broker() {
        this(Clock.systemUTC());
    }

    /**
     * Creates a broker with an injectable {@link Clock} for deterministic timestamps.
     *
     * @param clock time source used to stamp published messages
     */
    public Broker(Clock clock) {
        if (clock == null) {
            throw new IllegalArgumentException("Clock must not be null");
        }
        this.clock = clock;
        this.topics = new ConcurrentHashMap<>();
        this.groupsByTopic = new ConcurrentHashMap<>();
        this.messageSequence = new AtomicLong(0);
    }

    /**
     * Returns the process-wide default broker singleton.
     *
     * @return singleton {@link Broker} instance
     */
    public static Broker getInstance() {
        Broker current = instance;
        if (current == null) {
            synchronized (Broker.class) {
                current = instance;
                if (current == null) {
                    current = new Broker();
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Clears the default singleton instance so tests start from clean state.
     */
    public static synchronized void resetInstance() {
        instance = null;
    }

    /**
     * Creates a topic using the default {@link KeyHashPartitionStrategy} (CRC-32 with
     * round-robin fallback for null keys).
     *
     * @param topicName unique non-blank topic name
     * @param partitionCount number of partitions ({@code >= 1})
     * @return newly created {@link Topic}
     */
    public Topic createTopic(String topicName, int partitionCount) {
        return createTopic(topicName, partitionCount, new KeyHashPartitionStrategy());
    }

    /**
     * Creates a topic with a custom {@link PartitionStrategy}.
     *
     * @param topicName unique non-blank topic name
     * @param partitionCount number of partitions ({@code >= 1})
     * @param strategy partitioning strategy
     * @return newly created {@link Topic}
     * @throws IllegalArgumentException if arguments are invalid or the topic already exists
     */
    public Topic createTopic(String topicName, int partitionCount, PartitionStrategy strategy) {
        Topic topic = new Topic(topicName, partitionCount, strategy);
        if (topics.putIfAbsent(topicName, topic) != null) {
            throw new IllegalArgumentException("Topic already exists: " + topicName);
        }
        groupsByTopic.putIfAbsent(topicName, new ConcurrentHashMap<>());
        return topic;
    }

    /**
     * Returns a sorted, unmodifiable list of all active topic names.
     *
     * @return sorted topic names
     */
    public List<String> listTopics() {
        List<String> names = new ArrayList<>(topics.keySet());
        Collections.sort(names);
        return Collections.unmodifiableList(names);
    }

    /**
     * Deletes a topic and detaches all consumer groups subscribed to it.
     *
     * @param topicName name of the topic to delete
     * @return {@code true} if the topic existed and was removed, {@code false} otherwise
     */
    public boolean deleteTopic(String topicName) {
        if (topicName == null) {
            return false;
        }
        Topic removed = topics.remove(topicName);
        groupsByTopic.remove(topicName);
        return removed != null;
    }

    /**
     * Looks up an existing topic by name.
     *
     * @param topicName topic name
     * @return matching {@link Topic}
     * @throws IllegalArgumentException if the topic does not exist
     */
    public Topic getTopic(String topicName) {
        Topic topic = topicName == null ? null : topics.get(topicName);
        if (topic == null) {
            throw new IllegalArgumentException("Topic does not exist: " + topicName);
        }
        return topic;
    }

    /**
     * Publishes an unkeyed message to the specified topic.
     *
     * @param topicName destination topic name
     * @param payload non-null message payload
     * @return persisted {@link Message}
     */
    public Message publish(String topicName, String payload) {
        return publish(topicName, payload, null);
    }

    /**
     * Appends a message to the selected partition and synchronously dispatches pending
     * messages from that partition to every subscribed consumer group.
     *
     * @param topicName destination topic name
     * @param payload non-null message payload
     * @param key optional routing key
     * @return persisted {@link Message}
     * @throws IllegalArgumentException if the topic does not exist or payload is null
     */
    public Message publish(String topicName, String payload, String key) {
        Topic topic = getTopic(topicName);
        String messageId = "msg-" + messageSequence.incrementAndGet();
        long timestampMillis = clock.millis();
        Message message = topic.publish(messageId, payload, key, timestampMillis);

        ConcurrentHashMap<String, ConsumerGroup> topicGroups = groupsByTopic.get(topicName);
        if (topicGroups != null) {
            Partition partition = topic.getPartition(message.getPartitionId());
            for (ConsumerGroup group : topicGroups.values()) {
                group.deliverPending(partition);
            }
        }
        return message;
    }

    /**
     * Subscribes a standalone consumer in its own dedicated consumer group (broadcast semantics).
     *
     * @param topicName topic to subscribe to
     * @param consumer consumer instance
     */
    public void subscribe(String topicName, Consumer consumer) {
        if (consumer == null || consumer.getId() == null || consumer.getId().isBlank()) {
            throw new IllegalArgumentException("Consumer and consumer id must not be null or blank");
        }
        subscribe(topicName, SOLO_GROUP_PREFIX + consumer.getId(), consumer);
    }

    /**
     * Subscribes a consumer to a topic as a member of {@code groupId} and immediately
     * delivers any retained backlog unread by that group.
     *
     * @param topicName topic to subscribe to
     * @param groupId consumer group identifier
     * @param consumer consumer instance
     * @throws IllegalArgumentException if topic does not exist or arguments are invalid
     */
    public void subscribe(String topicName, String groupId, Consumer consumer) {
        Topic topic = getTopic(topicName);
        ConcurrentHashMap<String, ConsumerGroup> topicGroups = groupsByTopic.get(topicName);
        if (topicGroups == null) {
            throw new IllegalArgumentException("Topic does not exist: " + topicName);
        }
        ConsumerGroup group = topicGroups.computeIfAbsent(groupId, ConsumerGroup::new);
        group.addConsumer(consumer);

        for (Partition partition : topic.getPartitions()) {
            group.deliverPending(partition);
        }
    }

    /**
     * Unsubscribes a standalone consumer from its dedicated solo group on {@code topicName}.
     *
     * @param topicName topic name
     * @param consumer consumer to remove
     * @return {@code true} if removed, {@code false} otherwise
     */
    public boolean unsubscribe(String topicName, Consumer consumer) {
        if (consumer == null || consumer.getId() == null) {
            return false;
        }
        return unsubscribe(topicName, SOLO_GROUP_PREFIX + consumer.getId(), consumer.getId());
    }

    /**
     * Unsubscribes a consumer from a specific consumer group on {@code topicName}.
     *
     * @param topicName topic name
     * @param groupId consumer group identifier
     * @param consumerId consumer identifier
     * @return {@code true} if removed, {@code false} otherwise
     */
    public boolean unsubscribe(String topicName, String groupId, String consumerId) {
        if (topicName == null || groupId == null || consumerId == null) {
            return false;
        }
        ConcurrentHashMap<String, ConsumerGroup> topicGroups = groupsByTopic.get(topicName);
        if (topicGroups == null) {
            return false;
        }
        ConsumerGroup group = topicGroups.get(groupId);
        if (group == null) {
            return false;
        }
        return group.removeConsumer(consumerId);
    }
}
