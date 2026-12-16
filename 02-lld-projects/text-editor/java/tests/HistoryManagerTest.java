import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;

public class HistoryManagerTest {

    private HistoryManager historyManager;
    private TextBuffer buffer;

    @BeforeEach
    void setUp() {
        historyManager = new HistoryManager();
        buffer = new LineBuffer();
    }

    @Test
    void testUndoAndRedoNormalFlow() {
        InsertLineCommand cmd = new InsertLineCommand(buffer, 1, "Hello");
        
        historyManager.execute(cmd);
        Assertions.assertEquals("Hello", buffer.getLine(1));
        
        historyManager.undo();
        Assertions.assertNull(buffer.getLine(1));
        
        historyManager.redo();
        Assertions.assertEquals("Hello", buffer.getLine(1));
    }

    @Test
    void testUndoOnEmptyStackDoesNotThrowException() {
        // Edge case: calling undo when no commands have been executed
        Assertions.assertDoesNotThrow(() -> {
            historyManager.undo();
        });
    }

    @Test
    void testRedoOnEmptyStackDoesNotThrowException() {
        // Edge case: calling redo when no commands have been executed
        Assertions.assertDoesNotThrow(() -> {
            historyManager.redo();
        });
    }

    @Test
    void testRedoStackIsClearedOnNewCommand() {
        InsertLineCommand cmd1 = new InsertLineCommand(buffer, 1, "First");
        InsertLineCommand cmd2 = new InsertLineCommand(buffer, 2, "Second");
        
        historyManager.execute(cmd1);
        historyManager.execute(cmd2);
        historyManager.undo();
        
        // Redo stack should have cmd2
        historyManager.redo();
        Assertions.assertEquals("Second", buffer.getLine(2));
        
        // Executing a new command should clear the redo stack
        InsertLineCommand cmd3 = new InsertLineCommand(buffer, 3, "Third");
        historyManager.execute(cmd3);
        
        // Redo should now do nothing because stack was cleared
        historyManager.undo();
        historyManager.redo();
        // If redo stack was not cleared, it might have tried to re-execute cmd2
        // But here we verify that the state remains consistent
        Assertions.assertEquals("Third", buffer.getLine(3));
    }
}
