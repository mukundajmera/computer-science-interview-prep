package keyvaluestore;

import org.junit.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class KVStoreV2Test {
    @Test
    public void addNode() {
        HashRing ring = new HashRing(3);
        ring.addNode("n1");
        assertEquals(1, ring.nodes.size());
    }

    @Test
    public void getNodeSingleNode() {
        HashRing ring = new HashRing(3);
        ring.addNode("n1");
        assertEquals("n1", ring.getNode("k1"));
    }

    @Test
    public void multipleNodesShareKeys() {
        HashRing ring = new HashRing(3);
        ring.addNode("n1");
        ring.addNode("n2");
        ring.addNode("n3");
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 100; i++) seen.add(ring.getNode("k" + i));
        assertTrue(seen.size() > 1);
    }

    @Test
    public void removeNode() {
        HashRing ring = new HashRing(3);
        ring.addNode("n1");
        ring.addNode("n2");
        ring.removeNode("n1");
        assertEquals("n2", ring.getNode("k1"));
    }

    @Test
    public void vnodesCount() {
        HashRing ring = new HashRing(5);
        ring.addNode("n1");
        assertEquals(5, ring.ring.size());
    }

    @Test
    public void emptyRing() {
        HashRing ring = new HashRing(3);
        assertNull(ring.getNode("k1"));
    }
}
