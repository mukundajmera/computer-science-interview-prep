import java.util.Arrays;

/**
 * Memento Pattern - v2 bounded history tests without external test dependencies.
 */
class BoundedHistoryV2Test {
    public static void main(String[] args) {
        testBoundedHistory();
        testPushClearsRedo();
        testInvalidSizeAndEmptyHistory();
        System.out.println("BoundedHistoryV2Test: all passed");
    }

    private static void testBoundedHistory() {
        VersionedTextEditor editor = new VersionedTextEditor();
        BoundedEditorHistory history = new BoundedEditorHistory(3);
        history.push(editor.save("empty"));
        editor.type("Hello");
        history.push(editor.save("greeting"));
        editor.type(" World");
        history.push(editor.save("subject"));
        editor.delete();
        history.push(editor.save("trimmed"));
        equal(Arrays.asList("greeting", "subject", "trimmed").toString(), history.labels().toString());

        editor.restore(history.undo());
        equal("Hello World", editor.getContent());
        editor.restore(history.undo());
        equal("Hello", editor.getContent());
        editor.restore(history.undo());
        equal("Hello", editor.getContent());
        editor.restore(history.redo());
        equal("Hello World", editor.getContent());
    }

    private static void testPushClearsRedo() {
        VersionedTextEditor editor = new VersionedTextEditor();
        BoundedEditorHistory history = new BoundedEditorHistory(5);
        history.push(editor.save("a"));
        editor.type("x");
        history.push(editor.save("b"));
        history.undo();
        history.push(editor.save("c"));
        if (history.redo() != null) {
            throw new AssertionError("redo should be empty after a new push");
        }
    }

    private static void testInvalidSizeAndEmptyHistory() {
        boolean thrown = false;
        try {
            new BoundedEditorHistory(0);
        } catch (IllegalArgumentException expected) {
            thrown = true;
        }
        if (!thrown) {
            throw new AssertionError("size 0 should be rejected");
        }
        BoundedEditorHistory history = new BoundedEditorHistory(2);
        if (history.undo() != null || history.redo() != null) {
            throw new AssertionError("empty history returns null");
        }
        equal("[]", history.labels().toString());
    }

    private static void equal(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }
}
