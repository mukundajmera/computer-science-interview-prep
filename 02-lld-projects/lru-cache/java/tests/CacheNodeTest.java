package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class CacheNodeTest {

    @Test
    public void testCacheNodeInitializationAndAccessors() {
        CacheNode<String, Integer> node = new CacheNode<>("key1", 100);
        
        Assertions.assertEquals("key1", node.getKey());
        Assertions.assertEquals(100, node.getValue());
        Assertions.assertEquals("(key1=100)", node.toString());
    }

    @Test
    public void testCacheNodeValueUpdate() {
        CacheNode<String, String> node = new CacheNode<>("k", "v1");
        node.setValue("v2");
        
        Assertions.assertEquals("v2", node.getValue());
        Assertions.assertEquals("(k=v2)", node.toString());
    }

    @Test
    public void testCacheNodeNullValues() {
        // Testing that the class handles null values as permitted by the constructor
        CacheNode<String, String> node = new CacheNode<>(null, null);
        
        Assertions.assertNull(node.getKey());
        Assertions.assertNull(node.getValue());
        Assertions.assertEquals("(null=null)", node.toString());
    }
}
