"""Tests for scripts/check_code_fences.py."""

import io
import tempfile
import unittest
from contextlib import redirect_stdout, redirect_stderr
from pathlib import Path

from scripts import check_code_fences as ccf

F = "`" * 3


def write(root, rel, text):
    path = Path(root) / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def run(root, *extra):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        try:
            code = ccf.main(["--root", str(root)] + list(extra))
        except SystemExit as exit_info:
            code = exit_info.code
    return code, out.getvalue(), err.getvalue()


PY = "def run(self):\n    return self.x\n"
JAVA = "public class A {\n    public void run() { System.out.println(1); }\n}\nint x = 1;\nint y = 2;\n"


class CodeFenceTests(unittest.TestCase):
    def test_clean_file(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a.md", "%spython\n%s%s\n\n%sjava\n%s%s\n" % (F, PY, F, F, JAVA, F))
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)
            self.assertIn("2 blocks, 0 findings", out)

    def test_untagged_fence(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a.md", "text\n\n%s\nplain\n%s\n" % (F, F))
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 1)
            self.assertIn("UNTAGGED a.md:3: code fence has no language tag", out)

    def test_closing_fence_is_not_an_untagged_block(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a.md", "%spython\n%s%s\n\ntext\n\n%sjava\n%s%s\n" % (F, PY, F, F, JAVA, F))
            _, out, _ = run(tmp)
            self.assertNotIn("UNTAGGED", out)

    def test_tag_mismatch_both_ways(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a.md", "%spython\n%s%s\n\n%sjava\n%s%s\n" % (F, JAVA, F, F, PY, F))
            _, out, _ = run(tmp)
            self.assertIn("MISMATCH a.md:1: tagged python but the code looks like Java", out)
            self.assertIn("MISMATCH a.md:9: tagged java", out)
            self.assertIn("tagged java but the code looks like Python", out)

    def test_short_or_mixed_snippet_is_left_alone(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a.md", "%spython\nx = 1;\n%s\n\n%sjava\nint x = 1;\n%s\n" % (F, F, F, F))
            _, out, _ = run(tmp)
            self.assertNotIn("MISMATCH", out)

    def test_tilde_fences_and_skipped_dirs(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a.md", "~~~\nplain\n~~~\n")
            write(tmp, "docs/backlog/x.md", "%s\nplain\n%s\n" % (F, F))
            write(tmp, ".github/y.md", "%s\nplain\n%s\n" % (F, F))
            _, out, _ = run(tmp)
            self.assertIn("1 files, 1 blocks, 1 findings", out)

    def test_allowlist_stale_and_unreadable(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "a.md", "%s\nplain\n%s\n" % (F, F))
            allow = Path(tmp) / "allow.txt"
            allow.write_text("a.md | text diagram\nb.md | old\n", encoding="utf-8")
            code, out, _ = run(tmp, "--strict", "--allowlist", str(allow))
            self.assertEqual(code, 0, out)
            self.assertIn("STALE-ALLOW b.md", out)
            code, _, err = run(tmp, "--allowlist", str(Path(tmp) / "missing.txt"))
            self.assertEqual(code, 2)
            self.assertIn("cannot read allowlist", err)


if __name__ == "__main__":
    unittest.main()
