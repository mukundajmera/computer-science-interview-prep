import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FixedIntervalTriggerTest {

    @Test
    public void testNextFireTimeCalculatesCorrectIntervals() {
        // Start at 100, interval 50.
        // afterMs = 0 -> should return 100
        // afterMs = 100 -> should return 150
        // afterMs = 120 -> should return 150
        FixedIntervalTrigger trigger = new FixedIntervalTrigger(100, 50);
        
        Assertions.assertEquals(100L, trigger.nextFireTime(0L));
        Assertions.assertEquals(150L, trigger.nextFireTime(100L));
        Assertions.assertEquals(150L, trigger.nextFireTime(120L));
        Assertions.assertEquals(200L, trigger.nextFireTime(150L));
    }

    @Test
    public void testConstructorRejectsInvalidInputs() {
        // intervalMs must be positive
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new FixedIntervalTrigger(100, 0);
        });
        
        // startAtMs must be non-negative
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new FixedIntervalTrigger(-1, 50);
        });
    }

    @Test
    public void testTriggerProperties() {
        FixedIntervalTrigger trigger = new FixedIntervalTrigger(0, 1000);
        
        Assertions.assertTrue(trigger.isRecurring());
        Assertions.assertEquals("FixedIntervalTrigger:start=0,interval=1000", trigger.describe());
    }
}
