import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class DeleteCommandTest {

    @Test
    public void testDeleteCommandExecutesAndUndoesCorrectly() {
        MementoBuffer buffer = new MementoBuffer();
        buffer.insert(1, "Line 1");
        buffer.insert(2, "Line 2");

        DeleteCommand command = new DeleteCommand(buffer, 1);
        command.execute();

        Assertions.assertEquals(1, buffer.getAll().size());
        Assertions.assertEquals("Line 2", buffer.getAll().get(0));

        command.undo();
        Assertions.assertEquals(2, buffer.getAll().size());
        Assertions.assertEquals("Line 1", buffer.getAll().get(0));
    }

    @Test
    public void testDeleteCommandWithInvalidLineNumberDoesNothing() {
        MementoBuffer buffer = new MementoBuffer();
        buffer.insert(1, "Only Line");

        // Line 5 does not exist
        DeleteCommand command = new DeleteCommand(buffer, 5);
        command.execute();

        Assertions.assertEquals(1, buffer.getAll().size());
        Assertions.assertEquals("Only Line", buffer.getAll().get(0));
    }

    @Test
    public void testDeleteCommandOnEmptyBufferDoesNotThrowException() {
        MementoBuffer buffer = new MementoBuffer();
        
        DeleteCommand command = new DeleteCommand(buffer, 1);
        
        // Should not throw any exception when deleting from empty buffer
        Assertions.assertDoesNotThrow(() -> {
            command.execute();
        });
        
        Assertions.assertEquals(0, buffer.getAll().size());
    }
}
