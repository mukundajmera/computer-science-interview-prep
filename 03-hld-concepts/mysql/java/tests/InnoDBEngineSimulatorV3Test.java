import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

class InnoDBEngineSimulatorV3Test {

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

    @Test
    void testRowAndPoolDefaults() {
        InnoDBEngineSimulator.Row row = new InnoDBEngineSimulator.Row(7, data("a", 1));
        assertEquals(0, row.transactionId);
        assertFalse(row.deleted);
        assertEquals(10, new InnoDBEngineSimulator.BufferPool(10).capacity);
        assertEquals(100, simulator.bufferPool.capacity);
    }

    @Test
    void testTransactionIdsCountUpFromOne() {
        assertEquals(1, simulator.startTransaction());
        assertEquals(2, simulator.startTransaction());
    }

    @Test
    void testBufferPoolGetCountsAsAUse() {
        InnoDBEngineSimulator.BufferPool pool = new InnoDBEngineSimulator.BufferPool(2);
        pool.put(1, new InnoDBEngineSimulator.Row(1, data()), false);
        pool.put(2, new InnoDBEngineSimulator.Row(2, data()), false);
        pool.get(1); // 1 is now the most recently used
        pool.put(3, new InnoDBEngineSimulator.Row(3, data()), false);
        assertTrue(pool.pages.containsKey(1) && pool.pages.containsKey(3));
        assertFalse(pool.pages.containsKey(2));
        assertNull(pool.get(99));
    }

    @Test
    void testBufferPoolRewritingAKeyCountsAsAUse() {
        InnoDBEngineSimulator.BufferPool pool = new InnoDBEngineSimulator.BufferPool(2);
        pool.put(1, new InnoDBEngineSimulator.Row(1, data()), false);
        pool.put(2, new InnoDBEngineSimulator.Row(2, data()), false);
        pool.put(1, new InnoDBEngineSimulator.Row(1, data("v", 9)), true);
        pool.put(3, new InnoDBEngineSimulator.Row(3, data()), false);
        assertFalse(pool.pages.containsKey(2));
        assertTrue(pool.pages.containsKey(1));
    }

    @Test
    void testEvictedPagesLeaveTheDirtySet() {
        InnoDBEngineSimulator.BufferPool pool = new InnoDBEngineSimulator.BufferPool(2);
        pool.put(1, new InnoDBEngineSimulator.Row(1, data()), true);
        pool.put(2, new InnoDBEngineSimulator.Row(2, data()), true);
        pool.put(3, new InnoDBEngineSimulator.Row(3, data()), true); // evicts 1
        assertFalse(pool.dirtyPages.contains(1));
    }

    @Test
    void testWriteReturnsTrueAndLogsRedo() {
        int tx = simulator.startTransaction();
        assertTrue(simulator.write(tx, 1, data("val", 1)));
        assertEquals(1, simulator.redoLog.logEntries.size());
        Map<String, Object> entry = simulator.redoLog.logEntries.get(0);
        assertEquals(tx, entry.get("tx_id"));
        assertEquals("WRITE", entry.get("operation"));
        assertEquals(1, entry.get("primary_key"));
        assertEquals(data("val", 1), entry.get("data"));
        assertTrue(entry.containsKey("timestamp"));
    }

    @Test
    void testReadsFallBackToDiskAndCacheThePage() {
        committed(1, data("val", 100));
        simulator.flushDirtyPages();
        simulator.bufferPool = new InnoDBEngineSimulator.BufferPool(1);
        committed(2, data("val", 2)); // fills the pool, evicting 1
        assertFalse(simulator.bufferPool.pages.containsKey(1));
        int reader = simulator.startTransaction("READ COMMITTED");
        assertEquals(data("val", 100), simulator.read(reader, 1));
        assertTrue(simulator.bufferPool.pages.containsKey(1)); // read pulls it back from disk
    }

    @Test
    void testUncommittedInsertIsInvisibleToBothLevels() {
        int writer = simulator.startTransaction();
        simulator.write(writer, 9, data("val", 1));
        int rc = simulator.startTransaction("READ COMMITTED");
        int rr = simulator.startTransaction("REPEATABLE READ");
        assertNull(simulator.read(rc, 9));
        assertNull(simulator.read(rr, 9));
    }

    @Test
    void testRrReaderSeesItsOwnCommittedVersionUnderAnUncommittedWriter() {
        int readerTx = simulator.startTransaction();
        simulator.write(readerTx, 1, data("val", "mine"));
        simulator.commit(readerTx);
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", "theirs"));
        assertEquals(data("val", "mine"), simulator.read(readerTx, 1)); // boundary: old version tx == reader tx
    }

    @Test
    void testRrReaderSnapshotIgnoresAYoungerCommittedVersion() {
        committed(1, data("val", "v1"));
        int reader = simulator.startTransaction("REPEATABLE READ");
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", "v2"));
        simulator.write(writer, 1, data("val", "v3"));
        simulator.commit(writer);
        assertEquals(data("val", "v1"), simulator.read(reader, 1));
    }

    @Test
    void testRollbackReleasesLocksMarksInactiveAndLogs() {
        committed(1, data("val", 100));
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 200));
        simulator.rollback(tx);
        assertFalse(simulator.activeTransactions.contains(tx));
        assertEquals("ROLLBACK_RESTORE", simulator.redoLog.logEntries.get(simulator.redoLog.logEntries.size() - 1).get("operation"));
        int other = simulator.startTransaction();
        assertTrue(simulator.write(other, 1, data("val", 300))); // lock was released, no timeout
    }

    @Test
    void testATransactionRelocksItsOwnRow() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 1));
        assertTrue(simulator.write(tx, 1, data("val", 2))); // re-entrant, no deadlock
    }

    @Test
    void testLockConflictTimesOutWithADeadlockError() {
        int tx1 = simulator.startTransaction();
        simulator.write(tx1, 1, data("val", 1));
        int tx2 = simulator.startTransaction();
        long start = System.currentTimeMillis();
        Exception e = assertThrows(Exception.class, () -> simulator.write(tx2, 1, data("val", 2)));
        assertEquals("Deadlock detected or lock timeout", e.getMessage());
        assertTrue(System.currentTimeMillis() - start >= 900); // a real ~1s timeout, not an early failure
    }

    @Test
    void testWriteAfterDiskReadMissLogsUndo() {
        committed(1, data("val", 100));
        simulator.flushDirtyPages();
        simulator.bufferPool = new InnoDBEngineSimulator.BufferPool(1);
        committed(2, data("val", 2)); // evicts 1 from the pool
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", 200)); // old version comes from disk
        simulator.rollback(writer);
        int reader = simulator.startTransaction("READ COMMITTED");
        assertEquals(data("val", 100), simulator.read(reader, 1));
    }

    @Test
    void testEveryLockIsReleased() {
        final java.util.concurrent.atomic.AtomicInteger lockCount = new java.util.concurrent.atomic.AtomicInteger();
        final java.util.concurrent.atomic.AtomicInteger unlockCount = new java.util.concurrent.atomic.AtomicInteger();
        class CountingLock extends java.util.concurrent.locks.ReentrantLock {
            public void lock() { lockCount.incrementAndGet(); super.lock(); }
            public void unlock() { unlockCount.incrementAndGet(); super.unlock(); }
        }
        simulator.bufferPool.lock = new CountingLock();
        simulator.redoLog.lock = new CountingLock();
        simulator.undoLog.lock = new CountingLock();
        simulator.lockMutex = new CountingLock();
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 1));
        simulator.write(tx, 1, data("val", 2)); // second write records an undo entry
        simulator.read(tx, 1);
        simulator.commit(tx);
        simulator.flushDirtyPages();
        int tx2 = simulator.startTransaction();
        simulator.write(tx2, 1, data("val", 3));
        simulator.rollback(tx2); // reads back old versions from the undo log
        assertTrue(lockCount.get() > 0);
        assertEquals(lockCount.get(), unlockCount.get()); // every acquire is released
    }

    @Test
    void testWriteUndoPrefersTheBufferedVersionOverDisk() {
        committed(1, data("val", "disk"));
        simulator.flushDirtyPages();
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", "buffered"));
        simulator.write(writer, 1, data("val", "newest"));
        simulator.rollback(writer); // restores the latest undo entry first-to-last, so the buffered version wins (inherited v1 behavior)
        int reader = simulator.startTransaction("READ COMMITTED");
        assertEquals(data("val", "buffered"), simulator.read(reader, 1));
    }

    @Test
    void testReadCommittedTxReadsItsOwnUncommittedWrite() {
        int writer = simulator.startTransaction("READ COMMITTED");
        simulator.write(writer, 1, data("val", "mine"));
        assertEquals(data("val", "mine"), simulator.read(writer, 1));
        int other = simulator.startTransaction("READ COMMITTED");
        assertNull(simulator.read(other, 1)); // another RC tx must not see the uncommitted write
    }

    @Test
    void testRollbackMarksTheRestoredPageDirty() {
        committed(1, data("val", 0));
        simulator.flushDirtyPages();
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 9));
        simulator.flushDirtyPages(); // the uncommitted value reaches disk in this simulator
        simulator.rollback(tx);
        assertTrue(simulator.bufferPool.dirtyPages.contains(1)); // restored row must be dirty so a flush persists it
        simulator.flushDirtyPages();
        assertEquals(data("val", 0), simulator.diskStorage.get(1).data);
    }

    @Test
    void testReadMissLoadsThePageClean() {
        committed(1, data("val", 0));
        simulator.flushDirtyPages();
        simulator.bufferPool.pages.remove(1); // force a buffer miss
        int tx = simulator.startTransaction();
        assertEquals(data("val", 0), simulator.read(tx, 1));
        assertTrue(simulator.bufferPool.pages.containsKey(1));
        assertFalse(simulator.bufferPool.dirtyPages.contains(1)); // a read must not dirty the page
    }

    @Test
    void testStartTransactionRejectsNullIsolation() {
        assertThrows(NullPointerException.class, () -> simulator.startTransaction(null));
    }

    @Test
    void testInterruptedLockAcquireReturnsFalse() throws Exception {
        int holder = simulator.startTransaction();
        simulator.write(holder, 1, data("val", 1)); // holds the row lock
        int waiter = simulator.startTransaction();
        java.lang.reflect.Method acquire = InnoDBEngineSimulator.class.getDeclaredMethod("acquireLock", int.class, int.class, long.class);
        acquire.setAccessible(true);
        Thread.currentThread().interrupt();
        try {
            assertEquals(false, acquire.invoke(simulator, waiter, 1, 60000L)); // interrupted wait returns false at once
            assertTrue(Thread.currentThread().isInterrupted()); // the interrupt flag is restored for the caller
        } finally {
            Thread.interrupted(); // clear the interrupt flag for later tests
        }
    }

    @Test
    void testRCReadOfCommittedRowReturnsACopy() {
        committed(1, data("val", 0));
        int rc = simulator.startTransaction("READ COMMITTED");
        Map<String, Object> result = simulator.read(rc, 1);
        result.put("val", "mutated");
        assertEquals(data("val", 0), simulator.read(rc, 1));
    }

    @Test
    void testRCReadOfUndoVersionReturnsACopy() {
        committed(1, data("val", 0));
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", 1)); // uncommitted
        int rc = simulator.startTransaction("READ COMMITTED");
        Map<String, Object> result = simulator.read(rc, 1);
        assertEquals(data("val", 0), result);
        result.put("val", "mutated");
        assertEquals(data("val", 0), simulator.read(rc, 1));
    }

    @Test
    void testRRReadOfCommittedRowReturnsACopy() {
        committed(1, data("val", 0));
        int reader = simulator.startTransaction();
        Map<String, Object> result = simulator.read(reader, 1);
        result.put("val", "mutated");
        assertEquals(data("val", 0), simulator.read(reader, 1));
    }

    @Test
    void testRRReadOfUndoVersionReturnsACopy() {
        committed(1, data("val", 0));
        int reader = simulator.startTransaction();
        int writer = simulator.startTransaction();
        simulator.write(writer, 1, data("val", 1)); // younger, uncommitted
        Map<String, Object> result = simulator.read(reader, 1);
        assertEquals(data("val", 0), result);
        result.put("val", "mutated");
        assertEquals(data("val", 0), simulator.read(reader, 1));
    }

    @Test
    void testWriteCopiesTheCallersMap() {
        Map<String, Object> caller = data("val", 5);
        int tx = simulator.startTransaction();
        simulator.write(tx, 2, caller);
        caller.put("val", 999); // mutating the caller's map must not change stored state
        assertEquals(data("val", 5), simulator.read(tx, 2));
    }

    @Test
    void testCommitAppendsACommitRecord() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 1));
        simulator.commit(tx);
        Map<String, Object> entry = simulator.redoLog.logEntries.get(simulator.redoLog.logEntries.size() - 1);
        assertEquals("COMMIT", entry.get("operation"));
        assertEquals(tx, entry.get("tx_id"));
    }

    @Test
    void testRecoverReplaysCommittedWrites() {
        committed(1, data("val", 1)); // never flushed
        simulator.recover();
        assertEquals(data("val", 1), simulator.diskStorage.get(1).data);
        assertEquals(0, simulator.bufferPool.pages.size());
        assertEquals(0, simulator.bufferPool.dirtyPages.size());
    }

    @Test
    void testRecoverSkipsUncommittedWrites() {
        committed(1, data("val", 1));
        int tx = simulator.startTransaction();
        simulator.write(tx, 2, data("val", 2)); // no commit
        simulator.recover();
        assertTrue(simulator.diskStorage.containsKey(1));
        assertFalse(simulator.diskStorage.containsKey(2));
    }

    @Test
    void testRecoverSkipsRolledBackTransactions() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 3, data("val", 3));
        simulator.rollback(tx);
        simulator.recover();
        assertFalse(simulator.diskStorage.containsKey(3));
    }

    @Test
    void testRecoverReplaysInLogOrder() {
        committed(1, data("val", "first"));
        committed(1, data("val", "second"));
        simulator.recover();
        assertEquals(data("val", "second"), simulator.diskStorage.get(1).data);
    }

    @Test
    void testRecoverRestoresTheCommittingTransactionId() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 1));
        simulator.commit(tx);
        simulator.recover();
        assertEquals(tx, simulator.diskStorage.get(1).transactionId);
    }

    @Test
    void testRecoverDoesNotReplayARollbackRestoreOfCommittedData() {
        committed(1, data("val", 1));
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 9));
        simulator.rollback(tx); // logs ROLLBACK_RESTORE for the old value
        simulator.recover();
        assertEquals(data("val", 1), simulator.diskStorage.get(1).data);
    }

    @Test
    void testCommitAfterRollbackLogsNoCommitRecord() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 9));
        simulator.rollback(tx);
        simulator.commit(tx); // tx is no longer active
        for (Map<String, Object> e : simulator.redoLog.logEntries) {
            assertNotEquals("COMMIT", e.get("operation"));
        }
        simulator.recover();
        assertFalse(simulator.diskStorage.containsKey(1));
    }

    @Test
    void testDoubleCommitLogsOneCommitRecord() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 1));
        simulator.commit(tx);
        simulator.commit(tx);
        int commits = 0;
        for (Map<String, Object> e : simulator.redoLog.logEntries) {
            if ("COMMIT".equals(e.get("operation"))) {
                commits++;
            }
        }
        assertEquals(1, commits);
    }

    @Test
    void testRecoverIgnoresWritesLoggedAfterTheCommit() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", 1));
        simulator.commit(tx);
        simulator.write(tx, 2, data("val", 2)); // tx already finished
        simulator.recover();
        assertTrue(simulator.diskStorage.containsKey(1));
        assertFalse(simulator.diskStorage.containsKey(2));
    }

    @Test
    void testCommitRecordUsesTheSentinelKey() {
        int tx = simulator.startTransaction();
        simulator.commit(tx);
        Map<String, Object> entry = simulator.redoLog.logEntries.get(simulator.redoLog.logEntries.size() - 1);
        assertEquals("COMMIT", entry.get("operation"));
        assertEquals(-1, entry.get("primary_key"));
        assertEquals(new HashMap<String, Object>(), entry.get("data"));
    }

    @Test
    void testRecoverHandlesACommitWithNoWrites() {
        int tx = simulator.startTransaction();
        simulator.commit(tx); // a COMMIT record with no WRITE entries
        simulator.recover();
        assertTrue(simulator.diskStorage.isEmpty());
    }

    @Test
    void testCommitOfAnUnknownTransactionLogsNothing() {
        simulator.commit(999); // never started
        assertTrue(simulator.redoLog.logEntries.isEmpty());
    }

    @Test
    void testRecoverReplaysEveryWriteOfAMultiWriteTransactionInOrder() {
        int tx = simulator.startTransaction();
        simulator.write(tx, 1, data("val", "a"));
        simulator.write(tx, 2, data("val", "b"));
        simulator.write(tx, 1, data("val", "c"));
        simulator.commit(tx);
        simulator.recover();
        assertEquals(data("val", "c"), simulator.diskStorage.get(1).data);
        assertEquals(data("val", "b"), simulator.diskStorage.get(2).data);
    }
}
