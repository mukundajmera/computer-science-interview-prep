import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.List;

public class CircularRingBufferReplayStoreTest {

    @Test
    public void testAddAndReplayNormalCase() {
        CircularRingBufferReplayStore store = new CircularRingBufferReplayStore(10);
        store.addComment("stream1", "msg1");
        store.addComment("stream1", "msg2");

        List<String> result = store.replay("stream1", null, 5);

        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("msg1", result.get(0));
        Assertions.assertEquals("msg2", result.get(1));
    }

    @Test
    public void testReplayEmptyStreamReturnsEmptyList() {
        CircularRingBufferReplayStore store = new CircularRingBufferReplayStore(10);
        
        List<String> result = store.replay("nonExistent", null, 5);
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals(0, result.size());
    }

    @Test
    public void testReplayWithInvalidCursorFormat() {
        CircularRingBufferReplayStore store = new CircularRingBufferReplayStore(10);
        store.addComment("stream1", "msg1");

        // The implementation catches NumberFormatException and treats it as cursor = 0
        // This verifies that the system doesn't crash on bad input
        List<String> result = store.replay("stream1", "invalid-cursor", 5);
        
        Assertions.assertFalse(result.isEmpty());
        Assertions.assertEquals("msg1", result.get(0));
    }
}
