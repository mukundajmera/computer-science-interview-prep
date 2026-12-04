import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v2-realistic TimeSeriesMetrics: windowed aggregation stats,
 * p99 index behavior, window expiry, and unknown metrics.
 */
public class TimeSeriesMetricsV2Test {

    @Test
    public void statsOverRecordedValues() {
        TimeSeriesMetrics m = new TimeSeriesMetrics(60000);
        m.record("latency", 10.0);
        m.record("latency", 20.0);
        m.record("latency", 30.0);
        TimeSeriesMetrics.MetricStats stats = m.getStats("latency");
        assertEquals(3, stats.count);
        assertEquals(10.0, stats.min);
        assertEquals(30.0, stats.max);
        assertEquals(20.0, stats.avg);
        // Pinned as current behavior: p99 is values[(int)(count * 0.99)],
        // which for small counts is the last (max) sample.
        assertEquals(30.0, stats.p99);
    }

    @Test
    public void p99IndexPinOn100Samples() {
        TimeSeriesMetrics m = new TimeSeriesMetrics(60000);
        for (int v = 1; v <= 100; v++) {
            m.record("m", v);
        }
        TimeSeriesMetrics.MetricStats stats = m.getStats("m");
        // Pinned as current behavior: (int)(100 * 0.99) == 99, the last
        // element: p99 equals the max.
        assertEquals(100.0, stats.p99);
        assertEquals(100, stats.count);
    }

    @Test
    public void statsSortValuesRegardlessOfInsertionOrder() {
        TimeSeriesMetrics m = new TimeSeriesMetrics(60000);
        m.record("latency", 30.0);
        m.record("latency", 10.0);
        m.record("latency", 20.0);
        TimeSeriesMetrics.MetricStats stats = m.getStats("latency");
        assertEquals(10.0, stats.min);
        assertEquals(30.0, stats.max);
        assertEquals(30.0, stats.p99); // small-count p99 is the max
    }

    @Test
    public void windowExpiryDropsOldSamples() throws Exception {
        TimeSeriesMetrics m = new TimeSeriesMetrics(50);
        m.record("m", 1.0);
        assertEquals(1, m.getStats("m").count);
        Thread.sleep(80);
        TimeSeriesMetrics.MetricStats stats = m.getStats("m");
        assertEquals(0, stats.count);
        assertEquals(0.0, stats.avg);
        m.record("m", 5.0);
        assertEquals(1, m.getStats("m").count);
        assertEquals(5.0, m.getStats("m").avg);
    }

    @Test
    public void unknownMetricReturnsZeroStats() {
        TimeSeriesMetrics m = new TimeSeriesMetrics(60000);
        TimeSeriesMetrics.MetricStats stats = m.getStats("never-recorded");
        assertEquals(0, stats.count);
        assertEquals(0.0, stats.max);
    }

    @Test
    public void metricsAreIndependentPerName() {
        TimeSeriesMetrics m = new TimeSeriesMetrics(60000);
        m.record("a", 1.0);
        m.record("b", 100.0);
        m.record("b", 200.0);
        assertEquals(1, m.getStats("a").count);
        assertEquals(2, m.getStats("b").count);
        assertEquals(150.0, m.getStats("b").avg);
    }
}
