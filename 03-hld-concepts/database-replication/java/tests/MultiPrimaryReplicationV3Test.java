package tests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import v3_production.MultiPrimaryReplication;

/**
 * Tests for the v3-production MultiPrimaryReplication, driven through the
 * public API (the node internals are package-private). Convergence checks
 * poll with a deadline instead of sleeping fixed durations.
 */
public class MultiPrimaryReplicationV3Test {

    private MultiPrimaryReplication db;

    @AfterEach
    public void tearDown() {
        if (db != null) {
            db.shutdown();
        }
    }

    @Test
    public void writeAndReadInvalidNodeIndexThrow() {
        db = new MultiPrimaryReplication(2, 0);
        assertThrows(IllegalArgumentException.class, () -> db.write(-1, "k", "v"));
        assertThrows(IllegalArgumentException.class, () -> db.write(2, "k", "v"));
        assertThrows(IllegalArgumentException.class, () -> db.read(-1, "k"));
        assertThrows(IllegalArgumentException.class, () -> db.read(2, "k"));
    }

    @Test
    public void readUnwrittenKeyReturnsNull() {
        db = new MultiPrimaryReplication(2, 0);
        assertNull(db.read(0, "never-written"));
    }

    @Test
    public void lastWriteWinsAcrossPrimaries() throws Exception {
        db = new MultiPrimaryReplication(2, 20);
        db.write(0, "k", "older");
        Thread.sleep(50);
        db.write(1, "k", "newer");

        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if ("newer".equals(db.read(0, "k")) && "newer".equals(db.read(1, "k"))) {
                break;
            }
            Thread.sleep(50);
        }
        assertEquals("newer", db.read(0, "k"), "node 0 should converge to the later write");
        assertEquals("newer", db.read(1, "k"), "node 1 should hold the later write");
    }

    @Test
    public void crossOriginConflictIsCounted() throws Exception {
        db = new MultiPrimaryReplication(2, 20);
        db.write(0, "k", "from-0");
        Thread.sleep(50);
        db.write(1, "k", "from-1");

        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (db.getConflictCount() >= 1) {
                break;
            }
            Thread.sleep(50);
        }
        assertTrue(db.getConflictCount() >= 1,
                "conflicting writes from different primaries should be counted");
    }
}
