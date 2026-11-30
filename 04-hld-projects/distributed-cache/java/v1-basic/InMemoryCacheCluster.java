package dcache.v1;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory v1 cluster: consistent-hash routing over cache nodes.
 * Writes go to the primary and its R-1 ring successors synchronously
 * (v2 makes replication asynchronous); reads try the primary first and
 * fall back to the replicas in ring order (the replica read path).
 * Deletes propagate to every replica.
 */
public final class InMemoryCacheCluster implements CacheService {
    private final Map<String, CacheNode> nodes = new HashMap<>();
    private final ConsistentHashRouter router;
    private final int replicationFactor;

    public InMemoryCacheCluster(List<String> nodeIds, int replicationFactor,
                                int capacityPerNode, int vnodes) {
        if (nodeIds.isEmpty()) {
            throw new IllegalArgumentException("at least one node is required");
        }
        if (replicationFactor <= 0 || replicationFactor > nodeIds.size()) {
            throw new IllegalArgumentException(
                    "replication factor must be between 1 and the node count");
        }
        this.replicationFactor = replicationFactor;
        this.router = new ConsistentHashRouter(vnodes);
        for (String nodeId : nodeIds) {
            nodes.put(nodeId, new CacheNode(capacityPerNode));
            router.addNode(nodeId);
        }
    }

    private List<CacheNode> replicaNodes(String key) {
        List<CacheNode> result = new ArrayList<>();
        for (String nodeId : router.routeWithReplicas(key, replicationFactor)) {
            result.add(nodes.get(nodeId));
        }
        return result;
    }

    /** Node ids responsible for a key, primary first (test/introspection aid). */
    public List<String> nodesFor(String key) {
        return router.routeWithReplicas(key, replicationFactor);
    }

    /** Direct access to a physical node (used by tests to simulate failures). */
    public CacheNode node(String nodeId) {
        return nodes.get(nodeId);
    }

    @Override
    public void set(String key, String value, long ttlSeconds) {
        for (CacheNode node : replicaNodes(key)) {
            node.set(key, value, ttlSeconds);
        }
    }

    @Override
    public Optional<String> get(String key) {
        for (CacheNode node : replicaNodes(key)) {
            Optional<String> value = node.get(key);
            if (value.isPresent()) {
                return value;
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean delete(String key) {
        boolean removed = false;
        for (CacheNode node : replicaNodes(key)) {
            removed |= node.delete(key);
        }
        return removed;
    }
}
