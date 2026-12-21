import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ReplaceCommandTest {

    @Test
    public void testReplaceCommandUpdatesTextCorrectly() {
        MementoBuffer buffer = new MementoBuffer();
        buffer.insert(1, "Original");
        
        ReplaceCommand command = new ReplaceCommand(buffer, 1, "Updated");
        command.execute();
        
        Assertions.assertEquals("Updated", buffer.getAll().get(0));
        
        command.undo();
        Assertions.assertEquals("Original", buffer.getAll().get(0));
    }

    @Test
    public void testReplaceCommandWithInvalidLineNumberDoesNothing() {
        MementoBuffer buffer = new MementoBuffer();
        buffer.insert(1, "Line 1");
        
        // Line 5 does not exist
        ReplaceCommand command = new ReplaceCommand(buffer, 5, "Invalid");
        command.execute();
        
        Assertions.assertEquals(1, buffer.getAll().size());
        Assertions.assertEquals("Line 1", buffer.getAll().get(0));
    }

    @Test
    public void testReplaceCommandUndoWithoutExecuteDoesNotThrow() {
        MementoBuffer buffer = new MementoBuffer();
        ReplaceCommand command = new ReplaceCommand(buffer, 1, "New");
        
        // Calling undo before execute should not throw exception
        Assertions.assertDoesNotThrow(() -> {
            command.undo();
        });
    }
}
