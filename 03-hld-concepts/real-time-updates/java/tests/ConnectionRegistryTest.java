import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class ConnectionRegistryTest {

    @Test
    public void testSubscribeAndRetrieveConnections() {
        ConnectionRegistry registry = new ConnectionRegistry();
        registry.subscribe("news", "conn1");
        registry.subscribe("news", "conn2");

        List<String> connections = registry.connectionsForTopic("news");
        
        Assertions.assertEquals(2, connections.size());
        Assertions.assertTrue(connections.contains("conn1"));
        Assertions.assertTrue(connections.contains("conn2"));
    }

    @Test
    public void testConnectionsForNonExistentTopicReturnsEmptyList() {
        ConnectionRegistry registry = new ConnectionRegistry();
        
        List<String> connections = registry.connectionsForTopic("unknown");
        
        Assertions.assertNotNull(connections);
        Assertions.assertEquals(0, connections.size());
    }

    @Test
    public void testUnsubscribeRemovesConnection() {
        ConnectionRegistry registry = new ConnectionRegistry();
        registry.subscribe("sports", "conn1");
        registry.subscribe("sports", "conn2");
        
        registry.unsubscribe("sports", "conn1");
        
        List<String> connections = registry.connectionsForTopic("sports");
        Assertions.assertEquals(1, connections.size());
        Assertions.assertEquals("conn2", connections.get(0));
    }
}
