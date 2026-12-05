import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Connection manager with message replay, so a client that reconnects can resume.
 * Each room numbers its messages 1, 2, 3, ... and keeps the last historyLimit of them, even while the
 * room has no clients. connect(room, client, lastSeq) returns what the client missed. If the room already
 * dropped some of those messages, gap is true and the client must reload its state from elsewhere.
 */
public class ResumableConnectionManager {
    public static final class Message {
        public final long seq;
        public final String text;

        Message(long seq, String text) {
            this.seq = seq;
            this.text = text;
        }
    }

    public static final class Resume {
        public final List<Message> messages;
        public final boolean gap;

        Resume(List<Message> messages, boolean gap) {
            this.messages = messages;
            this.gap = gap;
        }
    }

    private final int historyLimit;
    private final Map<String, List<String>> rooms = new HashMap<>();
    private final Map<String, Deque<Message>> history = new HashMap<>();
    private final Map<String, Long> latest = new HashMap<>();

    public ResumableConnectionManager(int historyLimit) {
        if (historyLimit <= 0) {
            throw new IllegalArgumentException("history_limit must be positive");
        }
        this.historyLimit = historyLimit;
    }

    /** Store the message and return its sequence number. Delivery targets come from broadcastTargets. */
    public long publish(String room, String text) {
        long seq = latest.getOrDefault(room, 0L) + 1;
        latest.put(room, seq);
        Deque<Message> log = history.computeIfAbsent(room, ignored -> new ArrayDeque<>());
        log.addLast(new Message(seq, text));
        if (log.size() > historyLimit) {
            log.removeFirst();
        }
        return seq;
    }

    public Resume connect(String room, String clientId, long lastSeq) {
        long newest = latest.getOrDefault(room, 0L);
        if (lastSeq < 0 || lastSeq > newest) {
            throw new IllegalArgumentException("last_seq must be between 0 and the latest sequence of the room");
        }
        List<String> clients = rooms.computeIfAbsent(room, ignored -> new ArrayList<>());
        if (!clients.contains(clientId)) {
            clients.add(clientId);
        }
        Deque<Message> log = history.getOrDefault(room, new ArrayDeque<>());
        List<Message> missed = new ArrayList<>();
        for (Message m : log) {
            if (m.seq > lastSeq) {
                missed.add(m);
            }
        }
        long oldestKept = log.isEmpty() ? 1 : log.peekFirst().seq;
        boolean gap = lastSeq < newest && oldestKept > lastSeq + 1;
        return new Resume(missed, gap);
    }

    public Resume connect(String room, String clientId) {
        return connect(room, clientId, 0);
    }

    public void disconnect(String room, String clientId) {
        List<String> clients = rooms.get(room);
        if (clients != null) {
            clients.remove(clientId);
            if (clients.isEmpty()) {
                rooms.remove(room);
            }
        }
    }

    public List<String> broadcastTargets(String room) {
        return new ArrayList<>(rooms.getOrDefault(room, List.of()));
    }
}
