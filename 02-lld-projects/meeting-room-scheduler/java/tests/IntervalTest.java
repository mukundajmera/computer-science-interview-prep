import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class IntervalTest {

    @Test
    public void testIntervalCreationAndGetters() {
        Interval interval = new Interval(100, 200);
        Assertions.assertEquals(100, interval.getStartTime());
        Assertions.assertEquals(200, interval.getEndTime());
        Assertions.assertEquals("[100, 200)", interval.toString());
    }

    @Test
    public void testOverlapsWithDifferentScenarios() {
        Interval base = new Interval(100, 200);
        
        // Overlapping
        Interval overlapping = new Interval(150, 250);
        Assertions.assertTrue(base.overlaps(overlapping), "Intervals should overlap");
        
        // Non-overlapping (before)
        Interval before = new Interval(50, 100);
        Assertions.assertFalse(base.overlaps(before), "Intervals should not overlap");
        
        // Non-overlapping (after)
        Interval after = new Interval(200, 300);
        Assertions.assertFalse(base.overlaps(after), "Intervals should not overlap");
    }

    @Test
    public void testInvalidIntervalThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(200, 100);
        }, "Should throw exception when start time is after end time");

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(100, 100);
        }, "Should throw exception when start time equals end time");
    }
}
