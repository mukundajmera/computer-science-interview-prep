package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Arrays;

public class AdClickAggregatorTest {

    @Test
    public void testIngestValidEventUpdatesStore() {
        ShardedStateStore store = new ShardedStateStore(1);
        WatermarkManager wm = new WatermarkManager();
        LateEventHandler late = new LateEventHandler(5000);
        WindowStrategy ws = new WindowStrategy(1000, 1000) {
            @Override
            public List<Long> getOverlappingWindows(long timestamp) {
                return Arrays.asList(0L);
            }
        };
        EventDeduplicator dedup = new EventDeduplicator(100);
        AdClickAggregator aggregator = new AdClickAggregator(store, wm, late, ws, dedup);

        ClickEvent event = new ClickEvent("e1", "ad1", "u1", 500);
        aggregator.ingest(event, 600);

        AggregationKey key = new AggregationKey("ad1", 0L);
        Assertions.assertEquals(1, store.getCount(key), "Store should contain the incremented count");
    }

    @Test
    public void testIngestThrowsExceptionForInvalidPayload() {
        AdClickAggregator aggregator = new AdClickAggregator(null, null, null, null, null);
        
        ClickEvent invalidEvent = new ClickEvent("", "", "", 100);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            aggregator.ingest(invalidEvent, 200);
        }, "Should throw exception for empty event fields");
    }

    @Test
    public void testIngestDropsEventWhenProcessingTimeIsTooLate() {
        ShardedStateStore store = new ShardedStateStore(1);
        WatermarkManager wm = new WatermarkManager();
        LateEventHandler late = new LateEventHandler(5000);
        WindowStrategy ws = new WindowStrategy(1000, 1000);
        EventDeduplicator dedup = new EventDeduplicator(100);
        AdClickAggregator aggregator = new AdClickAggregator(store, wm, late, ws, dedup);

        // Event timestamp 1000, processing time 302000 (diff > 300000)
        ClickEvent event = new ClickEvent("e1", "ad1", "u1", 1000);
        aggregator.ingest(event, 302000);

        Assertions.assertEquals(0, store.getAll().size(), "Store should be empty as event was dropped due to processing delay");
    }
}
