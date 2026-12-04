import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

/**
 * Tests for Consistent Hashing v2 Realistic: the VirtualNodeConsistentHash
 * track. The unmarked ConsistentHashTest covers distribution, weights
 * and replication happy paths; this marker-named suite pins empty-ring
 * behavior, no-op mutations, weight accounting and replica-count
 * capping.
 */
public class VirtualNodeConsistentHashV2Test {

    @Test
    void testEmptyRingReturnsNullAndEmptyList() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(10);
        assertNull(ch.getServer("key"));
        assertTrue(ch.getServers("key", 3).isEmpty());
    }

    @Test
    void testDuplicateAddIsANoop() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(10);
        ch.addServer("a");
        int count = ch.getVirtualNodeCount();
        ch.addServer("a");
        ch.addServer("a", 5); // still a no-op: server exists
        assertEquals(count, ch.getVirtualNodeCount());
        assertEquals(1, ch.getServerCount());
    }

    @Test
    void testRemoveUnknownServerIsANoop() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(10);
        ch.addServer("a");
        ch.removeServer("ghost");
        assertEquals(10, ch.getVirtualNodeCount());
        assertEquals(1, ch.getServerCount());
    }

    @Test
    void testRemovingOnlyServerEmptiesTheRing() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(10);
        ch.addServer("a");
        ch.removeServer("a");
        assertEquals(0, ch.getVirtualNodeCount());
        assertNull(ch.getServer("key"));
    }

    @Test
    void testWeightMultipliesVirtualNodes() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(10);
        ch.addServer("a", 3);
        assertEquals(30, ch.getVirtualNodeCount());
        ch.removeServer("a");
        assertEquals(0, ch.getVirtualNodeCount());
    }

    @Test
    void testGetServersCappedAtServerCount() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(20);
        ch.addServer("a");
        ch.addServer("b");
        List<String> servers = ch.getServers("key", 5);
        assertEquals(2, servers.size());
        assertEquals(2, servers.stream().distinct().count());
    }

    @Test
    void testGetServersAlwaysReturnsDistinctServers() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(20);
        ch.addServer("a");
        ch.addServer("b");
        // over many keys the walk must never repeat a server
        for (int i = 0; i < 200; i++) {
            List<String> servers = ch.getServers("dist-" + i, 2);
            assertEquals(servers.size(), servers.stream().distinct().count());
        }
    }

    @Test
    void testGetServersCountZeroReturnsEmpty() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(20);
        ch.addServer("a");
        assertTrue(ch.getServers("key", 0).isEmpty());
    }
}
