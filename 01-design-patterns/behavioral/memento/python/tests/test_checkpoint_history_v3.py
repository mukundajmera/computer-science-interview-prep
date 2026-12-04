"""Tests for the Memento pattern v3 checkpoints and transactions."""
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


class TestCheckpointHistoryV3(unittest.TestCase):
    def setUp(self) -> None:
        self.v3 = load_module("memento_v3", "v3-advanced/memento_demo.py")
        self.editor = self.v3.TransactionalTextEditor()
        self.history = self.v3.CheckpointHistory(self.editor)
        self.history.snapshot("empty")
        self.editor.type("Draft")
        self.history.snapshot("draft")
        self.history.save_checkpoint("approved-draft")

    def test_rollback_discards_pending_edits(self) -> None:
        self.history.begin_transaction("risky rewrite")
        self.editor.type(" unsafe")
        self.history.rollback_transaction()
        self.assertEqual("Draft", self.editor.content)

    def test_commit_is_undoable_and_redoable(self) -> None:
        self.history.begin_transaction("publish edit")
        self.editor.type(" v2")
        self.history.commit_transaction("published")
        self.assertEqual("Draft v2", self.editor.content)
        self.history.undo()
        self.assertEqual("Draft", self.editor.content)
        self.history.redo()
        self.assertEqual("Draft v2", self.editor.content)

    def test_restore_checkpoint(self) -> None:
        self.editor.type(" more")
        self.history.restore_checkpoint("approved-draft")
        self.assertEqual("Draft", self.editor.content)

    def test_misuse_raises(self) -> None:
        with self.assertRaises(KeyError):
            self.history.restore_checkpoint("missing")
        with self.assertRaises(RuntimeError):
            self.history.rollback_transaction()
        with self.assertRaises(RuntimeError):
            self.history.commit_transaction("nothing open")
        self.history.begin_transaction("first")
        with self.assertRaises(RuntimeError):
            self.history.begin_transaction("second")


if __name__ == "__main__":
    unittest.main()
