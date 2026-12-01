from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPTS = REPO_ROOT / "scripts"
SCRIPT = SCRIPTS / "scaffold_unit.py"

SECTION = "04-hld-projects"
REQUIRED = ("PROBLEM.md", "APPROACH.md", "DESIGN.md", "STRONG-ANSWER.md", "PITFALLS.md",
            "FOLLOW-UPS.md", "RUBRIC.md", "COMPARISON.md")


def write(root: Path, relative: str, text: str) -> None:
    path = root / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def seed_peers(root: Path, count: int = 5) -> None:
    for index in range(count):
        for doc in REQUIRED:
            body = "# Peer\n\n## 1. Requirements and Constraints\n\nx\n\n## Deep Dives\n\nx\n" \
                if doc == "DESIGN.md" else "# Peer\n\ntext\n"
            write(root, "%s/peer-%d/%s" % (SECTION, index, doc), body)


def run_script(root: Path, *extra: str) -> subprocess.CompletedProcess:
    return subprocess.run(
        [sys.executable, "-B", str(SCRIPT), "--root", str(root)] + list(extra),
        text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False,
    )


def run_checker(name: str, root: Path, *extra: str) -> subprocess.CompletedProcess:
    return subprocess.run(
        [sys.executable, "-B", str(SCRIPTS / name), "--root", str(root)] + list(extra),
        text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False,
    )


class ScaffoldUnitTest(unittest.TestCase):
    def test_dry_run_writes_nothing(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            seed_peers(root)
            result = run_script(root, "--section", SECTION, "--name", "new-unit")
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertEqual(result.stdout.count("WOULD CREATE"), len(REQUIRED))
            self.assertIn("nothing was written", result.stdout)
            self.assertFalse((root / SECTION / "new-unit").exists())

    def test_write_creates_required_files_with_consensus_headings(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            seed_peers(root)
            result = run_script(root, "--section", SECTION, "--name", "new-unit", "--write")
            self.assertEqual(result.returncode, 0, result.stderr)
            for doc in REQUIRED:
                self.assertTrue((root / SECTION / "new-unit" / doc).is_file(), doc)
            design = (root / SECTION / "new-unit" / "DESIGN.md").read_text(encoding="utf-8")
            self.assertTrue(design.startswith("# New Unit: Design"))
            self.assertLess(design.index("## Requirements and Constraints"), design.index("## Deep Dives"))
            self.assertIn("TODO:", design)

    def test_scaffolded_unit_passes_both_strict_checkers(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            seed_peers(root)
            run_script(root, "--section", SECTION, "--name", "new-unit", "--write")
            structure = run_checker("check_unit_structure.py", root, "--strict")
            headings = run_checker("check_doc_headings.py", root, "--strict")
            self.assertEqual(structure.returncode, 0, structure.stdout)
            self.assertEqual(headings.returncode, 0, headings.stdout)

    def test_existing_files_are_never_overwritten(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            seed_peers(root)
            write(root, SECTION + "/new-unit/PROBLEM.md", "keep me\n")
            result = run_script(root, "--section", SECTION, "--name", "new-unit", "--write")
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertIn("SKIP %s/new-unit/PROBLEM.md" % SECTION, result.stdout)
            self.assertEqual((root / SECTION / "new-unit" / "PROBLEM.md").read_text(encoding="utf-8"), "keep me\n")
            self.assertTrue((root / SECTION / "new-unit" / "DESIGN.md").is_file())

    def test_too_few_peers_gives_title_only_skeleton(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            seed_peers(root, count=2)
            result = run_script(root, "--section", SECTION, "--name", "new-unit", "--show")
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertNotIn("## ", result.stdout)

    def test_recommended_docs_only_with_flag(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            plain = run_script(root, "--section", SECTION, "--name", "u")
            extra = run_script(root, "--section", SECTION, "--name", "u", "--include-recommended")
            self.assertNotIn("CAPACITY.md", plain.stdout)
            self.assertIn("CAPACITY.md", extra.stdout)

    def test_concept_section_uses_its_own_required_set(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = run_script(Path(tmp), "--section", "03-hld-concepts", "--name", "bloom-filters")
            self.assertEqual(result.stdout.count("WOULD CREATE"), 2)
            self.assertIn("THEORY.md", result.stdout)
            self.assertIn("INTERVIEW-QA.md", result.stdout)

    def test_bad_section_and_bad_name_exit_two(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            bad_section = run_script(root, "--section", "99-nope", "--name", "x")
            self.assertEqual(bad_section.returncode, 2)
            self.assertIn("unknown section", bad_section.stderr)
            for name in ("Bad Name", "../escape", "-lead", "UPPER", "trailing\n"):
                bad_name = run_script(root, "--section", SECTION, "--name=" + name)
                self.assertEqual(bad_name.returncode, 2, name)
                self.assertIn("bad unit name", bad_name.stderr)

    def test_threshold_and_min_units_are_range_checked(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            for flag, value in (("--threshold", "1.5"), ("--threshold", "-0.1"), ("--min-units", "-1")):
                result = run_script(Path(tmp), "--section", SECTION, "--name", "x", flag, value)
                self.assertEqual(result.returncode, 2, flag + value)
                self.assertIn("must", result.stderr)
            ok = run_script(Path(tmp), "--section", SECTION, "--name", "x", "--threshold", "1")
            self.assertEqual(ok.returncode, 0, ok.stderr)

    def test_missing_root_exits_two(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = run_script(Path(tmp) / "absent", "--section", SECTION, "--name", "x")
            self.assertEqual(result.returncode, 2)
            self.assertIn("not a directory", result.stderr)

    def test_real_repo_dry_run_lists_files_and_writes_nothing(self) -> None:
        result = run_script(REPO_ROOT, "--section", SECTION, "--name", "zz-scaffold-test-unit")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stdout.count("WOULD CREATE"), len(REQUIRED))
        self.assertFalse((REPO_ROOT / SECTION / "zz-scaffold-test-unit").exists())


if __name__ == "__main__":
    unittest.main()
