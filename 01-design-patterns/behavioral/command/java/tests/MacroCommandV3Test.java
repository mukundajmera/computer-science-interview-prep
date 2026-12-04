/**
 * Command Pattern - v3 advanced tests: transactional macro commands.
 */

import java.util.*;

public class MacroCommandV3Test {

    public static void main(String[] args) {
        MacroCommandV3Test test = new MacroCommandV3Test();
        test.macroExecutesAllStepsInOrder();
        test.macroUndoReversesSteps();
        test.failedMacroRollsBackCompletedSteps();
        test.undoAfterRolledBackFailureIsANoop();
        System.out.println("All tests passed.");
    }

    private void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private MacroCommand publishDraft(TextDocument document) {
        return new MacroCommand(
            "publish draft",
            Arrays.asList(
                new AppendLineCommand(document, "title"),
                new AppendLineCommand(document, "body"),
                new ReplaceTextCommand(document, "body", "final body")
            )
        );
    }

    private void macroExecutesAllStepsInOrder() {
        TextDocument document = new TextDocument();
        publishDraft(document).execute();
        assertEquals("title\nfinal body", document.getContent());
    }

    private void macroUndoReversesSteps() {
        TextDocument document = new TextDocument();
        MacroCommand macro = publishDraft(document);
        macro.execute();
        macro.undo();
        assertEquals("", document.getContent());
    }

    private void failedMacroRollsBackCompletedSteps() {
        TextDocument document = new TextDocument();
        MacroCommand macro = new MacroCommand(
            "unsafe publish",
            Arrays.asList(
                new AppendLineCommand(document, "draft"),
                new FailingCommand("storage unavailable")
            )
        );

        try {
            macro.execute();
            throw new AssertionError("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            // Expected
        }
        assertEquals("", document.getContent());
    }

    private void undoAfterRolledBackFailureIsANoop() {
        // Rollback clears the executed list, so a later undo changes nothing.
        TextDocument document = new TextDocument();
        MacroCommand macro = new MacroCommand(
            "unsafe publish",
            Arrays.asList(
                new AppendLineCommand(document, "draft"),
                new FailingCommand("storage unavailable")
            )
        );

        try {
            macro.execute();
            throw new AssertionError("Expected IllegalStateException");
        } catch (IllegalStateException e) {
            // Expected
        }
        macro.undo(); // already rolled back; must not corrupt the document
        assertEquals("", document.getContent());
    }
}
