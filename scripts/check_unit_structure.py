#!/usr/bin/env python3
"""Report teaching units that lack the documents their section expects.

Each of the six teaching sections has a REQUIRED document set (the files
nearly every unit already has) and a RECOMMENDED set (useful, not yet
universal). A unit missing a required file prints one MISSING line; a
missing recommended file prints one ADVISE line. Known gaps can be listed
in an allowlist so the report stays quiet about them until they are fixed.

A unit whose README.md opens with a "# ... Deprecated" heading is a kept-for-history
stub: it is skipped (one SKIP-DEPRECATED line) instead of reported as missing documents.

Advisory by default (exit 0); --strict exits 1 on any non-allowlisted
MISSING. Read-only, standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    relative/unit/path/DOC.md | reason
Use --emit-allowlist to print the current required gaps in that format.
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path
from typing import Dict, List, Sequence, Tuple

IGNORED_DIRS = {"test_helpers", "tools", "__pycache__", "diagrams"}

# section -> (label, required docs, recommended docs)
SECTIONS: Dict[str, Tuple[str, Tuple[str, ...], Tuple[str, ...]]] = {
    "02-lld-projects": (
        "LLD project",
        ("PROBLEM.md", "APPROACH.md", "DESIGN.md", "STRONG-ANSWER.md", "PITFALLS.md",
         "FOLLOW-UPS.md", "RUBRIC.md", "CODE-WALKTHROUGH.md"),
        (),
    ),
    "04-hld-projects": (
        "HLD project",
        ("PROBLEM.md", "APPROACH.md", "DESIGN.md", "STRONG-ANSWER.md", "PITFALLS.md",
         "FOLLOW-UPS.md", "RUBRIC.md", "COMPARISON.md"),
        ("CAPACITY.md", "CODE-WALKTHROUGH.md"),
    ),
    "03-hld-concepts": (
        "HLD concept",
        ("THEORY.md", "INTERVIEW-QA.md"),
        (),
    ),
    "06-genai-systems/00-concepts": (
        "GenAI concept",
        ("README.md", "INTERVIEW-QA.md"),
        (),
    ),
    "06-genai-systems/01-llm-lld-projects": (
        "GenAI LLD project",
        ("PROBLEM.md", "APPROACH.md", "DESIGN.md", "PITFALLS.md", "FOLLOW-UPS.md", "RUBRIC.md"),
        (),
    ),
    "06-genai-systems/02-llm-hld-projects": (
        "GenAI HLD project",
        ("PROBLEM.md", "APPROACH.md", "DESIGN.md", "RUBRIC.md", "PITFALLS.md"),
        ("COMPARISON.md", "FOLLOW-UPS.md"),
    ),
}


def load_allowlist(path: Path) -> Dict[str, str]:
    entries: Dict[str, str] = {}
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("unit-structure: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    for raw in text.splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        name, _, reason = line.partition("|")
        entries[name.strip()] = reason.strip()
    return entries


def units_in(base: Path) -> List[Path]:
    if not base.is_dir():
        return []
    return sorted(
        p for p in base.iterdir()
        if p.is_dir() and not p.name.startswith(".") and p.name not in IGNORED_DIRS
    )


def is_deprecated(unit: Path) -> bool:
    """A unit whose README opens with a '# ... Deprecated' heading is a kept-for-history stub."""
    readme = unit / "README.md"
    try:
        for line in readme.read_text(encoding="utf-8").splitlines():
            if line.strip():
                return line.startswith("# ") and "deprecated" in line.lower()
    except OSError:
        return False
    return False


def find_gaps(root: Path) -> Tuple[List[Tuple[str, str, str]], List[Tuple[str, str, str]], int]:
    """(required gaps, recommended gaps, unit count); a gap is (path, doc, label)."""
    required_gaps: List[Tuple[str, str, str]] = []
    advise_gaps: List[Tuple[str, str, str]] = []
    unit_count = 0
    for section, (label, required, recommended) in SECTIONS.items():
        for unit in units_in(root / section):
            unit_count += 1
            if is_deprecated(unit):
                continue
            rel = unit.relative_to(root).as_posix()
            for doc in required:
                if not (unit / doc).is_file():
                    required_gaps.append((rel + "/" + doc, doc, label))
            for doc in recommended:
                if not (unit / doc).is_file():
                    advise_gaps.append((rel + "/" + doc, doc, label))
    return required_gaps, advise_gaps, unit_count


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Report units missing expected documents.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' grandfathered gaps.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted MISSING.")
    parser.add_argument("--emit-allowlist", action="store_true",
                        help="Print current required gaps in allowlist format and exit 0.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    root = args.root.resolve()
    required_gaps, advise_gaps, unit_count = find_gaps(root)

    if args.emit_allowlist:
        for path, _doc, label in required_gaps:
            print("%s | grandfathered %s gap" % (path, label))
        return 0

    for section in SECTIONS:
        for unit in units_in(root / section):
            if is_deprecated(unit):
                print("SKIP-DEPRECATED %s: README opens with a Deprecated heading, required docs not expected"
                      % unit.relative_to(root).as_posix())
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    missing = 0
    excused = 0
    for path, doc, label in required_gaps:
        if path in allow:
            excused += 1
            print("ALLOW %s: %s (%s)" % (path, allow[path] or "no reason given", label))
        else:
            missing += 1
            print("MISSING %s: %s required for %s" % (path, doc, label))
    for path, doc, label in advise_gaps:
        print("ADVISE %s: %s recommended for %s" % (path, doc, label))
    known = {p for p, _d, _l in required_gaps}
    stale = sorted(p for p in allow if p not in known)
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but the file exists or the unit is gone" % path)
    print("unit-structure: %d units, %d missing, %d allowlisted, %d advisory, %d stale allowlist entries"
          % (unit_count, missing, excused, len(advise_gaps), len(stale)))
    return 1 if (args.strict and missing) else 0


if __name__ == "__main__":
    raise SystemExit(main())
