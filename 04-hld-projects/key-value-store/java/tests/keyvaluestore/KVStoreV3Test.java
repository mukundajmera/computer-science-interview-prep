package keyvaluestore;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class KVStoreV3Test {
    @Test
    public void vectorClockIncrement() {
        VectorClock vc = new VectorClock();
        vc.increment("n1");
        assertEquals(Integer.valueOf(1), vc.clock.get("n1"));
    }

    @Test
    public void vectorClockMerge() {
        VectorClock vc1 = new VectorClock(); vc1.increment("n1");
        VectorClock vc2 = new VectorClock(); vc2.increment("n2"); vc2.increment("n2");
        vc1.merge(vc2);
        assertEquals(Integer.valueOf(1), vc1.clock.get("n1"));
        assertEquals(Integer.valueOf(2), vc1.clock.get("n2"));
    }

    @Test
    public void quorumPutGet() {
        QuorumSystem qs = new QuorumSystem(Arrays.asList("n1", "n2", "n3"), 3, 2, 2);
        assertTrue(qs.put("k1", "v1", "n1"));
        assertEquals("v1", qs.get("k1").value);
    }

    @Test
    public void quorumNodeDown() {
        QuorumSystem qs = new QuorumSystem(Arrays.asList("n1", "n2", "n3"), 3, 2, 2);
        qs.nodes.get("n3").isDown = true;
        assertTrue(qs.put("k1", "v1", "n1"));
        assertEquals("v1", qs.get("k1").value);
    }

    @Test
    public void conflictResolutionPicksNewerClock() {
        QuorumSystem qs = new QuorumSystem(Arrays.asList("n1", "n2", "n3"), 3, 2, 2);
        VectorClock vc1 = new VectorClock(); vc1.increment("n1");
        VectorClock vc2 = new VectorClock(); vc2.increment("n1"); vc2.increment("n2");
        qs.nodes.get("n1").store.put("k1", new Record("v1", vc1));
        qs.nodes.get("n2").store.put("k1", new Record("v2", vc2));
        assertEquals("v2", qs.get("k1").value);
    }

    @Test
    public void hintedHandoff() {
        QuorumSystem qs = new QuorumSystem(Arrays.asList("n1", "n2", "n3", "n4"), 3, 3, 3);
        qs.nodes.get("n2").isDown = true;
        qs.nodes.get("n3").isDown = true;
        qs.put("k1", "v1", "n1");
        assertTrue(qs.nodes.get("n4").hinted.size() > 0 || qs.nodes.get("n1").hinted.size() > 0);
    }
}
