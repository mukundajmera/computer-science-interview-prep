package dcache.v1;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * MD5 consistent-hash ring with virtual nodes, per the project DESIGN.md
 * reference implementation (standard library only).
 */
public final class ConsistentHashRouter {
    private final SortedMap<Integer, String> ring = new TreeMap<>();
    private final int vnodes;

    public ConsistentHashRouter(int vnodes) {
        if (vnodes <= 0) {
            throw new IllegalArgumentException("vnodes must be positive");
        }
        this.vnodes = vnodes;
    }

    private static int hash(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return ((hash[3] & 0xFF) << 24) | ((hash[2] & 0xFF) << 16)
                    | ((hash[1] & 0xFF) << 8) | (hash[0] & 0xFF);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 unavailable", e);
        }
    }

    public void addNode(String node) {
        for (int i = 0; i < vnodes; i++) {
            ring.put(hash(node + "#" + i), node);
        }
    }

    public void removeNode(String node) {
        ring.values().removeIf(node::equals);
    }

    /** Primary node for a key, or null when the ring is empty. */
    public String route(String key) {
        List<String> nodes = routeWithReplicas(key, 1);
        return nodes.isEmpty() ? null : nodes.get(0);
    }

    /**
     * Primary first, then the next distinct physical nodes walking the ring
     * clockwise (the replica read path), capped at replicationFactor.
     */
    public List<String> routeWithReplicas(String key, int replicationFactor) {
        List<String> nodes = new ArrayList<>();
        if (ring.isEmpty() || replicationFactor <= 0) {
            return nodes;
        }
        int hashKey = hash(key);
        SortedMap<Integer, String> tail = ring.tailMap(hashKey);
        List<Map.Entry<Integer, String>> ordered = new ArrayList<>(tail.entrySet());
        ordered.addAll(ring.headMap(hashKey).entrySet());
        for (Map.Entry<Integer, String> point : ordered) {
            if (!nodes.contains(point.getValue())) {
                nodes.add(point.getValue());
                if (nodes.size() == replicationFactor) {
                    break;
                }
            }
        }
        return nodes;
    }

    public int ringSize() {
        return ring.size();
    }
}
