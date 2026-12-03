/**
 * Command Pattern - v2 variant tests: text editor with undo/redo history.
 */

import java.util.*;

public class TextEditorV2Test {

    public static void main(String[] args) {
        TextEditorV2Test test = new TextEditorV2Test();
        test.insertAndDeleteRoundtrip();
        test.newExecuteClearsRedoStack();
        test.undoOnEmptyHistoryIsANoop();
        test.outOfBoundsEditThrows();
        System.out.println("All tests passed.");
    }

    private void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private void insertAndDeleteRoundtrip() {
        TextEditor editor = new TextEditor();
        CommandHistory history = new CommandHistory();

        history.execute(new InsertTextCommand(editor, "hello"));
        history.execute(new InsertTextCommand(editor, " world"));
        history.execute(new DeleteTextCommand(editor, 5, 6));

        assertEquals("hello", editor.getContent());
        history.undo();
        assertEquals("hello world", editor.getContent());
        history.undo();
        assertEquals("hello", editor.getContent());
        history.redo();
        assertEquals("hello world", editor.getContent());
    }

    private void newExecuteClearsRedoStack() {
        // A fresh edit invalidates redo history, like a real editor.
        TextEditor editor = new TextEditor();
        CommandHistory history = new CommandHistory();

        history.execute(new InsertTextCommand(editor, "a"));
        history.undo();
        assertEquals("", editor.getContent());

        history.execute(new InsertTextCommand(editor, "b"));
        history.redo(); // must be a no-op: the redo stack was cleared
        assertEquals("b", editor.getContent());
    }

    private void undoOnEmptyHistoryIsANoop() {
        // Undoing with nothing left must not throw or change content.
        TextEditor editor = new TextEditor();
        CommandHistory history = new CommandHistory();
        history.execute(new InsertTextCommand(editor, "x"));

        history.undo();
        history.undo();
        assertEquals("", editor.getContent());
    }

    private void outOfBoundsEditThrows() {
        // Inserts and deletes outside the content bounds raise IllegalArgumentException.
        TextEditor editor = new TextEditor();
        CommandHistory history = new CommandHistory();

        try {
            history.execute(new InsertTextCommand(editor, "x", 5));
            throw new AssertionError("Expected IllegalArgumentException for insert");
        } catch (IllegalArgumentException e) {
            // Expected
        }
        try {
            history.execute(new DeleteTextCommand(editor, 0, 1));
            throw new AssertionError("Expected IllegalArgumentException for delete");
        } catch (IllegalArgumentException e) {
            // Expected
        }
        assertEquals("", editor.getContent());
    }
}
