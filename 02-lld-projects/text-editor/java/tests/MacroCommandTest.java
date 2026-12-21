import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class MacroCommandTest {

    @Test
    public void testMacroCommandExecutesAndUndoesMultipleCommands() {
        MementoBuffer buffer = new MementoBuffer();
        List<Command> commands = new ArrayList<>();
        commands.add(new InsertCommand(buffer, 1, "Line 1"));
        commands.add(new InsertCommand(buffer, 2, "Line 2"));
        
        MacroCommand macro = new MacroCommand(commands);
        macro.execute();
        
        Assertions.assertEquals(2, buffer.getAll().size());
        Assertions.assertEquals("Line 1", buffer.getAll().get(0));
        
        macro.undo();
        Assertions.assertEquals(0, buffer.getAll().size());
    }

    @Test
    public void testMacroCommandWithEmptyListDoesNothing() {
        MementoBuffer buffer = new MementoBuffer();
        List<Command> commands = new ArrayList<>();
        
        MacroCommand macro = new MacroCommand(commands);
        macro.execute();
        Assertions.assertEquals(0, buffer.getAll().size());
        
        macro.undo();
        Assertions.assertEquals(0, buffer.getAll().size());
    }

    @Test
    public void testMacroCommandRejectsNullListInConstructor() {
        List<Command> commands = null;
        Assertions.assertThrows(NullPointerException.class, () -> {
            new MacroCommand(commands);
        });
    }
}
