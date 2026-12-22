package v2;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class EvictionStoreTest {

    @Test
    public void testSetAndGetNormalCase() {
        EvictionStore store = new EvictionStore(10, "allkeys-lru");
        store.set("key1", "value1", null);
        
        Object result = store.get("key1");
        
        Assertions.assertEquals("value1", result, "The retrieved value should match the set value.");
    }

    @Test
    public void testGetNonExistentKeyReturnsNull() {
        EvictionStore store = new EvictionStore(10, "allkeys-lru");
        
        Object result = store.get("nonexistent");
        
        Assertions.assertNull(result, "Getting a key that was never set should return null.");
    }

    @Test
    public void testInvalidPolicyThrowsException() {
        EvictionStore store = new EvictionStore(1, "invalid-policy");
        
        // Triggering enforceCapacity by setting a key in a store with capacity 1
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.set("k1", "v1", null);
            store.set("k2", "v2", null);
        }, "Setting a key that triggers capacity enforcement with an unknown policy should throw IllegalArgumentException.");
    }
}
