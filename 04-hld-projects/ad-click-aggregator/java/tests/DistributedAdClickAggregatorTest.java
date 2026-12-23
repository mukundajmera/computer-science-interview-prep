package v3;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DistributedAdClickAggregatorTest {

    @Test
    public void testProcessEventIncrementsMetricsCorrectly() {
        DistributedAdClickAggregator aggregator = new DistributedAdClickAggregator(60, 10, 2);
        Instant now = Instant.parse("2023-10-01T10:00:00Z");
        DistributedAdClickAggregator.ClickEvent event = new DistributedAdClickAggregator.ClickEvent(
                "e1", "c1", "g1", "p1", now, Collections.emptyMap());

        aggregator.processEvent(event, now);

        List<DistributedAdClickAggregator.AggregateBucket> metrics = aggregator.getMetrics("c1:g1:p1", now, now.plusSeconds(60));
        Assertions.assertEquals(1, metrics.size());
        Assertions.assertEquals(1L, metrics.get(0).count);
    }

    @Test
    public void testLateEventIsDroppedWhenExceedingWatermark() {
        DistributedAdClickAggregator aggregator = new DistributedAdClickAggregator(10, 10, 2);
        Instant eventTime = Instant.parse("2023-10-01T10:00:00Z");
        Instant processingTime = eventTime.plusSeconds(20);
        DistributedAdClickAggregator.ClickEvent event = new DistributedAdClickAggregator.ClickEvent(
                "e1", "c1", "g1", "p1", eventTime, Collections.emptyMap());

        aggregator.processEvent(event, processingTime);

        Assertions.assertEquals(1L, aggregator.getDroppedEvents());
        List<DistributedAdClickAggregator.AggregateBucket> metrics = aggregator.getMetrics("c1:g1:p1", eventTime, eventTime.plusSeconds(60));
        Assertions.assertTrue(metrics.isEmpty());
    }

    @Test
    public void testProcessBatchWithSimulatedFailureThrowsException() {
        DistributedAdClickAggregator aggregator = new DistributedAdClickAggregator(60, 10, 2);
        List<DistributedAdClickAggregator.ClickEvent> batch = new ArrayList<>();
        Instant now = Instant.now();
        batch.add(new DistributedAdClickAggregator.ClickEvent("e1", "c1", "g1", "p1", now, Collections.emptyMap()));
        batch.add(new DistributedAdClickAggregator.ClickEvent("e2", "c1", "g1", "p1", now, Collections.emptyMap()));

        Assertions.assertThrows(RuntimeException.class, () -> {
            aggregator.processBatchWithSimulatedFailure(batch, now, 1);
        });
    }
}
