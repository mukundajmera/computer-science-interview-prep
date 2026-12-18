import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BoundedPartitionTest {

    @Test
    public void testAppendUnderCapacity() {
        Partition p = new Partition(1);
        BoundedPartition bp = new BoundedPartition(p, 2);
        
        Message m = bp.append("m1", "topic", "payload", "key", 100L);
        
        Assertions.assertNotNull(m);
        Assertions.assertEquals(1, bp.size());
        Assertions.assertEquals(0, bp.getRejectedCount());
    }

    @Test
    public void testAppendRejectionWhenFull() {
        Partition p = new Partition(1);
        BoundedPartition bp = new BoundedPartition(p, 1);
        
        bp.append("m1", "topic", "p1", "k1", 100L);
        Message m2 = bp.append("m2", "topic", "p2", "k2", 200L);
        
        Assertions.assertNull(m2);
        Assertions.assertEquals(1, bp.getRejectedCount());
        Assertions.assertEquals(1, bp.size());
    }

    @Test
    public void testConstructorValidation() {
        Partition p = new Partition(0);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BoundedPartition(null, 10);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new BoundedPartition(p, 0);
        });
    }
}
