package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class WindowStrategyTest {

    @Test
    public void testGetOverlappingWindowsNormalCase() {
        // Window size 60s, slide 10s. Timestamp 65s.
        // Windows should cover 65s.
        WindowStrategy strategy = new WindowStrategy(60000, 10000);
        List<Long> windows = strategy.getOverlappingWindows(65000);
        
        // Expected windows: 10000, 20000, 30000, 40000, 50000, 60000
        Assertions.assertEquals(6, windows.size());
        Assertions.assertEquals(10000L, windows.get(0));
        Assertions.assertEquals(60000L, windows.get(5));
    }

    @Test
    public void testGetOverlappingWindowsZeroTimestamp() {
        WindowStrategy strategy = new WindowStrategy(60000, 10000);
        List<Long> windows = strategy.getOverlappingWindows(0);
        
        // Should contain at least the window starting at 0 or negative depending on math
        Assertions.assertNotNull(windows);
        Assertions.assertTrue(windows.size() > 0);
    }

    @Test
    public void testGetOverlappingWindowsInvalidConfiguration() {
        // Testing behavior when slide step is zero, which should cause arithmetic exception
        final WindowStrategy strategy = new WindowStrategy(60000, 0);
        Assertions.assertThrows(ArithmeticException.class, () -> {
            strategy.getOverlappingWindows(1000);
        });
    }
}
