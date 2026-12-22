package v1_simple;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SimpleCacheTest {

    @Test
    public void testPutAndGetNormalCase() {
        SimpleCache<String, String> cache = new SimpleCache<>(60);
        cache.put("key1", "value1");
        
        Assertions.assertEquals("value1", cache.get("key1"), "Should retrieve the stored value");
        Assertions.assertEquals(1, cache.size(), "Cache size should be 1");
    }

    @Test
    public void testGetOnEmptyCacheReturnsNull() {
        SimpleCache<String, String> cache = new SimpleCache<>(60);
        
        Assertions.assertNull(cache.get("nonexistent"), "Retrieving a missing key should return null");
        Assertions.assertEquals(0, cache.size(), "Cache size should be 0");
    }

    @Test
    public void testRemoveKeyRemovesEntry() {
        SimpleCache<String, String> cache = new SimpleCache<>(60);
        cache.put("key1", "value1");
        cache.remove("key1");
        
        Assertions.assertNull(cache.get("key1"), "Key should be null after removal");
        Assertions.assertEquals(0, cache.size(), "Cache size should be 0 after removal");
    }
}
