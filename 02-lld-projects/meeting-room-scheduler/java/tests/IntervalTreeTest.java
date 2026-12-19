import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class IntervalTreeTest {

    @Test
    public void testInsertAndOverlapDetection() {
        IntervalTree tree = new IntervalTree();
        Meeting m1 = new Meeting("M1", "Test", new Interval(10, 20), new ArrayList<>(), null);
        tree.insert(m1);

        Assertions.assertTrue(tree.hasOverlap(new Interval(15, 25)));
        Assertions.assertFalse(tree.hasOverlap(new Interval(20, 30)));
        Assertions.assertEquals(1, tree.getAllMeetings().size());
    }

    @Test
    public void testEmptyTreeBehavior() {
        IntervalTree tree = new IntervalTree();
        
        Assertions.assertFalse(tree.hasOverlap(new Interval(0, 100)));
        Assertions.assertEquals(0, tree.getAllMeetings().size());
    }

    @Test
    public void testInvalidIntervalThrowsException() {
        // Interval constructor throws IllegalArgumentException if start >= end
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(20, 10);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(10, 10);
        });
    }
}
