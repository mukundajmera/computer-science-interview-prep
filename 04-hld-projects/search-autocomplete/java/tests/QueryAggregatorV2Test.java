import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;

public class QueryAggregatorV2Test {

    @Test
    public void testAddAndRetrieveQueryFrequencies() {
        QueryAggregatorV2 aggregator = new QueryAggregatorV2(60, 5);
        aggregator.addQuery("java", 1000L);
        aggregator.addQuery("java", 1000L);
        aggregator.addQuery("junit", 1000L);

        Map<String, Long> totals = aggregator.getAggregatedFrequencies();
        Assertions.assertEquals(2L, totals.get("java"));
        Assertions.assertEquals(1L, totals.get("junit"));
        Assertions.assertEquals(2, totals.size());
    }

    @Test
    public void testEmptyAndInvalidInputs() {
        QueryAggregatorV2 aggregator = new QueryAggregatorV2(60, 5);
        
        // Should not throw exception
        aggregator.addQuery("", 1000L);
        aggregator.addQuery(null, 1000L);
        aggregator.addQuery("   ", 1000L);

        Map<String, Long> totals = aggregator.getAggregatedFrequencies();
        Assertions.assertEquals(0, totals.size());
    }

    @Test
    public void testTrendingWindowEviction() {
        // 10 second buckets, 2 buckets window
        QueryAggregatorV2 aggregator = new QueryAggregatorV2(10, 2);
        
        // Bucket 10 (100/10)
        aggregator.addQuery("old", 100L);
        // Bucket 12 (120/10)
        aggregator.addQuery("new", 120L);

        // At time 120, window is [110, 120] (buckets 11, 12)
        // Bucket 10 should be evicted from trending
        Map<String, Long> trending = aggregator.getTrendingCounts(120L);
        
        Assertions.assertEquals(1L, trending.get("new"));
        Assertions.assertNull(trending.get("old"), "Old bucket should have been evicted");
    }
}
