"""Tests for scripts/check_diagram_presence.py."""

import io
import tempfile
import unittest
from contextlib import redirect_stdout, redirect_stderr
from pathlib import Path

from scripts import check_diagram_presence as cdp

FENCE = "`" * 3


def touch(root, rel, text="x"):
    path = Path(root) / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def run(root, *extra):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        try:
            code = cdp.main(["--root", str(root)] + list(extra))
        except SystemExit as exit_info:
            code = exit_info.code
    return code, out.getvalue(), err.getvalue()


class DiagramPresenceTests(unittest.TestCase):
    def test_mmd_file_counts(self):
        with tempfile.TemporaryDirectory() as tmp:
            touch(tmp, "04-hld-projects/a/diagrams/arch.mmd", "graph TD")
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)
            self.assertIn("1 units, 0 without a diagram", out)

    def test_fenced_block_counts(self):
        with tempfile.TemporaryDirectory() as tmp:
            touch(tmp, "04-hld-projects/a/DESIGN.md", "# D\n%smermaid\ngraph TD\n%s\n" % (FENCE, FENCE))
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)

    def test_unit_without_diagram_is_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            touch(tmp, "04-hld-projects/a/DESIGN.md", "# D\n%spython\nx=1\n%s\n" % (FENCE, FENCE))
            touch(tmp, "04-hld-projects/b/diagrams/x.mmd")
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 1)
            self.assertIn("NODIAGRAM 04-hld-projects/a", out)
            self.assertNotIn("NODIAGRAM 04-hld-projects/b", out)
            code, _, _ = run(tmp)
            self.assertEqual(code, 0)

    def test_helper_dirs_are_not_units(self):
        with tempfile.TemporaryDirectory() as tmp:
            touch(tmp, "04-hld-projects/tools/README.md")
            touch(tmp, "04-hld-projects/test_helpers/a.py")
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0)
            self.assertIn("0 units", out)

    def test_allowlist_and_stale_entry(self):
        with tempfile.TemporaryDirectory() as tmp:
            touch(tmp, "04-hld-projects/a/DESIGN.md")
            touch(tmp, "04-hld-projects/b/diagrams/x.mmd")
            allow = Path(tmp) / "allow.txt"
            allow.write_text("04-hld-projects/a | pending\n04-hld-projects/b | old\n", encoding="utf-8")
            code, out, _ = run(tmp, "--strict", "--allowlist", str(allow))
            self.assertEqual(code, 0, out)
            self.assertIn("ALLOW 04-hld-projects/a", out)
            self.assertIn("STALE-ALLOW 04-hld-projects/b", out)

    def test_unreadable_allowlist_exits_2(self):
        with tempfile.TemporaryDirectory() as tmp:
            code, _, err = run(tmp, "--allowlist", str(Path(tmp) / "nope.txt"))
            self.assertEqual(code, 2)
            self.assertIn("cannot read allowlist", err)


if __name__ == "__main__":
    unittest.main()
