import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v2-realistic partitioned log: per-partition sequential
 * offsets, out-of-range reads, and independent consumer-group offsets.
 */
public class PartitionedLogV2Test {

    @Test
    public void produceAppendsToAddressedPartitionWithSequentialOffsets() {
        Topic topic = new Topic("t", 3);
        assertEquals(0, topic.produce(1, "m0"));
        assertEquals(1, topic.produce(1, "m1"));
        // Other partitions are untouched.
        assertEquals(0, topic.produce(0, "other"));
        assertEquals(2, topic.produce(1, "m2"));
    }

    @Test
    public void readPastEndReturnsNull() {
        Topic topic = new Topic("t", 1);
        topic.produce(0, "only");
        assertNull(topic.partitions.get(0).read(1), "offset at the end should read null");
        assertNull(topic.partitions.get(0).read(99), "offset past the end should read null");
        assertEquals("only", topic.partitions.get(0).read(0));
    }

    @Test
    public void pollAdvancesOffsetOnlyWhenAMessageExists() {
        Topic topic = new Topic("t", 1);
        ConsumerGroup group = new ConsumerGroup(topic, "g");
        // Empty partition: null, offset stays put.
        assertNull(group.poll(0));
        assertNull(group.poll(0));
        topic.produce(0, "first");
        topic.produce(0, "second");
        assertEquals("first", group.poll(0));
        assertEquals("second", group.poll(0));
        assertNull(group.poll(0));
    }

    @Test
    public void consumerGroupsHaveIndependentOffsets() {
        Topic topic = new Topic("t", 1);
        topic.produce(0, "shared");
        ConsumerGroup g1 = new ConsumerGroup(topic, "g1");
        ConsumerGroup g2 = new ConsumerGroup(topic, "g2");
        assertEquals("shared", g1.poll(0));
        assertNull(g1.poll(0));
        // g2 is unaffected by g1's progress.
        assertEquals("shared", g2.poll(0));
    }
}
