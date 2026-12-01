#!/usr/bin/env python3
"""Report artifact completeness for every coding problem in the problem bank.

For each 05-coding-problems/problem-bank/lc-*/ folder it checks:
  NO-SOLUTIONS   solutions.json lists no solutions
  MISSING-LANG   a solutions.json id has no java/<id>/ or python/<id>/ folder (a folder may exist
                 under a different name; the message lists the folders that are there)
  NO-CASES       cases.json has no cases
  NO-COMPLEXITY  a listed solution has no timeComplexity or spaceComplexity in solutions.json
  NO-README-COMPLEXITY  README.md has no heading that mentions complexity
  NO-PATTERNS    problem.json has no patterns
  BAD-FILE       problem.json, solutions.json or cases.json is missing or not JSON

The last line gives totals: problems, solutions, cases and findings. With
--table it also prints one row per problem (solutions, languages, cases,
complexity section, patterns).

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted finding.
Read-only, standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    lc-0001-two-sum | reason
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Any, Dict, List, Optional, Sequence, Set, Tuple

BANK = Path("05-coding-problems") / "problem-bank"
HEADING_RE = re.compile(r"^#{1,6}\s+.*complexity", re.IGNORECASE | re.MULTILINE)
Finding = Tuple[str, str, str]


def read_json(path: Path) -> Tuple[Optional[Any], Optional[str]]:
    try:
        return json.loads(path.read_text(encoding="utf-8")), None
    except (OSError, ValueError) as error:
        return None, "%s: %s" % (path.name, error.__class__.__name__)


def inspect(problem: Path) -> Tuple[List[Finding], Dict[str, Any]]:
    name = problem.name
    findings: List[Finding] = []
    stats: Dict[str, Any] = {"solutions": 0, "java": 0, "python": 0, "cases": 0, "complexity": False, "patterns": 0}
    meta, error = read_json(problem / "problem.json")
    if error:
        findings.append(("BAD-FILE", name, error))
    elif isinstance(meta, dict):
        stats["patterns"] = len(meta.get("patterns") or [])
    if not stats["patterns"] and not error:
        findings.append(("NO-PATTERNS", name, "problem.json has no patterns"))
    sol, error = read_json(problem / "solutions.json")
    ids: List[str] = []
    stats["solution_complexity"] = True
    if error:
        findings.append(("BAD-FILE", name, error))
    elif isinstance(sol, dict):
        entries = [s for s in (sol.get("solutions") or []) if isinstance(s, dict)]
        ids = [str(s.get("id")) for s in entries]
        for entry in entries:
            if not entry.get("timeComplexity") or not entry.get("spaceComplexity"):
                stats["solution_complexity"] = False
                findings.append(("NO-COMPLEXITY", name, "%s lacks timeComplexity or spaceComplexity" % entry.get("id")))
    stats["solutions"] = len(ids)
    if not ids and not error:
        findings.append(("NO-SOLUTIONS", name, "solutions.json lists no solutions"))
    for lang in ("java", "python"):
        have = [i for i in ids if (problem / lang / i).is_dir()]
        stats[lang] = len(have)
        for missing in sorted(set(ids) - set(have)):
            present = sorted(d.name for d in (problem / lang).iterdir() if d.is_dir()) if (problem / lang).is_dir() else []
            findings.append(("MISSING-LANG", name, "no %s/%s folder (solutions.json id has no matching folder; %s has: %s)"
                             % (lang, missing, lang, ", ".join(present) or "nothing")))
    cases, error = read_json(problem / "cases.json")
    if error:
        findings.append(("BAD-FILE", name, error))
    elif isinstance(cases, dict):
        stats["cases"] = len(cases.get("cases") or [])
    if not stats["cases"] and not error:
        findings.append(("NO-CASES", name, "cases.json has no cases"))
    readme = problem / "README.md"
    if readme.is_file():
        stats["complexity"] = bool(HEADING_RE.search(readme.read_text(encoding="utf-8", errors="replace")))
    if not stats["complexity"]:
        findings.append(("NO-README-COMPLEXITY", name, "README.md has no complexity heading"))
    return findings, stats


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("coding-problem-report: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip()] = reason.strip()
    return entries


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Report coding-problem artifact completeness.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'problem-id | reason' exceptions.")
    parser.add_argument("--table", action="store_true", help="Also print one row per problem.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted finding.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    bank = args.root.resolve() / BANK
    problems = sorted(p for p in bank.glob("lc-*") if p.is_dir()) if bank.is_dir() else []
    flagged = 0
    excused = 0
    by_kind: Dict[str, int] = {}
    used: Set[str] = set()
    totals = {"solutions": 0, "cases": 0}
    for problem in problems:
        findings, stats = inspect(problem)
        totals["solutions"] += stats["solutions"]
        totals["cases"] += stats["cases"]
        if args.table:
            print("ROW %s solutions=%d java=%d python=%d cases=%d readme_complexity=%s patterns=%d" % (
                problem.name, stats["solutions"], stats["java"], stats["python"], stats["cases"],
                "yes" if stats["complexity"] else "no", stats["patterns"]))
        for kind, name, message in findings:
            if name in allow:
                used.add(name)
                excused += 1
            else:
                flagged += 1
                by_kind[kind] = by_kind.get(kind, 0) + 1
                print("%s %s: %s" % (kind, name, message))
    stale = sorted(n for n in allow if n not in used)
    for name in stale:
        print("STALE-ALLOW %s: allowlisted but no finding" % name)
    kinds = ", ".join("%s=%d" % (kind, by_kind[kind]) for kind in sorted(by_kind)) or "none"
    print("coding-problem-report: %d problems, %d solutions, %d cases, %d findings (%s), %d allowlisted, %d stale allowlist entries"
          % (len(problems), totals["solutions"], totals["cases"], flagged, kinds, excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
