package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LfuStrategyTest {

    @Test
    public void testEvictionBasedOnFrequency() {
        LfuStrategy<String, String> strategy = new LfuStrategy<>();
        CacheEntry<String, String> entry1 = new CacheEntry<>("k1", "v1", -1);
        CacheEntry<String, String> entry2 = new CacheEntry<>("k2", "v2", -1);

        strategy.onInsert(entry1);
        strategy.onInsert(entry2);

        // Access k1 to increase frequency
        strategy.onAccess(entry1);

        // k2 should be evicted as it has lower frequency (1 vs 2)
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertEquals("k2", evicted.key);
    }

    @Test
    public void testEvictFromEmptyStrategyReturnsNull() {
        LfuStrategy<String, String> strategy = new LfuStrategy<>();
        CacheEntry<String, String> evicted = strategy.evict();
        Assertions.assertNull(evicted, "Evicting from empty strategy should return null");
    }

    @Test
    public void testOnRemoveRejectsNullEntry() {
        LfuStrategy<String, String> strategy = new LfuStrategy<>();
        CacheEntry<String, String> entry = new CacheEntry<>("k1", "v1", -1);
        
        // The implementation of onRemove checks if node != null.
        // If we pass an entry that hasn't been inserted (freqNode is null), it should handle it gracefully.
        Assertions.assertDoesNotThrow(() -> {
            strategy.onRemove(entry);
        });
    }
}
