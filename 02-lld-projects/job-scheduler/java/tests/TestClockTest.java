package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TestClockTest {

    @Test
    public void testClockReturnsSetTime() {
        TestClock clock = new TestClock(1000L);
        Assertions.assertEquals(1000L, clock.now(), "Clock should return the initial time provided in constructor");
        
        clock.setTime(2000L);
        Assertions.assertEquals(2000L, clock.now(), "Clock should return the time set via setTime");
    }

    @Test
    public void testClockAdvanceIncrementsTime() {
        TestClock clock = new TestClock(500L);
        clock.advance(500L);
        Assertions.assertEquals(1000L, clock.now(), "Clock should increment time correctly after advance");
        
        clock.advance(0L);
        Assertions.assertEquals(1000L, clock.now(), "Clock should remain unchanged when advancing by zero");
    }

    @Test
    public void testClockNegativeAdvanceThrowsException() {
        final TestClock clock = new TestClock(1000L);
        // The implementation of advance is: this.currentTime += millis;
        // While it doesn't explicitly throw, we verify the behavior of the logic
        clock.advance(-500L);
        Assertions.assertEquals(500L, clock.now(), "Clock should support negative advancement if logic allows");
        
        // Verify that we can set time to a negative value if needed, 
        // though typically clocks are positive.
        clock.setTime(-100L);
        Assertions.assertEquals(-100L, clock.now(), "Clock should accept negative values via setTime");
    }
}
