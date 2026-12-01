from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_doc_headings.py"
sys.path.insert(0, str(REPO_ROOT / "scripts"))

import check_doc_headings  # noqa: E402


def write(root: Path, relative: str, text: str) -> None:
    path = root / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


FULL = "# T\n\n## 1. 📝 Requirements\nx\n\n## 2. Architecture (high level)\ny\n"
PARTIAL = "# T\n\n## Requirements\nx\n"


class DocHeadingsTest(unittest.TestCase):
    def run_script(self, root: Path, *extra: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, "-B", str(SCRIPT), "--root", str(root), "--min-units", "3"] + list(extra),
            text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False,
        )

    def build(self, root: Path) -> None:
        for name in ("a", "b", "c", "d"):
            write(root, "04-hld-projects/%s/DESIGN.md" % name, FULL)
        write(root, "04-hld-projects/odd/DESIGN.md", PARTIAL)

    def test_normalize_drops_numbers_emoji_and_parentheses(self) -> None:
        self.assertEqual("architecture", check_doc_headings.normalize("2. 🏗️ Architecture (high level)"))
        self.assertEqual("high level architecture", check_doc_headings.normalize("## High-Level Architecture".lstrip("# ")))

    def test_gap_is_reported_for_the_odd_unit_only(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.build(root)
            result = self.run_script(root)
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertIn("HEADING 04-hld-projects/odd/DESIGN.md: missing 'architecture'", result.stdout)
            self.assertNotIn("HEADING 04-hld-projects/a/", result.stdout)
            self.assertIn("1 with gaps", result.stdout)

    def test_strict_exits_one_and_allowlist_excuses(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.build(root)
            self.assertEqual(1, self.run_script(root, "--strict").returncode)
            allow = root / "allow.txt"
            allow.write_text("04-hld-projects/odd/DESIGN.md | short by design\n", encoding="utf-8")
            result = self.run_script(root, "--strict", "--allowlist", str(allow))
            self.assertEqual(0, result.returncode, result.stdout)
            self.assertIn("ALLOW 04-hld-projects/odd/DESIGN.md: short by design", result.stdout)

    def test_small_groups_are_skipped_and_code_fences_ignored(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            write(root, "04-hld-projects/a/DESIGN.md", FULL)
            write(root, "04-hld-projects/b/DESIGN.md", PARTIAL)
            self.assertIn("0 with gaps", self.run_script(root).stdout)
            fenced = "# T\n\n```\n## Not a heading\n```\n\n## Requirements\n"
            path = root / "x.md"
            path.write_text(fenced, encoding="utf-8")
            self.assertEqual({"requirements"}, check_doc_headings.headings_of(path))

    def test_unreadable_allowlist_exits_two(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = self.run_script(Path(tmp), "--allowlist", str(Path(tmp) / "missing.txt"))
            self.assertEqual(2, result.returncode)
            self.assertNotIn("Traceback", result.stderr)


if __name__ == "__main__":
    unittest.main()
