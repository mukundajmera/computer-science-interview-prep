import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class HeartbeatConnectionManagerTest {

    @Test
    public void testConnectAndBroadcastTargets() {
        HeartbeatConnectionManager manager = new HeartbeatConnectionManager(10);
        manager.connect("room1", "user1", 0);
        manager.connect("room1", "user2", 0);
        
        List<String> targets = manager.broadcastTargets("room1");
        Assertions.assertEquals(2, targets.size());
        Assertions.assertTrue(targets.contains("user1"));
        Assertions.assertTrue(targets.contains("user2"));
    }

    @Test
    public void testEvictStaleRemovesExpiredClients() {
        HeartbeatConnectionManager manager = new HeartbeatConnectionManager(10);
        manager.connect("room1", "user1", 0);
        manager.connect("room1", "user2", 5);
        
        // At time 10: user1 (10-0 >= 10) is stale, user2 (10-5 < 10) is not
        List<String> evicted = manager.evictStale(10);
        
        Assertions.assertEquals(1, evicted.size());
        Assertions.assertEquals("user1", evicted.get(0));
        Assertions.assertEquals(1, manager.connectedCount());
    }

    @Test
    public void testConstructorRejectsNonPositiveTimeout() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new HeartbeatConnectionManager(0);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new HeartbeatConnectionManager(-5);
        });
    }
}
