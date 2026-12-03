"""Tests for the Memento pattern v1 basic text editor example."""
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


class TestMementoV1(unittest.TestCase):
    def setUp(self) -> None:
        self.v1 = load_module("memento_v1", "v1-basic/memento_demo.py")

    def test_save_and_restore_round_trip(self) -> None:
        editor = self.v1.TextEditor()
        editor.type("Hello")
        saved = editor.save()
        editor.type(" World")
        editor.restore(saved)
        self.assertEqual("Hello", editor.content)

    def test_undo_then_redo(self) -> None:
        editor = self.v1.TextEditor()
        history = self.v1.History()
        history.push(editor.save())
        editor.type("Hi")
        history.push(editor.save())
        editor.restore(history.undo())
        self.assertEqual("", editor.content)
        editor.restore(history.redo())
        self.assertEqual("Hi", editor.content)

    def test_empty_history_and_redo_edge_cases(self) -> None:
        history = self.v1.History()
        self.assertIsNone(history.undo())
        self.assertIsNone(history.redo())


if __name__ == "__main__":
    unittest.main()
