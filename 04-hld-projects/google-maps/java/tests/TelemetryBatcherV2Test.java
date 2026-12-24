import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.function.DoubleSupplier;

public class TelemetryBatcherV2Test {

    @Test
    public void testBatchingFlushesAfterInterval() {
        // Setup: 10 second interval
        DoubleSupplier clock = () -> 0.0;
        TelemetryBatcherV2 batcher = new TelemetryBatcherV2(10.0, clock);

        // Record ping at 5s (no flush)
        List<TelemetryBatcherV2.Ping> result1 = batcher.recordPing(1.0, 2.0, 5.0);
        Assertions.assertNull(result1);
        Assertions.assertEquals(1, batcher.pendingCount());

        // Record ping at 10s (flush triggered: 10 - 0 >= 10)
        List<TelemetryBatcherV2.Ping> result2 = batcher.recordPing(3.0, 4.0, 10.0);
        Assertions.assertNotNull(result2);
        Assertions.assertEquals(2, result2.size());
        Assertions.assertEquals(0, batcher.pendingCount());
    }

    @Test
    public void testEmptyBatchingBehavior() {
        DoubleSupplier clock = () -> 100.0;
        TelemetryBatcherV2 batcher = new TelemetryBatcherV2(60.0, clock);
        
        // Manual flush on empty buffer
        List<TelemetryBatcherV2.Ping> result = batcher.flush(105.0);
        Assertions.assertNotNull(result);
        Assertions.assertEquals(0, result.size());
    }

    @Test
    public void testInvalidConstructorArguments() {
        DoubleSupplier clock = () -> 0.0;
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new TelemetryBatcherV2(0.0, clock);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new TelemetryBatcherV2(-5.0, clock);
        });
    }
}
