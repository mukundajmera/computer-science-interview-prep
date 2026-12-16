package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;

public class ShardedStateStoreTest {

    @Test
    public void testIncrementAndGetCountNormalCase() {
        ShardedStateStore store = new ShardedStateStore(2);
        AggregationKey key = new AggregationKey("ad1", 1000L);
        
        store.increment(key, 5);
        store.increment(key, 3);
        
        int count = store.getCount(key);
        Assertions.assertEquals(8, count, "Count should be the sum of increments");
    }

    @Test
    public void testGetCountForNonExistentKeyReturnsZero() {
        ShardedStateStore store = new ShardedStateStore(2);
        AggregationKey key = new AggregationKey("unknown", 0L);
        
        int count = store.getCount(key);
        Assertions.assertEquals(0, count, "Count for non-existent key should be 0");
    }

    @Test
    public void testGetAllRetrievesAllStoredEntries() {
        ShardedStateStore store = new ShardedStateStore(4);
        AggregationKey key1 = new AggregationKey("ad1", 1000L);
        AggregationKey key2 = new AggregationKey("ad2", 2000L);
        
        store.increment(key1, 10);
        store.increment(key2, 20);
        
        Map<AggregationKey, Integer> all = store.getAll();
        Assertions.assertEquals(2, all.size(), "Should contain exactly 2 entries");
        Assertions.assertEquals(10, all.get(key1));
        Assertions.assertEquals(20, all.get(key2));
    }
}
