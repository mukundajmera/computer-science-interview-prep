"""Tests for scripts/check_doc_duplication.py."""

import io
import tempfile
import unittest
from contextlib import redirect_stdout, redirect_stderr
from pathlib import Path

from scripts import check_doc_duplication as cdd

F = "`" * 3
LONG = " ".join("word%d" % i for i in range(45))


def write(root, rel, text):
    path = Path(root) / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def run(root, *extra):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        try:
            code = cdd.main(["--root", str(root)] + list(extra))
        except SystemExit as exit_info:
            code = exit_info.code
    return code, out.getvalue(), err.getvalue()


def make(root, copies, text=LONG):
    for i in range(copies):
        write(root, "u%d/DESIGN.md" % i, "# T%d\n\n%s\n" % (i, text))


class DuplicationTests(unittest.TestCase):
    def test_three_copies_flagged_two_are_not(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, 2)
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)
            make(tmp, 3)
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 1)
            self.assertIn("DUPLICATE", out)
            self.assertIn("3 docs", out)
            self.assertIn("1 repeated paragraphs", out)

    def test_case_and_whitespace_do_not_hide_a_copy(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a/X.md", LONG + "\n")
            write(tmp, "b/X.md", LONG.upper().replace(" ", "  ") + "\n")
            write(tmp, "c/X.md", LONG.replace(" ", "\n") + "\n")
            _, out, _ = run(tmp)
            self.assertIn("3 docs", out)

    def test_short_paragraphs_code_tables_and_headings_ignored(self):
        with tempfile.TemporaryDirectory() as tmp:
            short = " ".join("w%d" % i for i in range(39))
            for i in range(3):
                write(tmp, "u%d/X.md" % i,
                      "%s\n\n%s\n%s\n%s\n\n| %s |\n\n## %s\n" % (short, F, LONG, F, LONG, LONG))
            _, out, _ = run(tmp)
            self.assertIn("0 repeated paragraphs", out)

    def test_thresholds_are_options(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, 2)
            _, out, _ = run(tmp, "--max-docs", "1")
            self.assertIn("1 repeated paragraphs", out)
            _, out, _ = run(tmp, "--max-docs", "1", "--min-words", "50")
            self.assertIn("0 repeated paragraphs", out)

    def test_allowlist_by_id_and_stale_entry(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, 3)
            _, out, _ = run(tmp)
            key = out.split()[1]
            allow = Path(tmp) / "allow.txt"
            allow.write_text("%s | shared on purpose\n0000000000 | old\n" % key, encoding="utf-8")
            code, out, _ = run(tmp, "--strict", "--allowlist", str(allow))
            self.assertEqual(code, 0, out)
            self.assertIn("1 allowlisted", out)
            self.assertIn("STALE-ALLOW 0000000000", out)

    def test_unreadable_allowlist_exits_2(self):
        with tempfile.TemporaryDirectory() as tmp:
            code, _, err = run(tmp, "--allowlist", str(Path(tmp) / "nope.txt"))
            self.assertEqual(code, 2)
            self.assertIn("cannot read allowlist", err)


if __name__ == "__main__":
    unittest.main()
