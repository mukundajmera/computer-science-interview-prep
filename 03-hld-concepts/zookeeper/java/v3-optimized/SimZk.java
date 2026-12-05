import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A tiny single-threaded ZooKeeper simulator: callbacks run inside the call that causes them. */
public class SimZk {
    private static final class Node {
        final String data;
        final int version;
        final String session;

        Node(String data, int version, String session) {
            this.data = data;
            this.version = version;
            this.session = session;
        }
    }

    /** Data and version of a node. */
    public static final class Stat {
        public final String data;
        public final int version;

        Stat(String data, int version) {
            this.data = data;
            this.version = version;
        }
    }

    private final Map<String, Node> nodes = new HashMap<>();
    private final Map<String, List<Runnable>> watches = new HashMap<>();

    public void create(String path, String data, String session) {
        if (nodes.containsKey(path)) {
            throw new IllegalArgumentException("node already exists");
        }
        nodes.put(path, new Node(data, 0, session));
        fire(path);
    }

    public void create(String path, String data) {
        create(path, data, null);
    }

    /** Returns null when the node is missing. The watch, if any, is registered either way. */
    public Stat get(String path, Runnable watch) {
        if (watch != null) {
            watches.computeIfAbsent(path, k -> new ArrayList<>()).add(watch);
        }
        Node n = nodes.get(path);
        return n == null ? null : new Stat(n.data, n.version);
    }

    public int set(String path, String data) {
        Node n = nodes.get(path);
        if (n == null) {
            throw new IllegalArgumentException("node does not exist");
        }
        nodes.put(path, new Node(data, n.version + 1, n.session));
        fire(path);
        return n.version + 1;
    }

    public void delete(String path) {
        if (nodes.containsKey(path)) {
            nodes.remove(path);
            fire(path);
        }
    }

    public void expire(String session) {
        List<String> owned = new ArrayList<>();
        for (Map.Entry<String, Node> e : nodes.entrySet()) {
            if (session.equals(e.getValue().session)) {
                owned.add(e.getKey());
            }
        }
        owned.sort(null);
        for (String path : owned) {
            delete(path);
        }
    }

    private void fire(String path) {
        List<Runnable> callbacks = watches.remove(path); // watches fire once
        if (callbacks != null) {
            for (Runnable callback : callbacks) {
                callback.run();
            }
        }
    }
}
