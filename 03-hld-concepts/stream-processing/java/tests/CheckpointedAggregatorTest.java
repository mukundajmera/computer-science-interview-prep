import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class CheckpointedAggregatorTest {

    @Test
    public void testNormalAggregationFlow() {
        CheckpointedAggregator agg = new CheckpointedAggregator(10);
        
        String res1 = agg.processEvent("id1", 5, 10.0);
        String res2 = agg.processEvent("id2", 8, 20.0);
        
        Assertions.assertEquals("counted", res1);
        Assertions.assertEquals("counted", res2);
        Assertions.assertEquals(1, agg.openWindowCount());
        Assertions.assertEquals(2, agg.trackedIdCount());
        
        List<CheckpointedAggregator.WindowTotal> closed = agg.advanceWatermark(20);
        Assertions.assertEquals(1, closed.size());
        Assertions.assertEquals(30.0, closed.get(0).total);
    }

    @Test
    public void testDuplicateAndLateEvents() {
        CheckpointedAggregator agg = new CheckpointedAggregator(10, 0);
        
        agg.processEvent("id1", 5, 10.0);
        String resDup = agg.processEvent("id1", 5, 10.0);
        Assertions.assertEquals("duplicate", resDup);
        
        agg.advanceWatermark(20);
        String resLate = agg.processEvent("id2", 5, 10.0);
        Assertions.assertEquals("late", resLate);
    }

    @Test
    public void testConstructorValidation() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CheckpointedAggregator(0, 0);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CheckpointedAggregator(10, -1);
        });
    }
}
