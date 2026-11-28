/**
 * Thin client facade that publishes messages to a {@link Broker}.
 *
 * <p>Producers hold no references to consumers or consumer groups; all routing and
 * fan-out are mediated by the broker.
 *
 * <p>Time Complexity: O(1) overhead on top of {@link Broker#publish(String, String, String)}.
 * Space Complexity: O(1).
 */
public class Producer {

    private final String producerId;
    private final Broker broker;

    /**
     * Creates a producer bound to the given broker.
     *
     * @param producerId non-blank producer identifier
     * @param broker target event bus broker
     */
    public Producer(String producerId, Broker broker) {
        if (producerId == null || producerId.isBlank()) {
            throw new IllegalArgumentException("Producer id must not be null or blank");
        }
        if (broker == null) {
            throw new IllegalArgumentException("Broker must not be null");
        }
        this.producerId = producerId;
        this.broker = broker;
    }

    public String getProducerId() {
        return producerId;
    }

    /**
     * Publishes an unkeyed message (routed by the topic's null-key fallback strategy).
     *
     * @param topicName destination topic name
     * @param payload non-null message payload
     * @return persisted {@link Message}
     */
    public Message publish(String topicName, String payload) {
        return broker.publish(topicName, payload, null);
    }

    /**
     * Publishes a keyed message to guarantee deterministic partition placement and ordering.
     *
     * @param topicName destination topic name
     * @param payload non-null message payload
     * @param key optional routing key
     * @return persisted {@link Message}
     */
    public Message publish(String topicName, String payload, String key) {
        return broker.publish(topicName, payload, key);
    }
}
