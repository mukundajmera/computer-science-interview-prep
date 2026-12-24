package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class OriginShieldTreeTest {

    @Test
    public void testFetchFromOriginAndCache() {
        OriginShieldTree tree = new OriginShieldTree();
        tree.writeToOrigin("seg1", "data1");
        
        String result = tree.fetch("seg1");
        
        Assertions.assertEquals("data1", result);
        Assertions.assertEquals(1, tree.getOriginReads());
        Assertions.assertTrue(tree.l1Contains("seg1"));
    }

    @Test
    public void testLruEvictionBoundary() {
        // Create tree with max 1 entry per tier
        OriginShieldTree tree = new OriginShieldTree(1);
        tree.writeToOrigin("k1", "v1");
        tree.writeToOrigin("k2", "v2");
        
        tree.fetch("k1");
        tree.fetch("k2");
        
        // L1 size should be capped at 1
        Assertions.assertEquals(1, tree.l1Size());
        Assertions.assertEquals("v2", tree.fetch("k2"));
    }

    @Test
    public void testFetchMissingKeyReturnsNull() {
        OriginShieldTree tree = new OriginShieldTree();
        
        String result = tree.fetch("nonexistent");
        
        Assertions.assertNull(result);
        Assertions.assertEquals(1, tree.getOriginReads());
    }
}
