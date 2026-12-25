import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class OneTimeTriggerTest {

    @Test
    public void testNextFireTimeReturnsCorrectValue() {
        long fireAt = 500L;
        OneTimeTrigger trigger = new OneTimeTrigger(fireAt);
        
        // Should return fireAt if afterMs is before fireAt
        Long nextFire = trigger.nextFireTime(100L);
        Assertions.assertEquals(Long.valueOf(500L), nextFire);
        
        // Should return null if afterMs is equal to or after fireAt
        Assertions.assertNull(trigger.nextFireTime(500L));
        Assertions.assertNull(trigger.nextFireTime(600L));
    }

    @Test
    public void testZeroBoundaryInput() {
        OneTimeTrigger trigger = new OneTimeTrigger(0L);
        
        // At 0, it should not fire for any time >= 0
        Assertions.assertNull(trigger.nextFireTime(0L));
        Assertions.assertNull(trigger.nextFireTime(10L));
        
        // Should return 0 if checked before 0
        Assertions.assertEquals(Long.valueOf(0L), trigger.nextFireTime(-1L));
    }

    @Test
    public void testConstructorRejectsNegativeTime() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new OneTimeTrigger(-1L);
        });
    }

    @Test
    public void testTriggerProperties() {
        OneTimeTrigger trigger = new OneTimeTrigger(100L);
        Assertions.assertFalse(trigger.isRecurring());
        Assertions.assertEquals("OneTimeTrigger:fireAtMs=100", trigger.describe());
    }
}
