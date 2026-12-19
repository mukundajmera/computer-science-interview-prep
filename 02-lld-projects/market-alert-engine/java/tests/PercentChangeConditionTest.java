import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PercentChangeConditionTest {

    @Test
    public void testPercentChangeExceedsThreshold() {
        // 5% threshold, 1000ms window
        PercentChangeCondition condition = new PercentChangeCondition(5.0, 1000);
        
        // First tick
        condition.evaluate(new Tick("AAPL", 100.0, 10, 1000));
        // Second tick: 106.0 is 6% increase from 100.0
        boolean result = condition.evaluate(new Tick("AAPL", 106.0, 10, 1500));
        
        Assertions.assertTrue(result, "Condition should return true when change exceeds 5%");
    }

    @Test
    public void testInsufficientDataReturnsFalse() {
        PercentChangeCondition condition = new PercentChangeCondition(5.0, 1000);
        
        // Only one tick provided
        boolean result = condition.evaluate(new Tick("GOOG", 100.0, 10, 1000));
        
        Assertions.assertFalse(result, "Condition should return false when there is only one tick in history");
    }

    @Test
    public void testOldTicksAreEvictedFromWindow() {
        PercentChangeCondition condition = new PercentChangeCondition(1.0, 1000);
        
        // Tick at t=1000
        condition.evaluate(new Tick("MSFT", 100.0, 10, 1000));
        // Tick at t=2500 (previous tick is outside 1000ms window)
        // The window effectively resets, so we only have one tick now
        boolean result = condition.evaluate(new Tick("MSFT", 110.0, 10, 2500));
        
        Assertions.assertFalse(result, "Condition should return false because the old tick was evicted");
    }
}
