/**
 * Memento Pattern - v1 smoke tests without external test dependencies.
 */
class MementoTest {
    public static void main(String[] args) {
        testSaveRestore();
        testUndoRedo();
        testEmptyHistory();
        System.out.println("MementoTest: all passed");
    }

    private static void testSaveRestore() {
        TextEditor editor = new TextEditor();
        editor.type("Hello");
        EditorMemento saved = editor.save();
        editor.type(" World");
        editor.restore(saved);
        check("Hello".equals(editor.getContent()), "restore should bring back saved text");
    }

    private static void testUndoRedo() {
        TextEditor editor = new TextEditor();
        History history = new History();
        history.push(editor.save());
        editor.type("Hi");
        history.push(editor.save());
        editor.restore(history.undo());
        check("".equals(editor.getContent()), "undo should return to empty");
        editor.restore(history.redo());
        check("Hi".equals(editor.getContent()), "redo should return to Hi");
    }

    private static void testEmptyHistory() {
        History history = new History();
        check(history.undo() == null, "undo on empty history is null");
        check(history.redo() == null, "redo on empty history is null");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
