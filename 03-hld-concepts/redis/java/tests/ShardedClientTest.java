package v3;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class ShardedClientTest {

    @Test
    public void testGetHashSlotConsistency() {
        List<Node> nodes = new ArrayList<>();
        nodes.add(new Node("n1", "localhost", 6379));
        ShardedClient client = new ShardedClient(nodes);

        int slot1 = client.getHashSlot("mykey");
        int slot2 = client.getHashSlot("mykey");
        int slot3 = client.getHashSlot("{mykey}suffix");

        Assertions.assertEquals(slot1, slot2, "Hash slot should be deterministic for the same key");
        Assertions.assertEquals(slot1, slot3, "Hash slot should be identical for keys with same hash tag");
    }

    @Test
    public void testExecuteCommandWithWrongNodeReturnsMovedError() {
        List<Node> nodes = new ArrayList<>();
        nodes.add(new Node("n1", "127.0.0.1", 6379));
        nodes.add(new Node("n2", "127.0.0.1", 6380));
        ShardedClient client = new ShardedClient(nodes);

        // Force a key that maps to n2
        String key = "key_that_maps_to_n2";
        int slot = client.getHashSlot(key);
        
        // If we contact n1 but the slot belongs to n2
        ShardedClient.Result result = client.executeCommand("GET", key, null, "n1");

        Assertions.assertNotNull(result.error, "Should return an error when contacting wrong node");
        Assertions.assertTrue(result.error.startsWith("MOVED"), "Error should be a MOVED redirection");
    }

    @Test
    public void testUnknownCommandReturnsError() {
        List<Node> nodes = new ArrayList<>();
        nodes.add(new Node("n1", "localhost", 6379));
        ShardedClient client = new ShardedClient(nodes);

        ShardedClient.Result result = client.executeCommand("DELETE", "key", null, "n1");

        Assertions.assertEquals("UNKNOWN_COMMAND", result.error, "Should return UNKNOWN_COMMAND for unsupported operations");
        Assertions.assertNull(result.value, "Value should be null for unknown commands");
    }
}
