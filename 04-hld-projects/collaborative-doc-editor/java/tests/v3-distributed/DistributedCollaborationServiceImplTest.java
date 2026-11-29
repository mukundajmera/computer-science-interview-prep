package collab.v3;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Java port of the Python v3 test suite: same events, same expectations,
 * including the permutation convergence property.
 */
public class DistributedCollaborationServiceImplTest {

    private static StateVector sv(Object... kv) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) map.put((String) kv[i], (Integer) kv[i + 1]);
        return new StateVector(map);
    }

    @Test
    public void testRouteDocumentOwner() {
        DistributedCollaborationServiceImpl service = new DistributedCollaborationServiceImpl("node-0");
        String node1 = service.routeDocumentOwner("doc-1");
        assertEquals(node1, service.routeDocumentOwner("doc-1"));  // deterministic
        assertTrue(List.of("node-1", "node-2", "node-3", "node-default").contains(node1));
        // Matches Python exactly: int(md5(doc).hexdigest(), 16) % 4
        assertEquals(node1, pythonMd5Route("doc-1"));
    }

    /** Reference computation of the Python routing rule, via JDK md5. */
    private static String pythonMd5Route(String documentId) {
        List<String> nodes = List.of("node-1", "node-2", "node-3", "node-default");
        try {
            byte[] digest = java.security.MessageDigest.getInstance("MD5").digest(documentId.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return nodes.get(new java.math.BigInteger(hex.toString(), 16)
                    .mod(java.math.BigInteger.valueOf(4)).intValue());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void testReplicateOperationInsertThenDelete() {
        DistributedCollaborationServiceImpl service = new DistributedCollaborationServiceImpl("node-1");

        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 1, "INSERT null null 1 u1 A", "node-2", 1, sv("node-2", 0)));
        assertEquals("A", service.getDocumentContent("doc-1"));

        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 2, "DELETE 1 u1", "node-2", 2, sv("node-2", 1)));
        assertEquals("", service.getDocumentContent("doc-1"));
    }

    @Test
    public void testCausalBroadcastBuffering() {
        DistributedCollaborationServiceImpl service = new DistributedCollaborationServiceImpl("node-1");

        // Event 2 arrives before event 1 and must be buffered.
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 2, "DELETE 1 u1", "node-2", 2, sv("node-2", 1)));
        assertEquals("", service.getDocumentContent("doc-1"));

        // Event 1 unblocks event 2: A is inserted, then deleted.
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 1, "INSERT null null 1 u1 A", "node-2", 1, sv("node-2", 0)));
        assertEquals("", service.getDocumentContent("doc-1"));
    }

    @Test
    public void testOutOfOrderConcurrentInsertsDeliverWhenUnblocked() {
        DistributedCollaborationServiceImpl service = new DistributedCollaborationServiceImpl("node-1");
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 2, "INSERT 1 u1 2 u2 B", "node-2", 2, sv("node-2", 1)));
        assertEquals("", service.getDocumentContent("doc-1"));  // buffered
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 1, "INSERT null null 1 u1 A", "node-2", 1, sv("node-2", 0)));
        assertEquals("AB", service.getDocumentContent("doc-1"));  // both delivered in order
    }

    @Test
    public void testTombstoneCompaction() {
        DistributedCollaborationServiceImpl service = new DistributedCollaborationServiceImpl("node-1");
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 1, "INSERT null null 1 u1 A", "node-2", 1, sv("node-2", 0)));
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 2, "INSERT 1 u1 2 u2 B", "node-2", 2, sv("node-2", 1)));
        assertEquals("AB", service.getDocumentContent("doc-1"));
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 3, "DELETE 1 u1", "node-2", 3, sv("node-2", 2)));
        assertEquals("B", service.getDocumentContent("doc-1"));
        service.compactTombstones("doc-1");
        assertEquals("B", service.getDocumentContent("doc-1"));
    }

    @Test
    public void testRebuildSessionFromSnapshotResetsContent() {
        DistributedCollaborationServiceImpl service = new DistributedCollaborationServiceImpl("node-1");
        service.replicateOperation(new OperationReplicationEvent(
                "doc-1", 1, "INSERT null null 1 u1 A", "node-2", 1, sv("node-2", 0)));
        assertEquals("A", service.getDocumentContent("doc-1"));
        service.rebuildSessionFromSnapshot("doc-1");
        assertEquals("", service.getDocumentContent("doc-1"));
    }

    @Test
    public void testPermutationConvergenceCausal() {
        // Concurrent inserts after A from two nodes must converge regardless
        // of arrival order, as long as causal deps are respected per node.
        List<OperationReplicationEvent> ops = List.of(
                new OperationReplicationEvent("doc-1", 1, "INSERT null null 1 n1 A",
                        "node-1", 1, sv()),
                new OperationReplicationEvent("doc-1", 2, "INSERT 1 n1 2 n2 B",
                        "node-2", 1, sv("node-1", 1)),
                new OperationReplicationEvent("doc-1", 3, "INSERT 1 n1 3 n3 C",
                        "node-3", 1, sv("node-1", 1)));

        Set<String> results = new HashSet<>();
        for (List<OperationReplicationEvent> perm : permutations(ops)) {
            DistributedCollaborationServiceImpl service =
                    new DistributedCollaborationServiceImpl("test-node");
            for (OperationReplicationEvent op : perm) service.replicateOperation(op);
            results.add(service.getDocumentContent("doc-1"));
        }
        assertEquals(1, results.size());  // every arrival order converges
        assertEquals(Set.of("ACB"), results);  // higher-timestamp insert wins the slot after A
    }

    private static List<List<OperationReplicationEvent>> permutations(
            List<OperationReplicationEvent> items) {
        if (items.size() <= 1) return List.of(items);
        List<List<OperationReplicationEvent>> out = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            List<OperationReplicationEvent> rest = new ArrayList<>(items);
            OperationReplicationEvent first = rest.remove(i);
            for (List<OperationReplicationEvent> tail : permutations(rest)) {
                List<OperationReplicationEvent> perm = new ArrayList<>();
                perm.add(first);
                perm.addAll(tail);
                out.add(perm);
            }
        }
        return out;
    }
}
