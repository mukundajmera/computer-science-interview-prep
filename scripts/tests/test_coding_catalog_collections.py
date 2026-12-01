import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from coding_catalog.collections import escape_cell

BACKSLASH = chr(92)
NEWLINE = chr(10)


class EscapeCellTest(unittest.TestCase):
    def test_pipe_escaping(self):
        self.assertEqual(escape_cell("a|b"), "a" + BACKSLASH + "|b")

    def test_newline_replacement(self):
        self.assertEqual(escape_cell("a" + NEWLINE + "b"), "a b")

    def test_plain_text_unchanged(self):
        self.assertEqual(escape_cell("hello"), "hello")


if __name__ == "__main__":
    unittest.main()