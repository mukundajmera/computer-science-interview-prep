/**
 * Subscriber callback interface for receiving messages from a {@link Broker}.
 *
 * <p>Implementations should handle messages without blocking the publisher thread in v1;
 * asynchronous worker dispatch is deferred to v2.
 */
public interface Consumer {

    /**
     * Returns a unique identifier for this consumer instance.
     *
     * @return non-blank consumer identifier
     */
    String getId();

    /**
     * Processes a single message delivered by the broker.
     *
     * @param message immutable message delivered from a topic partition
     */
    void consume(Message message);
}
