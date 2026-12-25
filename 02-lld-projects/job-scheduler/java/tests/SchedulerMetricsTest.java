import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;

public class SchedulerMetricsTest {

    @Test
    public void testRecordMetricsIncrementsValues() {
        SchedulerMetrics metrics = new SchedulerMetrics();
        
        metrics.recordSubmitted();
        metrics.recordSubmitted();
        metrics.recordSucceeded();
        metrics.recordFailed();
        metrics.recordRetried();
        metrics.recordCancelled();
        
        Map<String, Integer> snapshot = metrics.snapshot();
        
        Assertions.assertEquals(2, snapshot.get("submitted"));
        Assertions.assertEquals(1, snapshot.get("succeeded"));
        Assertions.assertEquals(1, snapshot.get("failed"));
        Assertions.assertEquals(1, snapshot.get("retried"));
        Assertions.assertEquals(1, snapshot.get("cancelled"));
    }

    @Test
    public void testInitialStateIsEmpty() {
        SchedulerMetrics metrics = new SchedulerMetrics();
        Map<String, Integer> snapshot = metrics.snapshot();
        
        Assertions.assertEquals(0, snapshot.get("submitted"));
        Assertions.assertEquals(0, snapshot.get("succeeded"));
        Assertions.assertEquals(0, snapshot.get("failed"));
        Assertions.assertEquals(0, snapshot.get("retried"));
        Assertions.assertEquals(0, snapshot.get("cancelled"));
    }

    @Test
    public void testDescribeFormat() {
        SchedulerMetrics metrics = new SchedulerMetrics();
        metrics.recordSubmitted();
        
        String description = metrics.describe();
        
        Assertions.assertEquals("SchedulerMetrics:submitted=1,succeeded=0,failed=0,retried=0,cancelled=0", description);
    }
}
