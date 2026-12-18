import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class PartitionTest {

    @Test
    public void testAppendAndReadNormalCase() {
        Partition partition = new Partition(1);
        Message m1 = partition.append("id1", "topic", "payload1", "key1", 1000L);
        Message m2 = partition.append("id2", "topic", "payload2", "key2", 1001L);

        Assertions.assertEquals(2, partition.size());
        List<Message> read = partition.readFrom(0);
        Assertions.assertEquals(2, read.size());
        Assertions.assertEquals("id1", read.get(0).getId());
        Assertions.assertEquals("id2", read.get(1).getId());
    }

    @Test
    public void testReadFromEmptyOrBoundary() {
        Partition partition = new Partition(0);
        
        // Read from empty
        List<Message> empty = partition.readFrom(0);
        Assertions.assertEquals(0, empty.size());

        // Read from offset beyond size
        partition.append("id1", "topic", "payload", null, 100L);
        List<Message> outOfBounds = partition.readFrom(5);
        Assertions.assertEquals(0, outOfBounds.size());
    }

    @Test
    public void testNegativeInputsThrowException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Partition(-1);
        });
        
        Partition partition = new Partition(0);
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            partition.readFrom(-1);
        });
    }
}
