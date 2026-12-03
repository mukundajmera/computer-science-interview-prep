"""Tests for the v3-advanced transactional macro commands."""
import importlib.util
from pathlib import Path
import unittest


PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, relative_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / relative_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


macro_commands_v3 = load_module("macro_commands_v3", "python/v3-advanced/macro_commands.py")


class TestMacroCommands(unittest.TestCase):
    def test_macro_executes_all_steps_in_order(self):
        """A macro command runs its steps as one command."""
        document = macro_commands_v3.TextDocument()
        macro = macro_commands_v3.MacroCommand(
            "publish draft",
            [
                macro_commands_v3.AppendLineCommand(document, "title"),
                macro_commands_v3.AppendLineCommand(document, "body"),
                macro_commands_v3.ReplaceTextCommand(document, "body", "final body"),
            ],
        )

        macro.execute()
        self.assertEqual(document.content, "title\nfinal body")

    def test_macro_undo_reverses_steps(self):
        """Undoing a macro restores the document from before it ran."""
        document = macro_commands_v3.TextDocument()
        macro = macro_commands_v3.MacroCommand(
            "publish draft",
            [
                macro_commands_v3.AppendLineCommand(document, "title"),
                macro_commands_v3.AppendLineCommand(document, "body"),
                macro_commands_v3.ReplaceTextCommand(document, "body", "final body"),
            ],
        )

        macro.execute()
        macro.undo()
        self.assertEqual(document.content, "")

    def test_failed_macro_rolls_back_completed_steps(self):
        """A step failure undoes the steps that already ran, then re-raises."""
        document = macro_commands_v3.TextDocument()
        macro = macro_commands_v3.MacroCommand(
            "unsafe publish",
            [
                macro_commands_v3.AppendLineCommand(document, "draft"),
                macro_commands_v3.FailingCommand("storage unavailable"),
            ],
        )

        with self.assertRaises(RuntimeError):
            macro.execute()

        self.assertEqual(document.content, "")

    def test_undo_after_rolled_back_failure_is_a_noop(self):
        """Rollback clears the executed list, so a later undo changes nothing."""
        document = macro_commands_v3.TextDocument()
        macro = macro_commands_v3.MacroCommand(
            "unsafe publish",
            [
                macro_commands_v3.AppendLineCommand(document, "draft"),
                macro_commands_v3.FailingCommand("storage unavailable"),
            ],
        )

        with self.assertRaises(RuntimeError):
            macro.execute()
        macro.undo()  # already rolled back; must not corrupt the document
        self.assertEqual(document.content, "")


if __name__ == "__main__":
    unittest.main()
