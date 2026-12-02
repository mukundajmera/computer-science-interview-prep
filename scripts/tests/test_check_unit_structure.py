from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_unit_structure.py"

CONCEPT_DOCS = ("THEORY.md", "INTERVIEW-QA.md")


def make(root: Path, relative: str) -> None:
    path = root / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("x\n", encoding="utf-8")


class UnitStructureTest(unittest.TestCase):
    def run_script(self, root: Path, *extra: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, "-B", str(SCRIPT), "--root", str(root)] + list(extra),
            text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False,
        )

    def test_complete_unit_has_no_gaps(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for doc in CONCEPT_DOCS:
                make(root, "03-hld-concepts/caching/" + doc)
            result = self.run_script(root, "--strict")
            self.assertEqual(0, result.returncode, result.stdout)
            self.assertIn("1 units, 0 missing", result.stdout)

    def test_missing_required_doc_is_reported(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            make(root, "03-hld-concepts/caching/THEORY.md")
            result = self.run_script(root)
            self.assertEqual(0, result.returncode)
            self.assertIn("MISSING 03-hld-concepts/caching/INTERVIEW-QA.md: INTERVIEW-QA.md required for HLD concept",
                          result.stdout)
            self.assertEqual(1, self.run_script(root, "--strict").returncode)

    def test_allowlist_excuses_a_gap_and_stale_entries_are_flagged(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            make(root, "03-hld-concepts/caching/THEORY.md")
            make(root, "03-hld-concepts/kafka/THEORY.md")
            make(root, "03-hld-concepts/kafka/INTERVIEW-QA.md")
            allow = root / "allow.txt"
            allow.write_text(
                "# grandfathered\n"
                "03-hld-concepts/caching/INTERVIEW-QA.md | pending\n"
                "03-hld-concepts/kafka/INTERVIEW-QA.md | already fixed\n",
                encoding="utf-8",
            )
            result = self.run_script(root, "--allowlist", str(allow), "--strict")
            self.assertEqual(0, result.returncode, result.stdout)
            self.assertIn("ALLOW 03-hld-concepts/caching/INTERVIEW-QA.md: pending", result.stdout)
            self.assertIn("STALE-ALLOW 03-hld-concepts/kafka/INTERVIEW-QA.md", result.stdout)

    def test_deprecated_unit_is_skipped(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            unit = root / "06-genai-systems" / "02-llm-hld-projects" / "old-platform"
            unit.mkdir(parents=True)
            (unit / "README.md").write_text("\n# Deprecated\n\nUse the successor.\n", encoding="utf-8")
            result = self.run_script(root, "--strict")
            self.assertEqual(0, result.returncode, result.stdout)
            self.assertIn("SKIP-DEPRECATED", result.stdout)
            self.assertIn("1 units, 0 missing", result.stdout)

    def test_non_deprecated_readme_only_unit_still_reported(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            unit = root / "06-genai-systems" / "02-llm-hld-projects" / "live-platform"
            unit.mkdir(parents=True)
            (unit / "README.md").write_text("# Live platform\n", encoding="utf-8")
            result = self.run_script(root, "--strict")
            self.assertEqual(1, result.returncode, result.stdout)

    def test_recommended_docs_only_advise(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for doc in ("PROBLEM.md", "APPROACH.md", "DESIGN.md", "STRONG-ANSWER.md", "PITFALLS.md",
                        "FOLLOW-UPS.md", "RUBRIC.md", "COMPARISON.md"):
                make(root, "04-hld-projects/demo/" + doc)
            result = self.run_script(root, "--strict")
            self.assertEqual(0, result.returncode, result.stdout)
            self.assertIn("ADVISE 04-hld-projects/demo/CAPACITY.md", result.stdout)

    def test_helper_dirs_are_not_units(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            make(root, "02-lld-projects/test_helpers/helper.py")
            make(root, "04-hld-projects/tools/run.py")
            result = self.run_script(root, "--strict")
            self.assertIn("0 units", result.stdout)

    def test_missing_allowlist_file_is_a_clean_error(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = self.run_script(Path(tmp), "--allowlist", str(Path(tmp) / "nope.txt"))
            self.assertEqual(2, result.returncode)
            self.assertIn("cannot read allowlist", result.stderr)
            self.assertNotIn("Traceback", result.stderr)

    def test_emit_allowlist_round_trips(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            make(root, "06-genai-systems/00-concepts/rag/README.md")
            emitted = self.run_script(root, "--emit-allowlist").stdout
            self.assertIn("06-genai-systems/00-concepts/rag/INTERVIEW-QA.md |", emitted)
            allow = root / "allow.txt"
            allow.write_text(emitted, encoding="utf-8")
            result = self.run_script(root, "--allowlist", str(allow), "--strict")
            self.assertEqual(0, result.returncode, result.stdout)


if __name__ == "__main__":
    unittest.main()
