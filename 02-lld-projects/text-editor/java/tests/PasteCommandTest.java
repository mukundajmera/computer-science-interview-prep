import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PasteCommandTest {

    @Test
    public void testPasteCommandInsertsContentCorrectly() {
        TextBuffer buffer = new LineBuffer();
        List<String> content = Arrays.asList("A", "B");
        PasteCommand command = new PasteCommand(buffer, 1, content);
        
        command.execute();
        
        List<String> result = buffer.getAll();
        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("A", result.get(0));
        Assertions.assertEquals("B", result.get(1));
    }

    @Test
    public void testPasteCommandUndoRemovesPastedContent() {
        TextBuffer buffer = new LineBuffer();
        buffer.insert(1, "Existing");
        List<String> content = Arrays.asList("New");
        PasteCommand command = new PasteCommand(buffer, 2, content);
        
        command.execute();
        command.undo();
        
        List<String> result = buffer.getAll();
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("Existing", result.get(0));
    }

    @Test
    public void testPasteCommandWithNullContentDoesNothing() {
        TextBuffer buffer = new LineBuffer();
        PasteCommand command = new PasteCommand(buffer, 1, null);
        
        // Should not throw exception
        command.execute();
        
        Assertions.assertEquals(0, buffer.getAll().size());
        
        // Undo should also handle null gracefully
        command.undo();
        Assertions.assertEquals(0, buffer.getAll().size());
    }
}
