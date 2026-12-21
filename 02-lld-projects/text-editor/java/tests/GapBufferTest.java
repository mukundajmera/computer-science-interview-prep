import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class GapBufferTest {

    @Test
    public void testInsertAndGetAllNormalCase() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");
        gb.insert(1, "B");
        gb.insert(1, "C");
        
        List<String> result = gb.getAll();
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals("A", result.get(0));
        Assertions.assertEquals("C", result.get(1));
        Assertions.assertEquals("B", result.get(2));
    }

    @Test
    public void testInsertAtBoundaryAndEmptyBuffer() {
        GapBuffer gb = new GapBuffer(2);
        // Test insertion into empty buffer
        gb.insert(0, "First");
        // Test insertion beyond current logical length (should clamp to end)
        gb.insert(100, "Second");
        
        List<String> result = gb.getAll();
        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("First", result.get(0));
        Assertions.assertEquals("Second", result.get(1));
    }

    @Test
    public void testDeleteOutOfBoundsDoesNotThrow() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "Keep");
        
        // The delete method in GapBuffer handles out of bounds by returning silently
        // We verify that the state remains consistent after an invalid delete call
        Assertions.assertDoesNotThrow(() -> {
            gb.delete(-1);
            gb.delete(10);
        });
        
        List<String> result = gb.getAll();
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("Keep", result.get(0));
    }
}
