"""Tests for scripts/check_version_tracks.py."""

import io
import tempfile
import unittest
from contextlib import redirect_stdout, redirect_stderr
from pathlib import Path

from scripts import check_version_tracks as cvt


def touch(root, rel):
    path = Path(root) / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("x", encoding="utf-8")


def run(root, *extra):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        try:
            code = cvt.main(["--root", str(root)] + list(extra))
        except SystemExit as exit_info:
            code = exit_info.code
    return code, out.getvalue(), err.getvalue()


def full_lang(root, unit, lang, names=("v1-basic", "v2-scaled", "v3-distributed")):
    for i, name in enumerate(names, 1):
        touch(root, "%s/%s/%s/Code.txt" % (unit, lang, name))
        touch(root, "%s/%s/tests/%s/test_a.txt" % (unit, lang, name))


class VersionTrackTests(unittest.TestCase):
    def test_complete_unit_with_any_track_names(self):
        with tempfile.TemporaryDirectory() as tmp:
            full_lang(tmp, "04-hld-projects/a", "java")
            full_lang(tmp, "04-hld-projects/a", "python", ("v1_basic", "v2", "v3-optimized"))
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)
            self.assertIn("2 unit-language pairs, 0 findings", out)

    def test_missing_track_and_tests(self):
        with tempfile.TemporaryDirectory() as tmp:
            full_lang(tmp, "04-hld-projects/a", "java")
            full_lang(tmp, "04-hld-projects/a", "python", ("v1-basic", "v2-extended"))
            touch(tmp, "04-hld-projects/b/java/v1-basic/A.java")
            touch(tmp, "04-hld-projects/b/java/v2-extended/A.java")
            touch(tmp, "04-hld-projects/b/java/v3-x/A.java")
            touch(tmp, "04-hld-projects/b/java/tests/FooTest.java")
            touch(tmp, "04-hld-projects/b/python/v1-basic/a.py")
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 1)
            self.assertIn("TRACK 04-hld-projects/a/python: missing v3 track", out)
            self.assertIn("TESTS 04-hld-projects/b/java: v2 has no tests", out)
            self.assertIn("TESTS 04-hld-projects/b/java: v3 has no tests", out)
            self.assertNotIn("b/java: v1 has no tests", out)

    def test_test_file_names_carry_track_number(self):
        with tempfile.TemporaryDirectory() as tmp:
            for name in ("v1-basic", "v2-extended", "v3-optimized"):
                touch(tmp, "06-genai-systems/01-llm-lld-projects/g/python/%s/m.py" % name)
            touch(tmp, "06-genai-systems/01-llm-lld-projects/g/python/tests/test_m.py")
            touch(tmp, "06-genai-systems/01-llm-lld-projects/g/python/tests/test_m_v2.py")
            touch(tmp, "06-genai-systems/01-llm-lld-projects/g/python/tests/test_m_v3.py")
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)

    def test_marker_needs_left_boundary(self):
        with tempfile.TemporaryDirectory() as tmp:
            for name in ("v1-basic", "v2-extended", "v3-optimized"):
                touch(tmp, "04-hld-projects/g/python/%s/m.py" % name)
            touch(tmp, "04-hld-projects/g/python/tests/test_dev2.py")
            touch(tmp, "04-hld-projects/g/python/tests/TestV3Foo.py")
            _, out, _ = run(tmp)
            self.assertIn("python: v2 has no tests", out)
            self.assertNotIn("python: v3 has no tests", out)

    def test_genai_does_not_require_java_but_other_sections_do(self):
        with tempfile.TemporaryDirectory() as tmp:
            full_lang(tmp, "06-genai-systems/00-concepts/g", "python")
            full_lang(tmp, "02-lld-projects/c", "python")
            code, out, _ = run(tmp)
            self.assertEqual(code, 0)
            self.assertNotIn("06-genai-systems/00-concepts/g/java", out)
            self.assertIn("TRACK 02-lld-projects/c/java: no java track folders found", out)

    def test_allowlist_and_stale_entry(self):
        with tempfile.TemporaryDirectory() as tmp:
            touch(tmp, "04-hld-projects/b/python/v1-basic/a.py")
            allow = Path(tmp) / "allow.txt"
            allow.write_text("# c\n04-hld-projects/b | pending\nnope/unit | old\n", encoding="utf-8")
            code, out, _ = run(tmp, "--strict", "--allowlist", str(allow))
            self.assertEqual(code, 0, out)
            self.assertIn("ALLOW 04-hld-projects/b/python", out)
            self.assertIn("STALE-ALLOW nope/unit", out)

    def test_unreadable_allowlist_exits_2(self):
        with tempfile.TemporaryDirectory() as tmp:
            code, _, err = run(tmp, "--allowlist", str(Path(tmp) / "missing.txt"))
            self.assertEqual(code, 2)
            self.assertIn("cannot read allowlist", err)


if __name__ == "__main__":
    unittest.main()
