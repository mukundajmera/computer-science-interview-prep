package metrics.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.function.LongSupplier;

public class InMemoryMetricsLeaderboardServiceTest {

    @Test
    public void testIngestAndQueryRollups() {
        // Use a fixed clock for determinism
        LongSupplier clock = () -> 1000L;
        InMemoryMetricsLeaderboardService service = new InMemoryMetricsLeaderboardService(60_000L, clock);

        // Ingest points
        service.ingestPoint("metric1", "actor1", 10.0, 1000L);
        service.ingestPoint("metric1", "actor1", 5.0, 2000L);

        // Query rollups
        List<WindowRollup> rollups = service.queryRollups("metric1", 0, 100_000L);

        // Assertions
        Assertions.assertEquals(1, rollups.size(), "Should have exactly one rollup window");
        Assertions.assertEquals(15.0, rollups.get(0).totalValue(), 0.001, "Total value should be 15.0");
        Assertions.assertEquals(2, rollups.get(0).pointCount(), "Point count should be 2");
    }

    @Test
    public void testEmptyQueryReturnsEmptyList() {
        InMemoryMetricsLeaderboardService service = new InMemoryMetricsLeaderboardService();
        List<WindowRollup> rollups = service.queryRollups("nonexistent", 0, 1000L);
        
        Assertions.assertEquals(0, rollups.size(), "Querying a non-existent metric should return an empty list");
    }

    @Test
    public void testInvalidWindowSizeThrowsException() {
        // Constructor should reject window size <= 0
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new InMemoryMetricsLeaderboardService(0, () -> 0L);
        }, "Constructor should throw IllegalArgumentException for window size 0");
    }
}
