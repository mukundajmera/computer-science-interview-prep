import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;

/**
 * Tests for the v3-production replicated partition: min-ISR enforcement,
 * the acks=all high watermark, and leader failover within the ISR.
 * Note: this unit elects the first entry of a HashSet iterator (arbitrary
 * order), not a highest-offset replica, and exposes no read path; the tests
 * pin only what the code actually does.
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
    public void failingFollowerKeepsLeader() {
        // Failing a follower must not trigger an election; this guards the
        // leaderId == nodeId check inside failNode.
        ReplicatedPartition p = partition(); // leader 1, followers [2,3]
        p.failNode(2);
        assertEquals(Integer.valueOf(1), p.leaderId,
                "failing follower 2 should leave leader 1 alone");
        assertFalse(p.isr.contains(2));
        // Same pin with a leader that is not the smallest ISR member: an
        // unguarded electLeader() would switch to the HashSet iterator's
        // first entry (1), which is exactly the drop-the-guard mutant.
        ReplicatedPartition q = new ReplicatedPartition(0, 3, Arrays.asList(1, 2));
        q.failNode(1);
        assertEquals(Integer.valueOf(3), q.leaderId,
                "failing follower 1 should leave leader 3 alone");
    }

    @Test
    public void highWatermarkAdvancesOnlyWithAcksAll() throws Exception {
        // Pinned as current behavior: highWatermark here is a counter of
        // acks=all appends, not a log position (it can drift from log.size()
        // once acks!=all appends are interleaved). Real Kafka advances the HW
        // to a log offset only after ISR replication; this unit's model does
        // not (finding F468).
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
