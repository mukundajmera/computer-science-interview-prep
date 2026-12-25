from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_planner_freshness.py"


def write(root: Path, relative: str, text: str) -> None:
    path = root / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


class PlannerFreshnessTest(unittest.TestCase):
    def run_script(self, root: Path, *extra: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, "-B", str(SCRIPT), "--root", str(root)] + list(extra),
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )

    def test_clean_repo_passes_with_zero_findings(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(
                root,
                "README.md",
                "### LLD Projects (1)\n\n"
                "### GenAI Systems\n"
                "**Concepts** (1)\n"
                "**LLD Components** (1)\n"
                "**HLD Systems** (1)\n",
            )
            write(root, "02-lld-projects/parking-lot/PROBLEM.md", "# Parking Lot\n")
            write(
                root,
                "02-lld-projects/README.md",
                "- **Total projects:** 1\n\n"
                "| Project | Difficulty | Status |\n"
                "|---|---|---|\n"
                "| [Parking Lot](./parking-lot/) | ⭐ | ✅ |\n",
            )
            write(root, "06-genai-systems/00-concepts/rag/README.md", "# RAG\n")
            write(
                root,
                "06-genai-systems/00-concepts/README.md",
                "| Concept | Status |\n|---|---|\n| [RAG](./rag/) | ✅ |\n",
            )
            write(root, "06-genai-systems/01-llm-lld-projects/chunker/PROBLEM.md", "# Chunker\n")
            write(
                root,
                "06-genai-systems/01-llm-lld-projects/README.md",
                "| Project | Status |\n|---|---|\n| [Chunker](./chunker/) | ✅ |\n"
                "*All 1 GenAI LLD projects are available!*\n",
            )
            write(root, "06-genai-systems/02-llm-hld-projects/doc-qa/PROBLEM.md", "# Doc QA\n")
            write(
                root,
                "06-genai-systems/02-llm-hld-projects/README.md",
                "| System | Status |\n|---|---|\n| [Doc QA](./doc-qa/) | ✅ |\n"
                "*All 1 GenAI HLD projects are available!*\n",
            )
            write(
                root,
                "06-genai-systems/README.md",
                "| Subfolder | Content | Status |\n"
                "|---|---|---|\n"
                "| [00-concepts](./00-concepts/) | Concepts | ✅ 1 concepts |\n"
                "| [01-llm-lld-projects](./01-llm-lld-projects/) | LLD | ✅ 1 of 1 shipped |\n"
                "| [02-llm-hld-projects](./02-llm-hld-projects/) | HLD | ✅ 1 projects |\n",
            )

            result = self.run_script(root, "--strict")
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("0 findings", result.stdout)

    def test_count_mismatch_fails_strict(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "02-lld-projects/parking-lot/PROBLEM.md", "# Parking Lot\n")
            write(
                root,
                "02-lld-projects/README.md",
                "- **Total projects:** 5\n\n"
                "| Project | Status |\n|---|---|\n| [Parking Lot](./parking-lot/) | ✅ |\n",
            )
            result = self.run_script(root, "--strict")
            self.assertEqual(result.returncode, 1)
            self.assertIn("COUNT-MISMATCH", result.stdout)

    def test_unlisted_directory_is_reported(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "02-lld-projects/parking-lot/PROBLEM.md", "# Parking Lot\n")
            write(root, "02-lld-projects/elevator/PROBLEM.md", "# Elevator\n")
            write(
                root,
                "02-lld-projects/README.md",
                "- **Total projects:** 2\n\n"
                "| Project | Status |\n|---|---|\n| [Parking Lot](./parking-lot/) | ✅ |\n",
            )
            result = self.run_script(root, "--strict")
            self.assertEqual(result.returncode, 1)
            self.assertIn("MISSING-FROM-TRACKER", result.stdout)
            self.assertIn("elevator", result.stdout)

    def test_fake_coming_soon_marker_next_to_existing_project_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "02-lld-projects/parking-lot/PROBLEM.md", "# Parking Lot\n")
            write(
                root,
                "02-lld-projects/README.md",
                "- **Total projects:** 1\n\n"
                "| Project | Status |\n|---|---|\n| [Parking Lot](./parking-lot/) | 🔜 |\n",
            )
            result = self.run_script(root, "--strict")
            self.assertEqual(result.returncode, 1)
            self.assertIn("STALE-COMING-SOON", result.stdout)
            self.assertIn("parking-lot", result.stdout)

    def test_fake_coming_soon_marker_in_study_plan_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "02-lld-projects/parking-lot/PROBLEM.md", "# Parking Lot\n")
            write(
                root,
                "resources/study-plans/1-week-plan.md",
                "- [Parking Lot](../../02-lld-projects/parking-lot/) 🔜\n",
            )
            result = self.run_script(root, "--strict")
            self.assertEqual(result.returncode, 1)
            self.assertIn("STALE-COMING-SOON", result.stdout)

    def test_hld_version_track_coming_soon_is_not_flagged(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "04-hld-projects/url-shortener/PROBLEM.md", "# URL Shortener\n")
            write(
                root,
                "04-hld-projects/README.md",
                "## Project Catalog\n\n"
                "| Project | Status |\n|---|---|\n| [URL Shortener](./url-shortener/) | ✅ |\n\n"
                "## Code versions\n\n"
                "| Project | Java | Python |\n|---|---|---|\n"
                "| [URL Shortener](./url-shortener/) | v1 🔜 v2 🔜 v3 🔜 | v1 ✅ v2 ✅ v3 🔜 |\n",
            )
            result = self.run_script(root, "--strict")
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("0 findings", result.stdout)

    def test_missing_linked_directory_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            write(root, "02-lld-projects/parking-lot/PROBLEM.md", "# Parking Lot\n")
            write(
                root,
                "02-lld-projects/README.md",
                "- **Total projects:** 1\n\n"
                "| Project | Status |\n|---|---|\n"
                "| [Parking Lot](./parking-lot/) | ✅ |\n"
                "| [Ghost Project](./ghost-project/) | ✅ |\n",
            )
            result = self.run_script(root, "--strict")
            self.assertEqual(result.returncode, 1)
            self.assertIn("MISSING-DIR", result.stdout)
            self.assertIn("ghost-project", result.stdout)


if __name__ == "__main__":
    unittest.main()
