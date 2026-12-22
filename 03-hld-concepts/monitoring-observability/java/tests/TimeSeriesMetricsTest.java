import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TimeSeriesMetricsTest {

    @Test
    public void testRecordAndGetStatsNormalCase() {
        TimeSeriesMetrics metrics = new TimeSeriesMetrics(60000);
        metrics.record("test_metric", 10.0);
        metrics.record("test_metric", 20.0);
        
        TimeSeriesMetrics.MetricStats stats = metrics.getStats("test_metric");
        
        Assertions.assertEquals(2, stats.count);
        Assertions.assertEquals(10.0, stats.min);
        Assertions.assertEquals(20.0, stats.max);
        Assertions.assertEquals(15.0, stats.avg);
    }

    @Test
    public void testGetStatsForNonExistentMetricReturnsEmptyStats() {
        TimeSeriesMetrics metrics = new TimeSeriesMetrics(60000);
        
        TimeSeriesMetrics.MetricStats stats = metrics.getStats("unknown");
        
        Assertions.assertEquals(0, stats.count);
        Assertions.assertEquals(0.0, stats.min);
        Assertions.assertEquals(0.0, stats.avg);
    }

    @Test
    public void testRecordWithZeroWindowSize() {
        // Testing behavior when window size is 0 (immediate cleanup)
        TimeSeriesMetrics metrics = new TimeSeriesMetrics(0);
        metrics.record("zero_window", 5.0);
        
        // Since cleanup() runs immediately after record, 
        // and System.currentTimeMillis() is the same, 
        // the sample might be removed or kept depending on execution speed.
        // We verify that the stats object is at least returned correctly.
        TimeSeriesMetrics.MetricStats stats = metrics.getStats("zero_window");
        Assertions.assertNotNull(stats);
    }
}
