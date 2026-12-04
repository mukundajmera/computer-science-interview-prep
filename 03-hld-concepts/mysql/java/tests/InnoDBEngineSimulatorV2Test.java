import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

class InnoDBEngineSimulatorV2Test {

    private InnoDBEngineSimulator simulator;

    @BeforeEach
    void setUp() {
        simulator = new InnoDBEngineSimulator();
    }

    private static Map<String, Object> data(Object... keyValues) {
        Map<String, Object> d = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            d.put((String) keyValues[i], keyValues[i + 1]);
        }
        return d;
    }

    private void committed(int primaryKey, Map<String, Object> value) {
        int tx = simulator.startTransaction();
        simulator.write(tx, primaryKey, value);
        simulator.commit(tx);
    }

    @Test
    void testBufferPoolAndFlush() {
        simulator.bufferPool = new InnoDBEngineSimulator.BufferPool(2);
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 1));
        simulator.write(tx, 2, data("val", 2));
        simulator.write(tx, 3, data("val", 3)); // evicts 1
        assertFalse(simulator.bufferPool.pages.containsKey(1));
        simulator.flushDirtyPages();
        assertEquals(0, simulator.bufferPool.dirtyPages.size());
        assertTrue(simulator.diskStorage.containsKey(2));
        assertTrue(simulator.diskStorage.containsKey(3));
    }

    @Test
    void testRepeatableReadKeepsItsSnapshot() {
        committed(1, data("val", 100));
        int tx = simulator.startTransaction(); // default level
        assertEquals(data("val", 100), simulator.read(tx, 1));
        committed(1, data("val", 200));
        assertEquals(data("val", 100), simulator.read(tx, 1));
    }

    @Test
    void testDefaultIsolationIsRepeatableRead() {
        int tx = simulator.startTransaction();
        assertEquals("REPEATABLE READ", simulator.transactionIsolation.get(tx));
    }

    @Test
    void testReadCommittedSeesNewCommittedValues() {
        committed(1, data("val", 100));
        int tx = simulator.startTransaction("READ COMMITTED");
        assertEquals(data("val", 100), simulator.read(tx, 1));
        committed(1, data("val", 200));
        assertEquals(data("val", 200), simulator.read(tx, 1)); // a fresh read sees the latest commit
    }

    @Test
    void testReadCommittedSeesAYoungerCommittedTransaction() {
        committed(1, data("val", 100));
        int reader = simulator.startTransaction("READ COMMITTED");
        int younger = simulator.startTransaction();
        simulator.write(younger, 1, data("val", 300));
        simulator.commit(younger);
        assertEquals(data("val", 300), simulator.read(reader, 1));
    }

    @Test
    void testReadCommittedSkipsUncommittedWrites() {
        committed(1, data("val", 100));
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", 200));
        int reader = simulator.startTransaction("READ COMMITTED");
        assertEquals(data("val", 100), simulator.read(reader, 1)); // falls back to the last committed version
        assertEquals(data("val", 200), simulator.read(writer, 1)); // a transaction always sees its own writes
    }

    @Test
    void testRepeatableReadAlsoSkipsUncommittedWrites() {
        committed(1, data("val", 100));
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", 200));
        int reader = simulator.startTransaction("REPEATABLE READ");
        assertEquals(data("val", 100), simulator.read(reader, 1));
    }

    @Test
    void testUnknownIsolationLevelIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> simulator.startTransaction("SNAPSHOT"));
        assertThrows(IllegalArgumentException.class, () -> simulator.startTransaction(""));
        assertTrue(simulator.activeTransactions.isEmpty()); // nothing was started
    }

    @Test
    void testReadOfAMissingKeyReturnsNullInBothLevels() {
        int rc = simulator.startTransaction("READ COMMITTED");
        int rr = simulator.startTransaction("REPEATABLE READ");
        assertNull(simulator.read(rc, 42));
        assertNull(simulator.read(rr, 42));
    }

    @Test
    void testRollbackRestoresThePreviousVersion() {
        committed(1, data("val", 100));
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 200));
        simulator.rollback(tx);
        int reader = simulator.startTransaction("READ COMMITTED");
        assertEquals(data("val", 100), simulator.read(reader, 1));
    }
}
