from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_doc_depth.py"
sys.path.insert(0, str(REPO_ROOT / "scripts"))

import check_doc_depth  # noqa: E402


def words(n: int) -> str:
    return " ".join("word" for _ in range(n)) + "\n"


class DocDepthTest(unittest.TestCase):
    def run_script(self, root: Path, *extra: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, "-B", str(SCRIPT), "--root", str(root)] + list(extra),
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )

    def write(self, root: Path, relative: str, content: str) -> None:
        path = root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")

    def test_count_words_skips_fenced_code(self) -> None:
        text = "one two\n```python\nignored many words here\n```\nthree\n"
        self.assertEqual(3, check_doc_depth.count_words(text))

    def test_thin_document_is_reported_and_exit_zero_by_default(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.write(root, "02-lld-projects/demo/PITFALLS.md", words(120))
            self.write(root, "02-lld-projects/demo/RUBRIC.md", words(450))
            result = self.run_script(root)
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertIn("THIN 02-lld-projects/demo/PITFALLS.md: 120 words (floor 400)", result.stdout)
            self.assertNotIn("RUBRIC.md", result.stdout.split("doc-depth:")[0])
            self.assertIn("checked 2 documents, 1 thin", result.stdout)

    def test_strict_exits_one_for_thin_document(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.write(root, "04-hld-projects/demo/PROBLEM.md", words(10))
            self.assertEqual(1, self.run_script(root, "--strict").returncode)

    def test_allowlisted_document_is_preserved_with_reason(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.write(root, "04-hld-projects/demo/PROBLEM.md", words(10))
            allow = root / "allow.txt"
            allow.write_text("# comment\n04-hld-projects/demo/PROBLEM.md | statement is one line by design\n", encoding="utf-8")
            result = self.run_script(root, "--allowlist", str(allow), "--strict")
            self.assertEqual(0, result.returncode, result.stdout)
            self.assertIn("ALLOW 04-hld-projects/demo/PROBLEM.md: 10 words", result.stdout)
            self.assertIn("statement is one line by design", result.stdout)
            self.assertIn("1 allowlisted", result.stdout)

    def test_stale_allowlist_entry_is_reported(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.write(root, "03-hld-concepts/demo/INTERVIEW-QA.md", words(500))
            allow = root / "allow.txt"
            allow.write_text("03-hld-concepts/demo/INTERVIEW-QA.md | old exception\n", encoding="utf-8")
            result = self.run_script(root, "--allowlist", str(allow))
            self.assertIn("STALE-ALLOW 03-hld-concepts/demo/INTERVIEW-QA.md", result.stdout)

    def test_only_documents_directly_in_unit_folders_and_known_sections_count(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.write(root, "02-lld-projects/demo/sub/PITFALLS.md", words(5))
            self.write(root, "00-theory/demo/PITFALLS.md", words(5))
            self.write(root, "02-lld-projects/demo/README.md", words(5))
            result = self.run_script(root)
            self.assertIn("checked 0 documents", result.stdout)

    def test_missing_allowlist_file_is_a_clean_error(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            result = self.run_script(root, "--allowlist", str(root / "nope.txt"))
            self.assertEqual(2, result.returncode)
            self.assertIn("cannot read allowlist", result.stderr)
            self.assertNotIn("Traceback", result.stderr)

    def test_floor_override(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            self.write(root, "06-genai-systems/00-concepts/demo/DESIGN.md", words(50))
            result = self.run_script(root, "--floor", "40", "--strict")
            self.assertEqual(0, result.returncode)


if __name__ == "__main__":
    unittest.main()
