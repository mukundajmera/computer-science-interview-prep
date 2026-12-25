package metrics.v1;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class WindowRollupTest {

    @Test
    public void testWindowRollupAccessors() {
        WindowRollup rollup = new WindowRollup("testMetric", 1000L, 2000L, 50.5, 5L);
        
        Assertions.assertEquals("testMetric", rollup.metricName());
        Assertions.assertEquals(1000L, rollup.windowStartMs());
        Assertions.assertEquals(2000L, rollup.windowEndMs());
        Assertions.assertEquals(50.5, rollup.totalValue());
        Assertions.assertEquals(5L, rollup.pointCount());
    }

    @Test
    public void testWindowRollupWithZeroValues() {
        WindowRollup rollup = new WindowRollup("empty", 0L, 60000L, 0.0, 0L);
        
        Assertions.assertEquals(0.0, rollup.totalValue());
        Assertions.assertEquals(0L, rollup.pointCount());
        Assertions.assertEquals(0L, rollup.windowStartMs());
    }

    @Test
    public void testWindowRollupNegativeValues() {
        // The class does not explicitly forbid negative values in the constructor,
        // so we verify it stores them correctly as per the current implementation.
        WindowRollup rollup = new WindowRollup("neg", -1000L, -500L, -10.0, 1L);
        
        Assertions.assertEquals(-10.0, rollup.totalValue());
        Assertions.assertEquals(-1000L, rollup.windowStartMs());
        Assertions.assertEquals(-500L, rollup.windowEndMs());
    }
}
