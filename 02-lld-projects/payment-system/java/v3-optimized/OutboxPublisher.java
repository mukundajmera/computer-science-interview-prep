import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Transactional outbox ensuring at-least-once event publication (v3-optimized).
 */
public class OutboxPublisher {
    public static final class OutboxEvent {
        public final String eventId;
        public final String topic;
        public final Object payload;
        public boolean published = false;

        OutboxEvent(String eventId, String topic, Object payload) {
            this.eventId = eventId;
            this.topic = topic;
            this.payload = payload;
        }
    }

    private final Map<String, OutboxEvent> events = new LinkedHashMap<>();

    public synchronized boolean enqueue(String eventId, String topic, Object payload) {
        if (events.containsKey(eventId)) {
            return false;
        }
        events.put(eventId, new OutboxEvent(eventId, topic, payload));
        return true;
    }

    public int publishPending(Consumer<OutboxEvent> handler) {
        List<OutboxEvent> pending = new ArrayList<>();
        synchronized (this) {
            for (OutboxEvent evt : events.values()) {
                if (!evt.published) {
                    pending.add(evt);
                }
            }
        }
        int count = 0;
        for (OutboxEvent evt : pending) {
            handler.accept(evt);
            synchronized (this) {
                evt.published = true;
            }
            count++;
        }
        return count;
    }

    public synchronized int pendingCount() {
        int count = 0;
        for (OutboxEvent evt : events.values()) {
            if (!evt.published) {
                count++;
            }
        }
        return count;
    }

    public synchronized int publishedCount() {
        int count = 0;
        for (OutboxEvent evt : events.values()) {
            if (evt.published) {
                count++;
            }
        }
        return count;
    }

    public String describe() {
        return "OutboxPublisher:pending=" + pendingCount() + ",published=" + publishedCount();
    }
}
