import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class BenchmarkTest {

    @Test
    public void testGapBufferInsertAndGetAll() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "A");
        gb.insert(1, "B");
        List<String> result = gb.getAll();
        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("A", result.get(0));
        Assertions.assertEquals("B", result.get(1));
    }

    @Test
    public void testGapBufferEdgeCaseEmptyInsert() {
        GapBuffer gb = new GapBuffer(2);
        // Inserting at index 0 into empty buffer
        gb.insert(0, "First");
        List<String> result = gb.getAll();
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("First", result.get(0));
    }

    @Test
    public void testGapBufferDeleteOutOfBounds() {
        GapBuffer gb = new GapBuffer(5);
        gb.insert(0, "Data");
        // The delete method in GapBuffer returns silently if index is out of bounds
        // We verify that the state remains unchanged after an invalid delete
        gb.delete(99);
        List<String> result = gb.getAll();
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("Data", result.get(0));
    }
}
