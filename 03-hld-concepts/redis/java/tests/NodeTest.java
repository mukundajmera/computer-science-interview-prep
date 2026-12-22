package v3;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class NodeTest {

    @Test
    public void testSetAndGetNormalCase() {
        Node node = new Node("node-1", "localhost", 6379);
        node.set("key1", "value1");
        Assertions.assertEquals("value1", node.get("key1"), "The value retrieved should match the value set.");
    }

    @Test
    public void testGetNonExistentKeyReturnsNull() {
        Node node = new Node("node-2", "localhost", 6380);
        Assertions.assertNull(node.get("missingKey"), "Getting a key that was never set should return null.");
    }

    @Test
    public void testDeleteRemovesValue() {
        Node node = new Node("node-3", "localhost", 6381);
        node.set("key2", "value2");
        node.delete("key2");
        Assertions.assertNull(node.get("key2"), "The value should be null after deletion.");
    }
}
