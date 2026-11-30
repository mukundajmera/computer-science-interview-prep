import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from typing import Dict, List, Optional


REPO_ROOT = Path(__file__).resolve().parents[2]
LINT_SCRIPT = REPO_ROOT / "04-hld-projects" / "tools" / "lint_pack.py"


def valid_pack_files() -> Dict[str, str]:
    pitfalls = "\n".join(f"- Pitfall item {i}" for i in range(1, 9)) + "\n"
    return {
        "APPROACH.md": "# Approach\n",
        "COMPARISON.md": "# Comparison\n",
        "DESIGN.md": "# Sample System Design\n\n```mermaid\ngraph LR\n  A --> B\n```\n",
        "FOLLOW-UPS.md": "# Follow-Ups\n\n## Mid Level\n- Q1\n\n## Senior Level\n- Q2\n\n## Staff Level\n- Q3\n",
        "PITFALLS.md": f"# Pitfalls\n\n{pitfalls}",
        "PROBLEM.md": "# Problem\n",
        "RUBRIC.md": "# Rubric\n",
        "STRONG-ANSWER.md": "# Strong Answer\n",
    }


def create_pack(
    hld_root: Path,
    name: str,
    overrides: Optional[Dict[str, str]] = None,
    omit: Optional[List[str]] = None,
) -> None:
    pack_dir = hld_root / name
    pack_dir.mkdir(parents=True, exist_ok=True)
    files = valid_pack_files()
    if overrides:
        files.update(overrides)
    omitted = set(omit or [])
    for filename, content in files.items():
        if filename in omitted:
            continue
        (pack_dir / filename).write_text(content, encoding="utf-8")


def parse_table_rows(stdout: str) -> Dict[str, List[str]]:
    rows: Dict[str, List[str]] = {}
    for line in stdout.splitlines():
        if not line.startswith("| "):
            continue
        cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
        if cells and cells[0] != "Pack":
            rows[cells[0]] = cells[1:]
    return rows


class LintPackTest(unittest.TestCase):
    def setup_temp_hld(self, tmp: str) -> Path:
        hld_root = Path(tmp)
        tools_dir = hld_root / "tools"
        tools_dir.mkdir(parents=True, exist_ok=True)
        shutil.copy2(LINT_SCRIPT, tools_dir / "lint_pack.py")
        return hld_root

    def run_linter(self, hld_root: Path, *args: str) -> subprocess.CompletedProcess:
        script_copy = hld_root / "tools" / "lint_pack.py"
        return subprocess.run(
            [sys.executable, str(script_copy), *args],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )

    def test_valid_pack_passes_all_checks(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            create_pack(hld_root, "good-pack")

            default_res = self.run_linter(hld_root)
            all_res = self.run_linter(hld_root, "--all")

        self.assertEqual(default_res.returncode, 0, default_res.stdout + default_res.stderr)
        self.assertEqual(parse_table_rows(default_res.stdout), {})
        self.assertNotIn("fail:", default_res.stdout)
        self.assertEqual(default_res.stdout.splitlines()[-1], "packs=1 failing=0")

        self.assertEqual(all_res.returncode, 0, all_res.stdout + all_res.stderr)
        self.assertEqual(
            parse_table_rows(all_res.stdout),
            {"good-pack": ["True", "True", "True", "True", "True"]},
        )
        self.assertEqual(all_res.stdout.splitlines()[-1], "packs=1 failing=0")

    def test_missing_doc_fails_only_8_docs_column(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            create_pack(hld_root, "missing-doc", omit=["COMPARISON.md"])

            res = self.run_linter(hld_root)

        self.assertEqual(res.returncode, 0, res.stdout + res.stderr)
        self.assertEqual(
            parse_table_rows(res.stdout),
            {"missing-doc": ["False", "True", "True", "True", "True"]},
        )
        self.assertIn("fail: missing-doc: 8 Docs", res.stdout)
        self.assertEqual(res.stdout.count("fail: missing-doc:"), 1)
        self.assertEqual(res.stdout.splitlines()[-1], "packs=1 failing=1")

    def test_missing_design_heading_fails_only_design_column(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            create_pack(
                hld_root,
                "bad-design-heading",
                overrides={
                    "DESIGN.md": "# System Architecture\n\n```mermaid\ngraph LR\n  A --> B\n```\n"
                },
            )

            res = self.run_linter(hld_root)

        self.assertEqual(res.returncode, 0, res.stdout + res.stderr)
        self.assertEqual(
            parse_table_rows(res.stdout),
            {"bad-design-heading": ["True", "False", "True", "True", "True"]},
        )
        self.assertIn("fail: bad-design-heading: DESIGN", res.stdout)
        self.assertEqual(res.stdout.count("fail: bad-design-heading:"), 1)

    def test_missing_mermaid_fails_only_mermaid_column(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            create_pack(
                hld_root,
                "no-mermaid",
                overrides={"DESIGN.md": "# Sample System Design\n\nNo diagram here.\n"},
            )

            res = self.run_linter(hld_root)

        self.assertEqual(res.returncode, 0, res.stdout + res.stderr)
        self.assertEqual(
            parse_table_rows(res.stdout),
            {"no-mermaid": ["True", "True", "False", "True", "True"]},
        )
        self.assertIn("fail: no-mermaid: Mermaid", res.stdout)
        self.assertEqual(res.stdout.count("fail: no-mermaid:"), 1)

    def test_fewer_than_8_pitfalls_fails_only_pitfalls_column(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            seven_bullets = "\n".join(f"- Pitfall {i}" for i in range(1, 8)) + "\n"
            create_pack(
                hld_root,
                "few-pitfalls",
                overrides={"PITFALLS.md": f"# Pitfalls\n\n{seven_bullets}"},
            )

            res = self.run_linter(hld_root)

        self.assertEqual(res.returncode, 0, res.stdout + res.stderr)
        self.assertEqual(
            parse_table_rows(res.stdout),
            {"few-pitfalls": ["True", "True", "True", "False", "True"]},
        )
        self.assertIn("fail: few-pitfalls: PITFALLS", res.stdout)
        self.assertEqual(res.stdout.count("fail: few-pitfalls:"), 1)

    def test_missing_followups_level_fails_only_followups_column(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            create_pack(
                hld_root,
                "missing-staff",
                overrides={
                    "FOLLOW-UPS.md": "# Follow-Ups\n\n## Mid Level\n- Q1\n\n## Senior Level\n- Q2\n"
                },
            )

            res = self.run_linter(hld_root)

        self.assertEqual(res.returncode, 0, res.stdout + res.stderr)
        self.assertEqual(
            parse_table_rows(res.stdout),
            {"missing-staff": ["True", "True", "True", "True", "False"]},
        )
        self.assertIn("fail: missing-staff: FOLLOW-UPS", res.stdout)
        self.assertEqual(res.stdout.count("fail: missing-staff:"), 1)

    def test_thirty_failing_packs_are_all_reported_without_cap(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            create_pack(hld_root, "aaa-passing-pack")
            for idx in range(1, 31):
                create_pack(
                    hld_root,
                    f"failing-pack-{idx:02d}",
                    overrides={"FOLLOW-UPS.md": "# Follow-Ups\n\n## Mid\n"},
                )

            default_res = self.run_linter(hld_root)
            all_res = self.run_linter(hld_root, "--all")

        default_rows = parse_table_rows(default_res.stdout)
        all_rows = parse_table_rows(all_res.stdout)

        self.assertEqual(len(default_rows), 30)
        self.assertNotIn("aaa-passing-pack", default_rows)
        self.assertIn("failing-pack-30", default_rows)
        self.assertEqual(default_res.stdout.splitlines()[-1], "packs=31 failing=30")

        self.assertEqual(len(all_rows), 31)
        self.assertIn("aaa-passing-pack", all_rows)
        self.assertIn("failing-pack-30", all_rows)
        self.assertEqual(all_res.stdout.splitlines()[-1], "packs=31 failing=30")

    def test_strict_exit_codes(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            hld_root = self.setup_temp_hld(tmp)
            create_pack(hld_root, "good-pack")
            pass_res = self.run_linter(hld_root, "--strict")

            create_pack(hld_root, "bad-pack", omit=["RUBRIC.md"])
            fail_res = self.run_linter(hld_root, "--strict")
            non_strict_res = self.run_linter(hld_root)

        self.assertEqual(pass_res.returncode, 0, pass_res.stdout + pass_res.stderr)
        self.assertEqual(fail_res.returncode, 1, fail_res.stdout + fail_res.stderr)
        self.assertEqual(non_strict_res.returncode, 0, non_strict_res.stdout + non_strict_res.stderr)


if __name__ == "__main__":
    unittest.main()
