package dcache.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class InMemoryCacheClusterTest {

    @Test
    public void testSetAndGetReplication() {
        List<String> nodeIds = Arrays.asList("node1", "node2", "node3");
        int replicationFactor = 2;
        InMemoryCacheCluster cluster = new InMemoryCacheCluster(nodeIds, replicationFactor, 100, 10);

        cluster.set("key1", "value1", 0);
        
        Optional<String> result = cluster.get("key1");
        Assertions.assertEquals(Optional.of("value1"), result, "Should retrieve the value set in the cluster");
        
        List<String> responsibleNodes = cluster.nodesFor("key1");
        Assertions.assertEquals(2, responsibleNodes.size());
        
        // Verify data exists on the primary node
        Assertions.assertEquals(Optional.of("value1"), cluster.node(responsibleNodes.get(0)).get("key1"));
    }

    @Test
    public void testInvalidReplicationFactorThrowsException() {
        List<String> nodeIds = Arrays.asList("node1", "node2");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new InMemoryCacheCluster(nodeIds, 3, 100, 10);
        }, "Should throw exception if replication factor exceeds node count");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new InMemoryCacheCluster(nodeIds, 0, 100, 10);
        }, "Should throw exception if replication factor is zero");
    }

    @Test
    public void testDeletePropagatesToReplicas() {
        List<String> nodeIds = Arrays.asList("node1", "node2", "node3");
        InMemoryCacheCluster cluster = new InMemoryCacheCluster(nodeIds, 3, 100, 10);
        
        cluster.set("keyA", "valA", 0);
        boolean deleted = cluster.delete("keyA");
        
        Assertions.assertTrue(deleted, "Delete should return true when key existed");
        Assertions.assertEquals(Optional.empty(), cluster.get("keyA"), "Key should be gone after deletion");
        
        List<String> nodes = cluster.nodesFor("keyA");
        for (String nodeId : nodes) {
            Assertions.assertEquals(0, cluster.node(nodeId).size(), "Node should be empty after deletion");
        }
    }
}
