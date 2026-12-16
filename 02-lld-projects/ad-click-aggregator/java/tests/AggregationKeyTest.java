package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class AggregationKeyTest {

    @Test
    public void testAggregationKeyEqualityAndGetters() {
        AggregationKey key1 = new AggregationKey("ad1", 1000L);
        AggregationKey key2 = new AggregationKey("ad1", 1000L);
        
        Assertions.assertEquals("ad1", key1.getAdId());
        Assertions.assertEquals(1000L, key1.getWindowStartMs());
        Assertions.assertEquals(key1, key2);
        Assertions.assertEquals(key1.hashCode(), key2.hashCode());
    }

    @Test
    public void testAggregationKeyEdgeCases() {
        // Test with empty string adId and zero timestamp
        AggregationKey key = new AggregationKey("", 0L);
        
        Assertions.assertEquals("", key.getAdId());
        Assertions.assertEquals(0L, key.getWindowStartMs());
        
        AggregationKey sameKey = new AggregationKey("", 0L);
        Assertions.assertEquals(key, sameKey);
    }

    @Test
    public void testAggregationKeyInequality() {
        AggregationKey key1 = new AggregationKey("ad1", 1000L);
        AggregationKey key2 = new AggregationKey("ad2", 1000L);
        AggregationKey key3 = new AggregationKey("ad1", 2000L);
        
        Assertions.assertNotEquals(key1, key2, "Keys with different adIds should not be equal");
        Assertions.assertNotEquals(key1, key3, "Keys with different timestamps should not be equal");
        Assertions.assertNotEquals(null, key1, "Key should not be equal to null");
    }
}
