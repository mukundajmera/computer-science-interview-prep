package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LruStrategyTest {

    @Test
    public void testLruEvictionOrder() {
        LruStrategy<String, String> strategy = new LruStrategy<>();
        CacheEntry<String, String> e1 = new CacheEntry<>("k1", "v1", -1);
        CacheEntry<String, String> e2 = new CacheEntry<>("k2", "v2", -1);

        strategy.onInsert(e1);
        strategy.onInsert(e2);

        // Access e1 to make it most recently used
        strategy.onAccess(e1);

        // e2 should be the least recently used
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertEquals("k2", evicted.key);
        
        // e1 should be the next to be evicted
        CacheEntry<String, String> evicted2 = strategy.evict();
        Assertions.assertEquals("k1", evicted2.key);
    }

    @Test
    public void testEvictFromEmptyStrategyReturnsNull() {
        LruStrategy<String, String> strategy = new LruStrategy<>();
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertNull(evicted, "Evicting from empty strategy should return null");
    }

    @Test
    public void testOnRemoveRemovesEntryCorrectly() {
        LruStrategy<String, String> strategy = new LruStrategy<>();
        CacheEntry<String, String> e1 = new CacheEntry<>("k1", "v1", -1);
        CacheEntry<String, String> e2 = new CacheEntry<>("k2", "v2", -1);

        strategy.onInsert(e1);
        strategy.onInsert(e2);
        
        // Remove e2 manually
        strategy.onRemove(e2);
        
        // Now e1 should be the only one left to evict
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertEquals("k1", evicted.key);
        
        // Strategy should now be empty
        Assertions.assertNull(strategy.evict());
    }
}
