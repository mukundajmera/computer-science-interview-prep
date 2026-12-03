import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

/**
 * Tests for Consistent Hashing v3 Production: the ProductionConsistentHash
 * track. The unmarked ConsistentHashTest covers failover and happy-path
 * metrics; this marker-named suite pins empty-ring and health behavior,
 * request accounting, bounded-load skipping and rebalance metrics.
 */
public class ProductionConsistentHashV3Test {

    @Test
    void testEmptyRingLookupIsNullAndStillCounted() {
        ProductionConsistentHash ch = new ProductionConsistentHash(10, 2, 1.0);
        assertNull(ch.lookup("key"));
        assertEquals(1, ch.getMetrics().getLookups());
    }

    @Test
    void testReplicationFactorZeroReturnsNull() {
        ProductionConsistentHash ch = new ProductionConsistentHash(10, 0, 1.0);
        ch.addNode("a");
        assertNull(ch.lookup("key"));
    }

    @Test
    void testUnhealthyNodeIsSkipped() {
        ProductionConsistentHash ch = new ProductionConsistentHash(50, 1, 1.0);
        ch.addNode("a");
        ch.addNode("b");
        ch.setNodeHealth("a", false);
        for (int i = 0; i < 20; i++) {
            assertEquals("b", ch.lookup("key-" + i).getPrimaryNode());
        }
    }

    @Test
    void testAllUnhealthyReturnsNull() {
        ProductionConsistentHash ch = new ProductionConsistentHash(10, 1, 1.0);
        ch.addNode("a");
        ch.setNodeHealth("a", false);
        assertNull(ch.lookup("key"));
    }

    @Test
    void testRecoveredNodeServesAgain() {
        ProductionConsistentHash ch = new ProductionConsistentHash(50, 1, 1.0);
        ch.addNode("a");
        ch.setNodeHealth("a", false);
        assertNull(ch.lookup("key"));
        ch.setNodeHealth("a", true);
        assertEquals("a", ch.lookup("key").getPrimaryNode());
    }

    @Test
    void testDistributionCountsMatchSelections() {
        ProductionConsistentHash ch = new ProductionConsistentHash(50, 2, 1.0);
        ch.addNode("a");
        ch.addNode("b");
        ch.addNode("c");
        for (int i = 0; i < 50; i++) {
            ch.lookup("key-" + i);
        }
        Map<String, Long> dist = ch.getDistribution();
        long total = dist.values().stream().mapToLong(Long::longValue).sum();
        // 50 lookups x 2 selections each
        assertEquals(100, total);
    }

    @Test
    void testHotNodeIsSkippedOnceOverTheBound() {
        ProductionConsistentHash probe = new ProductionConsistentHash(50, 1, 1.0);
        probe.addNode("a");
        probe.addNode("b");
        // find a key whose natural primary is a
        String key = null;
        for (int i = 0; i < 100000; i++) {
            String candidate = "hot-" + i;
            if ("a".equals(probe.lookup(candidate).getPrimaryNode())) {
                key = candidate;
                break;
            }
        }
        assertNotNull(key);

        ProductionConsistentHash ch = new ProductionConsistentHash(50, 1, 2.0);
        ch.addNode("a");
        ch.addNode("b");
        // inflate a's request count past the bound: total 100, avg 50,
        // bound 50 * 2.0 = 100, and 100 < 100 is false -> a is skipped
        for (ProductionConsistentHash.NodeInfo info : ch.getNodes()) {
            if (info.getNodeId().equals("a")) {
                for (int i = 0; i < 100; i++) info.incrementRequests();
            }
        }
        assertEquals("b", ch.lookup(key).getPrimaryNode());
        // b now has 1 request: avg 50.5, bound 101 -> a is allowed again
        assertEquals("a", ch.lookup(key).getPrimaryNode());
    }

    @Test
    void testNoopMutationsDoNotRecordRebalances() {
        ProductionConsistentHash ch = new ProductionConsistentHash(10, 1, 1.0);
        ch.addNode("a");
        assertEquals(1, ch.getMetrics().getRebalanceCount());
        ch.addNode("a");         // duplicate: no-op
        assertEquals(1, ch.getMetrics().getRebalanceCount());
        ch.removeNode("ghost");  // unknown: no-op
        assertEquals(1, ch.getMetrics().getRebalanceCount());
        ch.removeNode("a");
        assertEquals(2, ch.getMetrics().getRebalanceCount());
    }
}
