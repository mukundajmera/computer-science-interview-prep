import dcache.v1.CacheNode;
import dcache.v1.ConsistentHashRouter;
import dcache.v1.InMemoryCacheCluster;
import dcache.v2.PartitionedCacheService;
import dcache.v3.DistributedCacheClusterService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * v1 tests exercise the real classes: CacheNode (LRU + TTL),
 * ConsistentHashRouter (MD5 ring), and InMemoryCacheCluster (replica
 * writes, replica read fallback, delete propagation). The v2/v3 sections
 * still use the pre-existing dummies; those versions get real cores in
 * their own tasks (AT-99).
 */
public class DistributedCacheTest {

    // --- v1: real CacheNode -------------------------------------------------
    @Test
    void setGetDeleteRoundTrip() {
        CacheNode node = new CacheNode(10);
        node.set("foo", "bar", 60);
        assertEquals(Optional.of("bar"), node.get("foo"));
        assertTrue(node.delete("foo"));
        assertEquals(Optional.empty(), node.get("foo"));
        assertFalse(node.delete("foo"));
    }

    @Test
    void lruEvictsLeastRecentlyUsed() {
        CacheNode node = new CacheNode(2);
        node.set("a", "1", 0);
        node.set("b", "2", 0);
        assertEquals(Optional.of("1"), node.get("a"));  // touch a -> b is eldest
        node.set("c", "3", 0);
        assertEquals(Optional.empty(), node.get("b"));
        assertEquals(Optional.of("1"), node.get("a"));
        assertEquals(Optional.of("3"), node.get("c"));
    }

    @Test
    void ttlExpiresEntries() {
        AtomicLong now = new AtomicLong(1_000_000L);
        CacheNode node = new CacheNode(10, now::get);
        node.set("k", "v", 10);
        assertEquals(Optional.of("v"), node.get("k"));
        now.addAndGet(10_001L);
        assertEquals(Optional.empty(), node.get("k"));
        assertEquals(0, node.size());
    }

    @Test
    void nonPositiveTtlNeverExpires() {
        AtomicLong now = new AtomicLong(1_000_000L);
        CacheNode node = new CacheNode(10, now::get);
        node.set("k", "v", 0);
        now.addAndGet(1_000_000_000_000L);
        assertEquals(Optional.of("v"), node.get("k"));
    }

    // --- v1: real ConsistentHashRouter --------------------------------------
    @Test
    void routingIsStableAndReplicasAreDistinct() {
        ConsistentHashRouter router = new ConsistentHashRouter(64);
        for (String node : new String[]{"n1", "n2", "n3"}) {
            router.addNode(node);
        }
        String first = router.route("user:42");
        assertEquals(first, router.route("user:42"));
        List<String> replicas = router.routeWithReplicas("user:42", 3);
        assertEquals(3, replicas.size());
        assertEquals(first, replicas.get(0));
        assertEquals(3, new HashSet<>(replicas).size());  // distinct physical nodes
    }

    @Test
    void removingANodeOnlyRemapsItsKeys() {
        ConsistentHashRouter router = new ConsistentHashRouter(64);
        for (String node : new String[]{"n1", "n2", "n3"}) {
            router.addNode(node);
        }
        Map<String, String> before = new HashMap<>();
        for (int i = 0; i < 200; i++) {
            before.put("key-" + i, router.route("key-" + i));
        }
        String removed = router.route("key-0");
        router.removeNode(removed);
        boolean anyMoved = false;
        for (Map.Entry<String, String> entry : before.entrySet()) {
            String now = router.route(entry.getKey());
            if (!now.equals(entry.getValue())) {
                anyMoved = true;
                // Only keys that mapped to the removed node may move.
                assertEquals(removed, entry.getValue());
            }
        }
        assertTrue(anyMoved);
        assertFalse(router.routeWithReplicas("key-0", 3).contains(removed));
    }

    // --- v1: real InMemoryCacheCluster --------------------------------------
    private InMemoryCacheCluster makeCluster() {
        return new InMemoryCacheCluster(Arrays.asList("n1", "n2", "n3"), 2, 100, 64);
    }

    @Test
    void writesReachPrimaryAndReplica() {
        InMemoryCacheCluster cluster = makeCluster();
        cluster.set("k", "v", 60);
        List<String> nodes = cluster.nodesFor("k");
        assertEquals(2, nodes.size());
        for (String nodeId : nodes) {
            assertEquals(Optional.of("v"), cluster.node(nodeId).get("k"));
        }
    }

    @Test
    void readFallsBackToReplica() {
        InMemoryCacheCluster cluster = makeCluster();
        cluster.set("k", "v", 60);
        String primary = cluster.nodesFor("k").get(0);
        cluster.node(primary).delete("k");  // simulate a missed/failed primary copy
        assertEquals(Optional.of("v"), cluster.get("k"));  // served by the replica
    }

    @Test
    void deletePropagatesToReplicas() {
        InMemoryCacheCluster cluster = makeCluster();
        cluster.set("k", "v", 60);
        assertTrue(cluster.delete("k"));
        for (String nodeId : cluster.nodesFor("k")) {
            assertEquals(Optional.empty(), cluster.node(nodeId).get("k"));
        }
        assertEquals(Optional.empty(), cluster.get("k"));
        assertFalse(cluster.delete("k"));
    }

    // --- v2/v3 sections: still the pre-existing dummies (real cores are later tasks)
    static class DummyPartitionedCache implements PartitionedCacheService {
        public final List<String> replicatedKeys = new ArrayList<>();
        public boolean rebalanced = false;

        @Override
        public String resolveNodeForKey(String key) {
            return "node-" + key.length();
        }

        @Override
        public void replicateWrite(String key, String value, long ttlSeconds) {
            replicatedKeys.add(key);
        }

        @Override
        public void rebalanceRange(String tokenRange, String targetNodeId) {
            rebalanced = true;
        }
    }

    static class DummyClusterService implements DistributedCacheClusterService {
        public final List<String> failedNodes = new ArrayList<>();
        public final List<String> promotedRanges = new ArrayList<>();
        public final List<String> mitigatedKeys = new ArrayList<>();

        @Override
        public void handleNodeFailure(String nodeId) {
            failedNodes.add(nodeId);
        }

        @Override
        public void promoteReplica(String keyRange) {
            promotedRanges.add(keyRange);
        }

        @Override
        public void mitigateHotKey(String key) {
            mitigatedKeys.add(key);
        }
    }

    @Test
    void testV2ScaledCache() {
        DummyPartitionedCache pcache = new DummyPartitionedCache();
        assertEquals("node-4", pcache.resolveNodeForKey("key1"));

        pcache.replicateWrite("key2", "val2", 120);
        assertEquals(1, pcache.replicatedKeys.size());
        assertEquals("key2", pcache.replicatedKeys.get(0));

        pcache.rebalanceRange("0-100", "node-2");
        assertTrue(pcache.rebalanced);
    }

    @Test
    void testV3DistributedCluster() {
        DummyClusterService cluster = new DummyClusterService();

        cluster.handleNodeFailure("node-fail");
        assertTrue(cluster.failedNodes.contains("node-fail"));

        cluster.promoteReplica("100-200");
        assertTrue(cluster.promotedRanges.contains("100-200"));

        cluster.mitigateHotKey("hot_key_1");
        assertTrue(cluster.mitigatedKeys.contains("hot_key_1"));
    }
}
