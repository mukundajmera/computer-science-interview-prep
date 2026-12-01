"""Tests for scripts/content_stats.py."""

import io
import json
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

from scripts import content_stats as cs

F = "`" * 3


def write(root, rel, text="x"):
    path = Path(root) / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def run(root, *extra):
    out = io.StringIO()
    with redirect_stdout(out):
        code = cs.main(["--root", str(root)] + list(extra))
    return code, out.getvalue()


def build(tmp):
    write(tmp, "04-hld-projects/a/DESIGN.md", "one two three\n\n%smermaid\ngraph TD\n%s\n" % (F, F))
    write(tmp, "04-hld-projects/a/PROBLEM.md", "four five")
    write(tmp, "04-hld-projects/a/diagrams/arch.mmd", "graph TD")
    write(tmp, "04-hld-projects/a/java/v1-basic/A.java")
    write(tmp, "04-hld-projects/a/java/v2-scaled/A.java")
    write(tmp, "04-hld-projects/a/python/v1-basic/a.py")
    write(tmp, "04-hld-projects/a/python/tests/test_a.py")
    write(tmp, "04-hld-projects/a/java/tests/ATest.java")
    write(tmp, "04-hld-projects/a/java/tests/Helper.java")
    write(tmp, "04-hld-projects/tools/README.md", "ignored")
    write(tmp, "04-hld-projects/.hidden/x.md", "ignored")


class ContentStatsTests(unittest.TestCase):
    def test_counts_for_one_unit(self):
        with tempfile.TemporaryDirectory() as tmp:
            build(tmp)
            stats = cs.collect(Path(tmp))["04-hld-projects"]
        self.assertEqual(stats["units"], 1)
        self.assertEqual(stats["docs"], 2)
        self.assertGreater(stats["words"], 5)
        self.assertEqual(stats["diagrams"], 2)
        self.assertEqual(stats["tracks"], 3)
        self.assertEqual(stats["tests"], 2)

    def test_words_count_only_top_level_docs(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "02-lld-projects/a/PROBLEM.md", "one two three")
            write(tmp, "02-lld-projects/a/notes/EXTRA.md", "four five six seven")
            stats = cs.collect(Path(tmp))["02-lld-projects"]
        self.assertEqual((stats["docs"], stats["words"]), (1, 3))

    def test_missing_sections_are_zero(self):
        with tempfile.TemporaryDirectory() as tmp:
            stats = cs.collect(Path(tmp))
        self.assertEqual(set(stats), set(cs.SECTIONS))
        self.assertTrue(all(value == 0 for section in stats.values() for value in section.values()))

    def test_text_and_json_output_and_no_files_written(self):
        with tempfile.TemporaryDirectory() as tmp:
            build(tmp)
            before = sorted(p.relative_to(tmp).as_posix() for p in Path(tmp).rglob("*"))
            code, text = run(tmp)
            code_json, raw = run(tmp, "--format", "json")
            after = sorted(p.relative_to(tmp).as_posix() for p in Path(tmp).rglob("*"))
        self.assertEqual((code, code_json), (0, 0))
        self.assertIn("04-hld-projects", text)
        self.assertIn("total", text)
        self.assertEqual(json.loads(raw)["04-hld-projects"]["units"], 1)
        self.assertEqual(before, after)

    def test_nonexistent_root_exits_two(self):
        import contextlib
        err = io.StringIO()
        with tempfile.TemporaryDirectory() as tmp, contextlib.redirect_stderr(err):
            code, _text = run(Path(tmp) / "absent")
        self.assertEqual(code, 2)
        self.assertIn("not a directory", err.getvalue())

    def test_broken_symlink_is_skipped(self):
        import os
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "04-hld-projects/a/PROBLEM.md", "one two")
            link = Path(tmp) / "04-hld-projects/a/GONE.md"
            try:
                os.symlink(str(Path(tmp) / "missing-target.md"), str(link))
            except (OSError, NotImplementedError):
                self.skipTest("symlinks not available")
            stats = cs.collect(Path(tmp))["04-hld-projects"]
        self.assertEqual(stats["docs"], 1)

    def test_uppercase_mmd_counts_as_a_diagram(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "04-hld-projects/a/PROBLEM.md", "one")
            write(tmp, "04-hld-projects/a/diagrams/Arch.MMD", "graph TD")
            stats = cs.collect(Path(tmp))["04-hld-projects"]
        self.assertEqual(stats["diagrams"], 1)

    def test_test_support_classes_are_not_counted_as_tests(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "04-hld-projects/a/PROBLEM.md", "one")
            for name in ("TestHelper.java", "TestUtils.java", "TestData.java", "TestFixtures.java"):
                write(tmp, "04-hld-projects/a/java/tests/" + name)
            write(tmp, "04-hld-projects/a/java/tests/TestParking.java")
            write(tmp, "04-hld-projects/a/java/tests/ParkingTest.java")
            stats = cs.collect(Path(tmp))["04-hld-projects"]
        self.assertEqual(stats["tests"], 2)


if __name__ == "__main__":
    unittest.main()
