import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class InsertCommandTest {

    @Test
    public void testInsertCommandExecutesAndUndoesCorrectly() {
        MementoBuffer buffer = new MementoBuffer();
        InsertCommand command = new InsertCommand(buffer, 1, "Hello World");
        
        command.execute();
        Assertions.assertEquals(1, buffer.getAll().size());
        Assertions.assertEquals("Hello World", buffer.getAll().get(0));
        
        command.undo();
        Assertions.assertEquals(0, buffer.getAll().size());
    }

    @Test
    public void testInsertAtBoundaryPosition() {
        MementoBuffer buffer = new MementoBuffer();
        // Inserting at index 1 (line 1) in empty buffer
        InsertCommand cmd1 = new InsertCommand(buffer, 1, "First");
        cmd1.execute();
        
        // Inserting at index 2 (line 2)
        InsertCommand cmd2 = new InsertCommand(buffer, 2, "Second");
        cmd2.execute();
        
        List<String> lines = buffer.getAll();
        Assertions.assertEquals(2, lines.size());
        Assertions.assertEquals("First", lines.get(0));
        Assertions.assertEquals("Second", lines.get(1));
    }

    @Test
    public void testUndoWithoutExecuteDoesNothing() {
        MementoBuffer buffer = new MementoBuffer();
        InsertCommand command = new InsertCommand(buffer, 1, "Test");
        
        // Calling undo before execute should not throw exception but should not affect buffer
        // The memento is null initially, so it should be safe
        Assertions.assertDoesNotThrow(() -> command.undo());
        Assertions.assertEquals(0, buffer.getAll().size());
    }
}
