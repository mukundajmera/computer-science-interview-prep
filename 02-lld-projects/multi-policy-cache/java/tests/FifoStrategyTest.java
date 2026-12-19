package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FifoStrategyTest {

    @Test
    public void testFifoEvictionOrder() {
        FifoStrategy<String, String> strategy = new FifoStrategy<>();
        CacheEntry<String, String> e1 = new CacheEntry<>("k1", "v1", -1);
        CacheEntry<String, String> e2 = new CacheEntry<>("k2", "v2", -1);

        strategy.onInsert(e1);
        strategy.onInsert(e2);

        // FIFO: First in is e1, so e1 should be evicted first
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertEquals("k1", evicted.key);
        
        CacheEntry<String, String> nextEvicted = strategy.evict();
        Assertions.assertEquals("k2", nextEvicted.key);
    }

    @Test
    public void testEvictFromEmptyStrategyReturnsNull() {
        FifoStrategy<String, String> strategy = new FifoStrategy<>();
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertNull(evicted, "Evicting from an empty strategy should return null");
    }

    @Test
    public void testClearResetsStrategy() {
        FifoStrategy<String, String> strategy = new FifoStrategy<>();
        CacheEntry<String, String> e1 = new CacheEntry<>("k1", "v1", -1);
        
        strategy.onInsert(e1);
        strategy.clear();
        
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertNull(evicted, "Strategy should be empty after clear()");
    }
}
