import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Connection manager with heartbeats: clients that stop answering pings are evicted.
 * Time is passed in by the caller (any long clock, for example seconds). A client is stale when
 * now - lastSeen >= timeout.
 */
public class HeartbeatConnectionManager {
    private final long timeout;
    private final Map<String, List<String>> rooms = new HashMap<>();
    private final Map<String, Long> lastSeen = new HashMap<>();

    public HeartbeatConnectionManager(long timeout) {
        if (timeout <= 0) {
            throw new IllegalArgumentException("timeout must be positive");
        }
        this.timeout = timeout;
    }

    public void connect(String room, String clientId, long now) {
        List<String> clients = rooms.computeIfAbsent(room, ignored -> new ArrayList<>());
        if (!clients.contains(clientId)) {
            clients.add(clientId);
        }
        lastSeen.put(clientId, now);
    }

    /** Record a pong. Returns false for a client that is not connected. */
    public boolean heartbeat(String clientId, long now) {
        Long seen = lastSeen.get(clientId);
        if (seen == null) {
            return false;
        }
        lastSeen.put(clientId, Math.max(seen, now));
        return true;
    }

    public void disconnect(String room, String clientId) {
        List<String> clients = rooms.get(room);
        if (clients != null && clients.contains(clientId)) {
            clients.remove(clientId);
            if (clients.isEmpty()) {
                rooms.remove(room);
            }
        }
        boolean stillInRoom = false;
        for (List<String> members : rooms.values()) {
            if (members.contains(clientId)) {
                stillInRoom = true;
            }
        }
        if (!stillInRoom) {
            lastSeen.remove(clientId);
        }
    }

    public List<String> broadcastTargets(String room) {
        return new ArrayList<>(rooms.getOrDefault(room, List.of()));
    }

    /** Remove every client idle for at least the timeout from all rooms. Returns their ids, sorted. */
    public List<String> evictStale(long now) {
        List<String> stale = new ArrayList<>();
        for (Map.Entry<String, Long> entry : lastSeen.entrySet()) {
            if (now - entry.getValue() >= timeout) {
                stale.add(entry.getKey());
            }
        }
        Collections.sort(stale);
        for (String clientId : stale) {
            for (String room : new ArrayList<>(rooms.keySet())) {
                disconnect(room, clientId);
            }
            lastSeen.remove(clientId);
        }
        return stale;
    }

    public int connectedCount() {
        return lastSeen.size();
    }
}
