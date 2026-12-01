"""Tests for scripts/check_coding_problem_report.py."""

import io
import json
import tempfile
import unittest
from contextlib import redirect_stdout, redirect_stderr
from pathlib import Path

from scripts import check_coding_problem_report as rep

BANK = "05-coding-problems/problem-bank"
SOL = {"id": "solution-1", "timeComplexity": {"class": "O(n)"}, "spaceComplexity": {"class": "O(1)"}}


def make(root, name, solutions=(SOL,), cases=1, readme="# T\n\n## Complexity Summary\n", patterns=("array",),
         langs=("java", "python")):
    base = Path(root) / BANK / name
    base.mkdir(parents=True)
    (base / "problem.json").write_text(json.dumps({"patterns": list(patterns)}), encoding="utf-8")
    (base / "solutions.json").write_text(json.dumps({"solutions": list(solutions)}), encoding="utf-8")
    (base / "cases.json").write_text(json.dumps({"cases": [{}] * cases}), encoding="utf-8")
    (base / "README.md").write_text(readme, encoding="utf-8")
    for lang in langs:
        for sol in solutions:
            (base / lang / sol["id"]).mkdir(parents=True)


def run(root, *extra):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        try:
            code = rep.main(["--root", str(root)] + list(extra))
        except SystemExit as exit_info:
            code = exit_info.code
    return code, out.getvalue(), err.getvalue()


class ProblemReportTests(unittest.TestCase):
    def test_complete_problem(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, "lc-0001-a")
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)
            self.assertIn("1 problems, 1 solutions, 1 cases, 0 findings (none)", out)

    def test_each_gap_is_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, "lc-0002-b", solutions=(SOL, {"id": "solution-2"}), cases=0, readme="# T\n",
                 patterns=(), langs=("java",))
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 1)
            for kind in ("NO-PATTERNS", "NO-CASES", "NO-README-COMPLEXITY", "MISSING-LANG", "NO-COMPLEXITY"):
                self.assertIn(kind + " lc-0002-b", out)
            self.assertIn("no python/solution-1 folder", out)
            self.assertIn("(MISSING-LANG=2, NO-CASES=1,", out)

    def test_no_solutions_and_bad_json(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, "lc-0003-c", solutions=())
            make(tmp, "lc-0004-d")
            (Path(tmp) / BANK / "lc-0004-d" / "cases.json").write_text("{nope", encoding="utf-8")
            _, out, _ = run(tmp)
            self.assertIn("NO-SOLUTIONS lc-0003-c", out)
            self.assertIn("BAD-FILE lc-0004-d: cases.json: JSONDecodeError", out)

    def test_table_rows_and_non_problem_dirs_ignored(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, "lc-0001-a")
            (Path(tmp) / BANK / "README.md").write_text("x", encoding="utf-8")
            _, out, _ = run(tmp, "--table")
            self.assertIn("ROW lc-0001-a solutions=1 java=1 python=1 cases=1 readme_complexity=yes patterns=1", out)
            self.assertIn("1 problems", out)

    def test_allowlist_stale_and_unreadable(self):
        with tempfile.TemporaryDirectory() as tmp:
            make(tmp, "lc-0001-a", cases=0)
            allow = Path(tmp) / "allow.txt"
            allow.write_text("lc-0001-a | pending\nlc-9999-z | old\n", encoding="utf-8")
            code, out, _ = run(tmp, "--strict", "--allowlist", str(allow))
            self.assertEqual(code, 0, out)
            self.assertIn("STALE-ALLOW lc-9999-z", out)
            code, _, err = run(tmp, "--allowlist", str(Path(tmp) / "none.txt"))
            self.assertEqual(code, 2)
            self.assertIn("cannot read allowlist", err)


if __name__ == "__main__":
    unittest.main()
