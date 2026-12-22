import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class VirtualNodeConsistentHashTest {

    @Test
    public void testNormalServerAssignment() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(10);
        ch.addServer("server-1");
        ch.addServer("server-2");
        
        String server = ch.getServer("test-key");
        Assertions.assertNotNull(server);
        Assertions.assertTrue(server.equals("server-1") || server.equals("server-2"));
        Assertions.assertEquals(20, ch.getVirtualNodeCount());
    }

    @Test
    public void testEmptyRingReturnsNull() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(10);
        
        Assertions.assertNull(ch.getServer("any-key"));
        Assertions.assertEquals(0, ch.getServers("any-key", 1).size());
        Assertions.assertEquals(0, ch.getServerCount());
    }

    @Test
    public void testReplicationReturnsDistinctServers() {
        VirtualNodeConsistentHash ch = new VirtualNodeConsistentHash(1);
        ch.addServer("a");
        ch.addServer("b");
        ch.addServer("c");
        
        List<String> replicas = ch.getServers("key-1", 3);
        
        Assertions.assertEquals(3, replicas.size());
        Assertions.assertEquals(3, new java.util.HashSet<>(replicas).size(), "Replicas should be distinct");
    }
}
