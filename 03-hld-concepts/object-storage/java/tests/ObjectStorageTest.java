import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Mirrors python/test_object_storage.py: corruption detection, replica
 * repair, XOR parity recovery. The Python v3 test inspects the internal
 * node map directly; the Java nodes field is private, so physical repair
 * is proven behaviorally instead (see testV3ParityRecovery).
 */
public class ObjectStorageTest {

    @Test
    public void testV1ChecksumRot() {
        V1ChecksummedStore store = new V1ChecksummedStore();
        store.put("doc.txt", "Hello World".getBytes());
        assertArrayEquals("Hello World".getBytes(), store.get("doc.txt"));

        store.corruptDataForTesting("doc.txt");  // simulate bit rot
        RuntimeException ex = assertThrows(RuntimeException.class, () -> store.get("doc.txt"));
        assertTrue(ex.getMessage().contains("Bit rot detected"));
    }

    @Test
    public void testV2ReplicationSurvivesFailure() {
        V2ChunkedReplicatedStore store = new V2ChunkedReplicatedStore(4, 3);
        byte[] data = "Large Data Payload For Testing".getBytes();
        store.put("video.mp4", data);
        assertArrayEquals(data, store.get("video.mp4"));

        // Wipe node 0 and node 1 (replication factor 3 should survive 2 failures)
        store.simulateNodeFailure(0);
        store.simulateNodeFailure(1);
        assertArrayEquals(data, store.get("video.mp4"));
    }

    @Test
    public void testV3ParityRecovery() {
        V3XorParityStore store = new V3XorParityStore(4);
        byte[] data = "ErasureCodingIsMagic!!".getBytes();  // 22 bytes
        store.put("backup.tar", data);
        assertArrayEquals(data, store.get("backup.tar"));

        // A healthy object has nothing to repair.
        assertFalse(store.scrubAndRepair("backup.tar"));

        // Simulate node 1 failure (a data node): degraded read reconstructs via XOR
        store.simulateNodeFailure(1);
        assertArrayEquals(data, store.get("backup.tar"));

        // Scrub and repair rebuilds node 1's chunk
        assertTrue(store.scrubAndRepair("backup.tar"));

        // Behavioral proof of physical repair (Python checks nodes[1] directly;
        // it is private in Java): with the parity node gone, losing node 1 again
        // would make the object unrecoverable UNLESS node 1 was truly repaired -
        // but failing parity alone must leave a clean normal read.
        store.simulateNodeFailure(4);  // the parity node
        assertArrayEquals(data, store.get("backup.tar"));

        // Scrubbing now repairs the missing parity chunk (proves scrub covers
        // the parity node too, as in the Python version).
        assertTrue(store.scrubAndRepair("backup.tar"));
    }
}
