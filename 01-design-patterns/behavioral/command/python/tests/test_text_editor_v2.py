"""Tests for the v2-variant text editor commands with undo/redo history."""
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


text_editor_v2 = load_module("text_editor_v2", "python/v2-variant/text_editor.py")


class TestTextEditorCommands(unittest.TestCase):
    def test_insert_and_delete_roundtrip(self):
        """Editor commands encapsulate reversible text changes."""
        editor = text_editor_v2.TextEditor()
        history = text_editor_v2.CommandHistory()

        history.execute(text_editor_v2.InsertTextCommand(editor, "hello"))
        history.execute(text_editor_v2.InsertTextCommand(editor, " world"))
        history.execute(text_editor_v2.DeleteTextCommand(editor, 5, 6))

        self.assertEqual(editor.content, "hello")
        history.undo()
        self.assertEqual(editor.content, "hello world")
        history.undo()
        self.assertEqual(editor.content, "hello")
        history.redo()
        self.assertEqual(editor.content, "hello world")

    def test_new_execute_clears_the_redo_stack(self):
        """A fresh edit invalidates redo history, like a real editor."""
        editor = text_editor_v2.TextEditor()
        history = text_editor_v2.CommandHistory()

        history.execute(text_editor_v2.InsertTextCommand(editor, "a"))
        history.undo()
        self.assertEqual(editor.content, "")

        history.execute(text_editor_v2.InsertTextCommand(editor, "b"))
        history.redo()  # must be a no-op: the redo stack was cleared
        self.assertEqual(editor.content, "b")

    def test_undo_on_empty_history_is_a_noop(self):
        """Undoing with nothing executed must not throw or change content."""
        editor = text_editor_v2.TextEditor()
        history = text_editor_v2.CommandHistory()
        history.execute(text_editor_v2.InsertTextCommand(editor, "x"))

        history.undo()
        history.undo()  # nothing left to undo
        self.assertEqual(editor.content, "")

    def test_out_of_bounds_edit_raises(self):
        """Inserts and deletes outside the content bounds raise ValueError."""
        editor = text_editor_v2.TextEditor()
        history = text_editor_v2.CommandHistory()

        with self.assertRaises(ValueError):
            history.execute(text_editor_v2.InsertTextCommand(editor, "x", 5))
        with self.assertRaises(ValueError):
            history.execute(text_editor_v2.DeleteTextCommand(editor, 0, 1))
        self.assertEqual(editor.content, "")


if __name__ == "__main__":
    unittest.main()
