#!/usr/bin/env python3
"""Report units whose documents miss the level-2 headings their peers share.

For each section and document type (DESIGN.md, PITFALLS.md, ...), a heading
is "expected" when at least --threshold of the units in that section that
have the document also have it. Headings are compared after dropping
numbering, emoji, punctuation and text in parentheses, so "## 5. 🏗️ High-Level
Architecture" and "## High-level architecture" match. A unit missing an
expected heading gets one HEADING line. This is a consistency signal: a
unit may have a good reason to differ, so list it in the allowlist.

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted gap.
Read-only, standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    relative/unit/path/DOC.md | reason
"""

from __future__ import annotations

import argparse
import re
import sys
from collections import Counter
from pathlib import Path
from typing import Dict, List, Sequence, Set, Tuple

SECTIONS = (
    "02-lld-projects",
    "03-hld-concepts",
    "04-hld-projects",
    "06-genai-systems/00-concepts",
    "06-genai-systems/01-llm-lld-projects",
    "06-genai-systems/02-llm-hld-projects",
)
DOCS = ("PROBLEM.md", "APPROACH.md", "DESIGN.md", "STRONG-ANSWER.md", "PITFALLS.md",
        "FOLLOW-UPS.md", "RUBRIC.md", "COMPARISON.md", "CODE-WALKTHROUGH.md", "THEORY.md",
        "INTERVIEW-QA.md")
IGNORED_DIRS = {"test_helpers", "tools", "__pycache__", "diagrams"}
H2_RE = re.compile(r"^## +(.+?)\s*#*\s*$", re.MULTILINE)
FENCE_RE = re.compile(r"^(```|~~~).*?^\1[ \t]*$", re.MULTILINE | re.DOTALL)
PAREN_RE = re.compile(r"\([^)]*\)")


def normalize(heading: str) -> str:
    text = PAREN_RE.sub(" ", heading.lower())
    text = re.sub(r"^\s*\d+[.)]?\s*", "", text)
    text = re.sub(r"[^a-z0-9 ]+", " ", text)
    return " ".join(text.split())


def headings_of(path: Path) -> Set[str]:
    text = FENCE_RE.sub("", path.read_text(encoding="utf-8", errors="replace"))
    return {n for n in (normalize(h) for h in H2_RE.findall(text)) if n}


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("doc-headings: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip()] = reason.strip()
    return entries


def collect(root: Path) -> List[Tuple[str, str, Set[str]]]:
    """(section, relative doc path, normalized headings) for every measured document."""
    rows: List[Tuple[str, str, Set[str]]] = []
    for section in SECTIONS:
        base = root / section
        if not base.is_dir():
            continue
        for unit in sorted(p for p in base.iterdir() if p.is_dir() and p.name not in IGNORED_DIRS
                           and not p.name.startswith(".")):
            for doc in DOCS:
                path = unit / doc
                if path.is_file():
                    rows.append((section, path.relative_to(root).as_posix(), headings_of(path)))
    return rows


def find_gaps(rows: List[Tuple[str, str, Set[str]]], threshold: float, min_units: int
              ) -> List[Tuple[str, List[str]]]:
    groups: Dict[Tuple[str, str], List[Tuple[str, Set[str]]]] = {}
    for section, rel, heads in rows:
        groups.setdefault((section, rel.rsplit("/", 1)[1]), []).append((rel, heads))
    gaps: List[Tuple[str, List[str]]] = []
    for (_section, _doc), members in sorted(groups.items()):
        if len(members) < min_units:
            continue
        counts: Counter = Counter(h for _rel, heads in members for h in heads)
        expected = sorted(h for h, n in counts.items() if n / float(len(members)) >= threshold)
        for rel, heads in members:
            missing = [h for h in expected if h not in heads]
            if missing:
                gaps.append((rel, missing))
    return gaps


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Report units missing headings their peers share.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--threshold", type=float, default=0.7,
                        help="Share of peer units that must have a heading to expect it (default 0.7).")
    parser.add_argument("--min-units", type=int, default=5,
                        help="Skip a document type with fewer peer units than this (default 5).")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' exceptions.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted gap.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    rows = collect(args.root.resolve())
    gaps = find_gaps(rows, args.threshold, args.min_units)
    flagged = 0
    excused = 0
    for rel, missing in gaps:
        if rel in allow:
            excused += 1
            print("ALLOW %s: %s" % (rel, allow[rel] or "no reason given"))
        else:
            flagged += 1
            print("HEADING %s: missing %s" % (rel, ", ".join("'%s'" % m for m in missing)))
    stale = sorted(p for p in allow if p not in {r for r, _m in gaps})
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but no gap found" % path)
    print("doc-headings: checked %d documents, %d with gaps, %d allowlisted, %d stale allowlist entries"
          % (len(rows), flagged, excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
