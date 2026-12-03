"""Tests for the Memento pattern v2 bounded history."""
import importlib.util
from pathlib import Path
from types import ModuleType
import unittest


PYTHON_DIR = Path(__file__).resolve().parents[1]


def load_module(name: str, relative_path: str) -> ModuleType:
    spec = importlib.util.spec_from_file_location(name, PYTHON_DIR / relative_path)
    if spec is None or spec.loader is None:
        raise ImportError(f"Cannot load {relative_path}")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class TestBoundedHistoryV2(unittest.TestCase):
    def setUp(self) -> None:
        self.v2 = load_module("memento_v2", "v2-variant/memento_demo.py")

    def test_bounded_history_keeps_recent_labeled_snapshots(self) -> None:
        editor = self.v2.TextEditor()
        history = self.v2.BoundedHistory(max_snapshots=3)
        history.push(editor.save("empty"))
        editor.type("Hello")
        history.push(editor.save("greeting"))
        editor.type(" World")
        history.push(editor.save("subject"))
        editor.delete()
        history.push(editor.save("trimmed"))
        self.assertEqual(["greeting", "subject", "trimmed"], history.labels())

        editor.restore(history.undo())
        self.assertEqual("Hello World", editor.content)
        editor.restore(history.undo())
        self.assertEqual("Hello", editor.content)
        editor.restore(history.undo())
        self.assertEqual("Hello", editor.content)
        editor.restore(history.redo())
        self.assertEqual("Hello World", editor.content)

    def test_push_after_undo_clears_redo(self) -> None:
        editor = self.v2.TextEditor()
        history = self.v2.BoundedHistory(max_snapshots=5)
        history.push(editor.save("a"))
        editor.type("x")
        history.push(editor.save("b"))
        history.undo()
        history.push(editor.save("c"))
        self.assertIsNone(history.redo())

    def test_invalid_size_and_empty_history(self) -> None:
        with self.assertRaises(ValueError):
            self.v2.BoundedHistory(max_snapshots=0)
        history = self.v2.BoundedHistory(max_snapshots=2)
        self.assertIsNone(history.undo())
        self.assertIsNone(history.redo())
        self.assertEqual([], history.labels())


if __name__ == "__main__":
    unittest.main()
