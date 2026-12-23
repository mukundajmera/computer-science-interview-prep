import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class SessionWindowAggregatorTest {

    @Test
    public void testNormalSessionAggregation() {
        SessionWindowAggregator agg = new SessionWindowAggregator(5);
        // Events at 1 and 3 are within gap 5, should form one session [1, 8)
        agg.processEvent("user-1", 1);
        agg.processEvent("user-1", 3);
        
        List<SessionWindowAggregator.SessionResult> results = agg.advanceWatermark(10);
        
        Assertions.assertEquals(1, results.size());
        Assertions.assertEquals("user-1", results.get(0).key);
        Assertions.assertEquals(1L, results.get(0).start);
        Assertions.assertEquals(8L, results.get(0).end);
        Assertions.assertEquals(2L, results.get(0).count);
    }

    @Test
    public void testDroppedEventDueToLateness() {
        SessionWindowAggregator agg = new SessionWindowAggregator(5, 2);
        agg.advanceWatermark(10);
        
        // Watermark is 10, allowed lateness is 2. Threshold is 8.
        // Event at 7 is too late (7 < 10 - 2).
        boolean processed = agg.processEvent("user-1", 7);
        
        Assertions.assertEquals(false, processed);
        Assertions.assertEquals(0, agg.openSessionCount());
    }

    @Test
    public void testInvalidConstructorArguments() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new SessionWindowAggregator(0, 0);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new SessionWindowAggregator(5, -1);
        });
    }
}
