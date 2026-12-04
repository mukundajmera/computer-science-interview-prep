import dcache.v3.DistributedCacheClusterService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Tests for the v3-distributed DistributedCacheClusterService contract. The
 * v3 track defines the interface, not a concrete cluster, so these tests pin
 * the contract through a recording fake.
 */
public class DistributedCacheClusterServiceV3Test {

    static class RecordingClusterService implements DistributedCacheClusterService {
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
    public void testHandleNodeFailureRecordsTheNode() {
        RecordingClusterService cluster = new RecordingClusterService();
        cluster.handleNodeFailure("node-fail");
        assertEquals(List.of("node-fail"), cluster.failedNodes);
    }

    @Test
    public void testPromoteReplicaRecordsTheRange() {
        RecordingClusterService cluster = new RecordingClusterService();
        cluster.promoteReplica("100-200");
        assertEquals(List.of("100-200"), cluster.promotedRanges);
    }

    @Test
    public void testMitigateHotKeyRecordsTheKey() {
        RecordingClusterService cluster = new RecordingClusterService();
        cluster.mitigateHotKey("hot_key_1");
        assertEquals(List.of("hot_key_1"), cluster.mitigatedKeys);
    }

    @Test
    public void testRecordingFakePassesArgumentsThrough() {
        // Documents call usage of the recording fake: arguments are stored
        // exactly as given (including empty strings).
        RecordingClusterService cluster = new RecordingClusterService();
        cluster.handleNodeFailure("");
        cluster.mitigateHotKey("");
        assertEquals(List.of(""), cluster.failedNodes);
        assertEquals(List.of(""), cluster.mitigatedKeys);
    }
}
