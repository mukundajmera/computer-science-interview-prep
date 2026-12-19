import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;

public class IntervalTreeNodeTest {

    @Test
    public void testIntervalTreeNodeInitialization() {
        Interval interval = new Interval(10, 20);
        Meeting meeting = new Meeting("M1", "Test Meeting", interval, new ArrayList<>(), null);
        IntervalTreeNode node = new IntervalTreeNode(meeting);

        Assertions.assertEquals(meeting, node.getMeeting());
        Assertions.assertEquals(interval, node.getInterval());
        Assertions.assertEquals(20, node.getMaxEnd());
    }

    @Test
    public void testSettersAndGetters() {
        Meeting m1 = new Meeting("M1", "M1", new Interval(10, 20), new ArrayList<>(), null);
        Meeting m2 = new Meeting("M2", "M2", new Interval(30, 40), new ArrayList<>(), null);
        
        IntervalTreeNode node = new IntervalTreeNode(m1);
        IntervalTreeNode leftChild = new IntervalTreeNode(m2);
        
        node.setLeft(leftChild);
        node.setMaxEnd(50);
        
        Assertions.assertEquals(leftChild, node.getLeft());
        Assertions.assertEquals(50, node.getMaxEnd());
        Assertions.assertNull(node.getRight());
    }

    @Test
    public void testInvalidIntervalThrowsException() {
        // Testing the dependency Interval's constructor via the node creation
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(20, 10);
        });
    }
}
