import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;

/**
 * Tests for the v3-production replicated partition: min-ISR enforcement,
 * the acks=all high watermark, and leader failover within the ISR.
 */
public class ReplicatedLogV3Test {

    private static ReplicatedPartition partition() {
        return new ReplicatedPartition(0, 1, Arrays.asList(2, 3));
    }

    @Test
    public void appendBelowMinInsyncReplicasThrows() throws Exception {
        ReplicatedPartition p = partition();
        // ISR is {1,2,3}: fine at min 3.
        assertEquals(0, p.append("ok", "1", 3));
        p.failNode(3);
        Exception e = assertThrows(Exception.class, () -> p.append("no", "1", 3));
        assertEquals("NotEnoughReplicas", e.getMessage());
        // The failed append wrote nothing.
        assertEquals(1, p.log.size());
    }

    @Test
    public void highWatermarkAdvancesOnlyWithAcksAll() throws Exception {
        ReplicatedPartition p = partition();
        p.append("a", "1", 1);
        assertEquals(0, p.highWatermark, "acks=1 should not advance the high watermark");
        p.append("b", "all", 1);
        assertEquals(1, p.highWatermark, "acks=all should advance the high watermark");
        p.append("c", "0", 1);
        assertEquals(1, p.highWatermark, "acks=0 should not advance the high watermark");
    }

    @Test
    public void leaderFailoverElectsFromRemainingIsr() throws Exception {
        ReplicatedPartition p = partition();
        p.failNode(1); // leader fails
        assertNotNull(p.leaderId); // a new leader should be elected
        assertTrue(p.isr.contains(p.leaderId)); // new leader must come from the ISR
        assertFalse(p.isr.contains(1)); // failed node should leave the ISR
        // Partition still accepts writes at min 2.
        assertEquals(0, p.append("after-failover", "all", 2));
    }

    @Test
    public void failingAllNodesLeavesNoLeader() {
        ReplicatedPartition p = partition();
        p.failNode(2);
        p.failNode(3);
        p.failNode(1);
        assertNull(p.leaderId); // empty ISR should leave no leader
        assertTrue(p.isr.isEmpty());
        // Failing a node that is not in the ISR is a no-op.
        ReplicatedPartition q = partition();
        q.failNode(99);
        assertEquals(Integer.valueOf(1), q.leaderId);
        assertEquals(3, q.isr.size());
    }

    @Test
    public void singleNodePartitionToleratesNoFailure() throws Exception {
        ReplicatedPartition solo = new ReplicatedPartition(0, 1, Collections.<Integer>emptyList());
        assertEquals(0, solo.append("x", "all", 1));
        solo.failNode(1);
        Exception e = assertThrows(Exception.class, () -> solo.append("y", "all", 1));
        assertEquals("NotEnoughReplicas", e.getMessage());
    }
}
