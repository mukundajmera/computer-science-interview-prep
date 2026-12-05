import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** A tiny single-threaded ZooKeeper simulator: callbacks run inside the call that causes them. */
public class SimZk {
    private final Map<String, String> nodes = new HashMap<>(); // path -> owning session, or null if persistent
    private final Map<String, Integer> counters = new HashMap<>();
    private final Map<String, List<Runnable>> watches = new HashMap<>();

    public SimZk() {
        nodes.put("/", null);
    }

    public boolean has(String path) {
        return nodes.containsKey(path);
    }

    public String create(String path, String session, boolean sequential) {
        int cut = path.lastIndexOf('/');
        String parent = cut == 0 ? "/" : path.substring(0, cut);
        if (!nodes.containsKey(parent)) {
            throw new IllegalArgumentException("parent does not exist");
        }
        if (sequential) {
            int n = counters.getOrDefault(parent, 0);
            counters.put(parent, n + 1);
            path = String.format("%s%010d", path, n);
        }
        if (nodes.containsKey(path)) {
            throw new IllegalArgumentException("node already exists");
        }
        nodes.put(path, session);
        return path;
    }

    public String create(String path) {
        return create(path, null, false);
    }

    public List<String> children(String parent) {
        String prefix = parent.endsWith("/") ? parent : parent + "/";
        List<String> names = new ArrayList<>();
        for (String p : nodes.keySet()) {
            if (p.startsWith(prefix)) {
                String name = p.substring(prefix.length());
                if (!name.isEmpty() && name.indexOf('/') < 0) {
                    names.add(name);
                }
            }
        }
        names.sort(null);
        return names;
    }

    public boolean exists(String path, Runnable watch) {
        if (watch != null) {
            watches.computeIfAbsent(path, k -> new ArrayList<>()).add(watch);
        }
        return nodes.containsKey(path);
    }

    public void delete(String path) {
        if (nodes.containsKey(path)) {
            nodes.remove(path);
            List<Runnable> callbacks = watches.remove(path); // watches fire once
            if (callbacks != null) {
                for (Runnable callback : callbacks) {
                    callback.run();
                }
            }
        }
    }

    public void expire(String session) {
        List<String> owned = new ArrayList<>();
        for (Map.Entry<String, String> e : nodes.entrySet()) {
            if (session.equals(e.getValue())) {
                owned.add(e.getKey());
            }
        }
        owned.sort(null);
        for (String path : owned) {
            delete(path);
        }
    }

    /** Number of registered watch callbacks per path, for tests. */
    public Map<String, Integer> watchCounts() {
        Map<String, Integer> out = new TreeMap<>();
        for (Map.Entry<String, List<Runnable>> e : watches.entrySet()) {
            out.put(e.getKey(), e.getValue().size());
        }
        return out;
    }
}
