import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class DeleteRangeCommandTest {

    @Test
    public void testDeleteRangeNormalCase() {
        TextBuffer buffer = new LineBuffer();
        buffer.insert(1, "Line 1");
        buffer.insert(2, "Line 2");
        buffer.insert(3, "Line 3");

        DeleteRangeCommand command = new DeleteRangeCommand(buffer, 1, 2);
        command.execute();

        List<String> remaining = buffer.getAll();
        Assertions.assertEquals(1, remaining.size());
        Assertions.assertEquals("Line 3", remaining.get(0));

        command.undo();
        List<String> restored = buffer.getAll();
        Assertions.assertEquals(3, restored.size());
        Assertions.assertEquals("Line 1", restored.get(0));
        Assertions.assertEquals("Line 2", restored.get(1));
    }

    @Test
    public void testDeleteRangeEmptyRange() {
        TextBuffer buffer = new LineBuffer();
        buffer.insert(1, "Line 1");

        // Deleting a range that doesn't exist or is invalid
        DeleteRangeCommand command = new DeleteRangeCommand(buffer, 5, 6);
        command.execute();

        List<String> lines = buffer.getAll();
        Assertions.assertEquals(1, lines.size());
        
        command.undo();
        Assertions.assertEquals(1, buffer.getAll().size());
    }

    @Test
    public void testDeleteRangeBoundaryConditions() {
        TextBuffer buffer = new LineBuffer();
        buffer.insert(1, "A");
        buffer.insert(2, "B");

        // Delete range covering the entire buffer
        DeleteRangeCommand command = new DeleteRangeCommand(buffer, 1, 100);
        command.execute();

        Assertions.assertEquals(0, buffer.getAll().size());

        command.undo();
        List<String> restored = buffer.getAll();
        Assertions.assertEquals(2, restored.size());
        Assertions.assertEquals("A", restored.get(0));
        Assertions.assertEquals("B", restored.get(1));
    }
}
