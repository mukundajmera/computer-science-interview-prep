package tests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import v2_realistic.AsyncReplication;

/**
 * Tests for the v2-realistic AsyncReplication.
 *
 * Reads happen well inside the replication-delay window, so no test depends
 * on a race. Replica contents are placed directly via reflection where a
 * test needs to tell replicas apart.
 */
public class AsyncReplicationV2Test {

    private AsyncReplication db;

    @AfterEach
    public void tearDown() {
        if (db != null) {
            db.shutdown();
        }
    }

    @Test
    public void readEventualBeforeReplicationReturnsNull() {
        // Delay far longer than the read, so no replica can have the data.
        db = new AsyncReplication(2, 1500);
        db.write("k", "v");
        assertNull(db.readEventual("k"), "replica should be empty inside the delay window");
    }

    @Test
    public void readConsistentFallsBackToPrimaryBeforeReplication() {
        db = new AsyncReplication(2, 1500);
        db.write("k", "v");
        // No replica is caught up inside the delay window: primary fallback.
        assertEquals("v", db.readConsistent("k"), "consistent read should fall back to primary");
    }

    @Test
    public void readConsistentUnknownKeyUsesEventualPath() {
        db = new AsyncReplication(2, 1500);
        assertNull(db.readConsistent("never-written"),
                "unknown key should delegate to the eventual path and hit an empty replica");
    }

    @Test
    public void firstEventualReadUsesFirstReplica() throws Exception {
        // Pinned as current behavior: Java picks replicas[roundRobinIndex++],
        // so the first read hits replica-0. (Python v2 increments first and
        // hits replica-1; see findings log.)
        db = new AsyncReplication(2, 1500);
        putDirectly(0, "k", "from-replica-0");
        putDirectly(1, "k", "from-replica-1");

        assertEquals("from-replica-0", db.readEventual("k"));
        assertEquals("from-replica-1", db.readEventual("k"));
        assertEquals("from-replica-0", db.readEventual("k"));
    }

    @Test
    public void eventualReadSeesValueAfterReplication() throws Exception {
        db = new AsyncReplication(1, 50);
        db.write("k", "v");
        long deadline = System.currentTimeMillis() + 5000;
        String value = null;
        while (System.currentTimeMillis() < deadline) {
            value = db.readEventual("k");
            if (value != null) {
                break;
            }
            Thread.sleep(50);
        }
        assertEquals("v", value, "replica should hold the value after the delay");
    }

    @SuppressWarnings("unchecked")
    private void putDirectly(int replicaIndex, String key, String value) throws Exception {
        Field replicasField = AsyncReplication.class.getDeclaredField("replicas");
        replicasField.setAccessible(true);
        List<Object> replicas = (List<Object>) replicasField.get(db);

        Object replica = replicas.get(replicaIndex);
        Field dataField = replica.getClass().getDeclaredField("data");
        dataField.setAccessible(true);
        Map<String, Object> data = (Map<String, Object>) dataField.get(replica);

        Class<?> entryClass = Class.forName("v2_realistic.AsyncReplication$ReplicaDatabase$Entry");
        java.lang.reflect.Constructor<?> ctor = entryClass.getDeclaredConstructor(String.class, long.class);
        ctor.setAccessible(true);
        data.put(key, ctor.newInstance(value, System.currentTimeMillis()));
    }
}
