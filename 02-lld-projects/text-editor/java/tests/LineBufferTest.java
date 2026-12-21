import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class LineBufferTest {

    @Test
    public void testInsertAndReplaceLines() {
        LineBuffer buffer = new LineBuffer();
        buffer.insert(1, "Hello");
        buffer.insert(2, "World");
        buffer.replace(1, "Hi");
        
        List<String> lines = buffer.getAll();
        Assertions.assertEquals(2, lines.size());
        Assertions.assertEquals("Hi", lines.get(0));
        Assertions.assertEquals("World", lines.get(1));
    }

    @Test
    public void testDeleteFromEmptyBufferDoesNotThrow() {
        LineBuffer buffer = new LineBuffer();
        // The implementation checks index bounds, so deleting from empty should be safe
        Assertions.assertDoesNotThrow(() -> buffer.delete(1));
        Assertions.assertEquals(0, buffer.getAll().size());
    }

    @Test
    public void testInsertOutOfBoundsAppendsToEnd() {
        LineBuffer buffer = new LineBuffer();
        buffer.insert(1, "First");
        // Inserting at line 100 (out of bounds) should append to the end
        buffer.insert(100, "Last");
        
        List<String> lines = buffer.getAll();
        Assertions.assertEquals(2, lines.size());
        Assertions.assertEquals("First", lines.get(0));
        Assertions.assertEquals("Last", lines.get(1));
    }
}
