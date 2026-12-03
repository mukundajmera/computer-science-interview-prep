import java.util.ArrayList;
import java.util.List;

public class EventBusTest {

    private static void assertEquals(Object expected, Object actual) {
        if (expected == null && actual == null) return;
        if (expected != null && expected.equals(actual)) return;
        throw new RuntimeException("Assertion failed: expected " + expected + " but got " + actual);
    }
    
    private static void assertTrue(boolean condition) {
        if (!condition) {
            throw new RuntimeException("Assertion failed: expected true");
        }
    }
    
    private static void assertNull(Object obj) {
        if (obj != null) {
            throw new RuntimeException("Assertion failed: expected null but got " + obj);
        }
    }

    public static void testTwoPartitionsPollAndCommit() throws Exception {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("test", 2);
        bus.subscribe("g1", "test");
        
        bus.publish("test", "msg1", 0);
        bus.publish("test", "msg2", 1);
        
        assertEquals("msg1", bus.poll("g1", "test", 0));
        assertEquals("msg2", bus.poll("g1", "test", 1));
        
        bus.commitOffset("g1", "test", 0, 1);
        bus.commitOffset("g1", "test", 1, 1);
        System.out.println("testTwoPartitionsPollAndCommit passed.");
    }

    public static void testMultipleGroupsKeepTheirOwnOffsets() throws Exception {
        InMemoryEventBus bus = new InMemoryEventBus();
        bus.createTopic("test", 1);
        bus.subscribe("g1", "test");
        bus.subscribe("g2", "test");
        
        bus.publish("test", "msg1", 0);
        
        assertEquals("msg1", bus.poll("g1", "test", 0));
        assertEquals("msg1", bus.poll("g2", "test", 0));
        
        bus.commitOffset("g1", "test", 0, 1);
        
        assertNull(bus.poll("g1", "test", 0));
        assertEquals("msg1", bus.poll("g2", "test", 0));
        System.out.println("testMultipleGroupsKeepTheirOwnOffsets passed.");
    }

    public static void main(String[] args) throws Exception {
        testTwoPartitionsPollAndCommit();
        testMultipleGroupsKeepTheirOwnOffsets();
    }
}
