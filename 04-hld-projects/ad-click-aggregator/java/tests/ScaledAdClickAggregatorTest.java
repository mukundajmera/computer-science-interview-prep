package v2;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

public class ScaledAdClickAggregatorTest {

    @Test
    public void testProcessEventIncrementsAggregateCorrectly() {
        ScaledAdClickAggregator aggregator = new ScaledAdClickAggregator(60, 60);
        Instant now = Instant.parse("2023-10-01T10:00:00Z");
        ScaledAdClickAggregator.ClickEvent event = new ScaledAdClickAggregator.ClickEvent(
                "evt1", "camp1", "group1", "pub1", now, Collections.emptyMap());

        aggregator.processEvent(event, now);

        List<ScaledAdClickAggregator.AggregateBucket> metrics = aggregator.getMetrics("camp1", now, now.plusSeconds(60));
        Assertions.assertEquals(1, metrics.size());
        Assertions.assertEquals(1L, metrics.get(0).count);
        Assertions.assertEquals("camp1", metrics.get(0).campaignId);
    }

    @Test
    public void testProcessEventDropsLateEventsBeyondWatermark() {
        ScaledAdClickAggregator aggregator = new ScaledAdClickAggregator(10, 60);
        Instant now = Instant.parse("2023-10-01T10:00:00Z");
        Instant lateTime = now.minusSeconds(20);
        ScaledAdClickAggregator.ClickEvent event = new ScaledAdClickAggregator.ClickEvent(
                "evt1", "camp1", "group1", "pub1", lateTime, Collections.emptyMap());

        aggregator.processEvent(event, now);

        Assertions.assertEquals(1L, aggregator.getDroppedEvents());
        List<ScaledAdClickAggregator.AggregateBucket> metrics = aggregator.getMetrics("camp1", lateTime, now.plusSeconds(60));
        Assertions.assertEquals(0, metrics.size());
    }

    @Test
    public void testEmptyMetricsForNonExistentCampaign() {
        ScaledAdClickAggregator aggregator = new ScaledAdClickAggregator(60, 60);
        Instant now = Instant.parse("2023-10-01T10:00:00Z");

        List<ScaledAdClickAggregator.AggregateBucket> metrics = aggregator.getMetrics("unknown", now, now.plusSeconds(60));
        
        Assertions.assertNotNull(metrics);
        Assertions.assertEquals(0, metrics.size());
    }
}
