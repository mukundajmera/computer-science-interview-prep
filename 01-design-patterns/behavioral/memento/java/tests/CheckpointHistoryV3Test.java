/**
 * Memento Pattern - v3 checkpoint and transaction tests without external test dependencies.
 */
class CheckpointHistoryV3Test {
    public static void main(String[] args) {
        testRollback();
        testCommitUndoRedo();
        testRestoreCheckpoint();
        testMisuseThrows();
        System.out.println("CheckpointHistoryV3Test: all passed");
    }

    private static CheckpointHistory setUp(TransactionalTextEditor editor) {
        CheckpointHistory history = new CheckpointHistory(editor);
        history.snapshot("empty");
        editor.type("Draft");
        history.snapshot("draft");
        history.saveCheckpoint("approved-draft");
        return history;
    }

    private static void testRollback() {
        TransactionalTextEditor editor = new TransactionalTextEditor();
        CheckpointHistory history = setUp(editor);
        history.beginTransaction("risky rewrite");
        editor.type(" unsafe");
        history.rollbackTransaction();
        equal("Draft", editor.getContent());
    }

    private static void testCommitUndoRedo() {
        TransactionalTextEditor editor = new TransactionalTextEditor();
        CheckpointHistory history = setUp(editor);
        history.beginTransaction("publish edit");
        editor.type(" v2");
        history.commitTransaction("published");
        equal("Draft v2", editor.getContent());
        history.undo();
        equal("Draft", editor.getContent());
        history.redo();
        equal("Draft v2", editor.getContent());
    }

    private static void testRestoreCheckpoint() {
        TransactionalTextEditor editor = new TransactionalTextEditor();
        CheckpointHistory history = setUp(editor);
        editor.type(" more");
        history.restoreCheckpoint("approved-draft");
        equal("Draft", editor.getContent());
    }

    private static void testMisuseThrows() {
        TransactionalTextEditor editor = new TransactionalTextEditor();
        final CheckpointHistory history = setUp(editor);
        expectThrows(IllegalArgumentException.class, new Runnable() {
            public void run() { history.restoreCheckpoint("missing"); }
        });
        expectThrows(IllegalStateException.class, new Runnable() {
            public void run() { history.rollbackTransaction(); }
        });
        expectThrows(IllegalStateException.class, new Runnable() {
            public void run() { history.commitTransaction("nothing open"); }
        });
        history.beginTransaction("first");
        expectThrows(IllegalStateException.class, new Runnable() {
            public void run() { history.beginTransaction("second"); }
        });
    }

    private static void expectThrows(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (type.isInstance(e)) {
                return;
            }
            throw new AssertionError("wrong exception " + e);
        }
        throw new AssertionError("expected " + type.getSimpleName());
    }

    private static void equal(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }
}
