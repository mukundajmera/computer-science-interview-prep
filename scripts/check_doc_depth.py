#!/usr/bin/env python3
"""Report unit documents that fall under a word floor.

Advisory by default: prints one THIN line per document below its floor and a
summary, then exits 0. Length is a signal to review, not a quality grade, so
a known short document can be listed in an allowlist with a reason.

Scope: the six teaching sections (LLD, HLD, HLD concepts, GenAI concepts,
GenAI LLD, GenAI HLD). Only the document types in FLOORS are measured, and
only when they sit directly inside a unit folder. Fenced code blocks are not
counted. Read-only, standard library only.

Allowlist format (one entry per line, "#" starts a comment line):
    relative/path/to/DOC.md | reason the short length is intended
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Dict, List, Sequence, Tuple

SECTIONS = (
    "02-lld-projects",
    "03-hld-concepts",
    "04-hld-projects",
    "06-genai-systems/00-concepts",
    "06-genai-systems/01-llm-lld-projects",
    "06-genai-systems/02-llm-hld-projects",
)
DEFAULT_FLOOR = 400
FLOORS: Dict[str, int] = {
    "PROBLEM.md": DEFAULT_FLOOR,
    "PITFALLS.md": DEFAULT_FLOOR,
    "FOLLOW-UPS.md": DEFAULT_FLOOR,
    "RUBRIC.md": DEFAULT_FLOOR,
    "DESIGN.md": DEFAULT_FLOOR,
    "INTERVIEW-QA.md": DEFAULT_FLOOR,
}
FENCE_RE = re.compile(r"^\s*(```|~~~)")
WORD_RE = re.compile(r"\S+")


def count_words(text: str) -> int:
    """Words outside fenced code blocks."""
    total = 0
    in_fence = False
    for line in text.splitlines():
        if FENCE_RE.match(line):
            in_fence = not in_fence
            continue
        if not in_fence:
            total += len(WORD_RE.findall(line))
    return total


def load_allowlist(path: Path) -> Dict[str, str]:
    entries: Dict[str, str] = {}
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("doc-depth: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    for raw in text.splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        name, _, reason = line.partition("|")
        entries[name.strip()] = reason.strip()
    return entries


def unit_dirs(root: Path) -> List[Path]:
    found: List[Path] = []
    for section in SECTIONS:
        base = root / section
        if base.is_dir():
            found.extend(sorted(p for p in base.iterdir() if p.is_dir() and not p.name.startswith(".")))
    return found


def scan(root: Path, floors: Dict[str, int]) -> List[Tuple[str, int, int]]:
    """(relative path, words, floor) for every measured document."""
    rows: List[Tuple[str, int, int]] = []
    for unit in unit_dirs(root):
        for name, floor in floors.items():
            doc = unit / name
            if doc.is_file():
                words = count_words(doc.read_text(encoding="utf-8", errors="replace"))
                rows.append((doc.relative_to(root).as_posix(), words, floor))
    return rows


def parse_args(argv: Sequence[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Report unit documents under their word floor.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' exceptions.")
    parser.add_argument("--floor", type=int, help="Override every floor with one number.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 when a non-allowlisted thin document exists.")
    return parser.parse_args(argv)


def main(argv: Sequence[str] | None = None) -> int:
    args = parse_args(argv if argv is not None else sys.argv[1:])
    floors = {name: args.floor for name in FLOORS} if args.floor else dict(FLOORS)
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    rows = scan(args.root.resolve(), floors)
    thin = 0
    excused = 0
    for path, words, floor in rows:
        if words >= floor:
            continue
        if path in allow:
            excused += 1
            print("ALLOW %s: %d words (floor %d): %s" % (path, words, floor, allow[path] or "no reason given"))
        else:
            thin += 1
            print("THIN %s: %d words (floor %d)" % (path, words, floor))
    stale = sorted(p for p in allow if not any(r[0] == p and r[1] < r[2] for r in rows))
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but at or above its floor, or not found" % path)
    print("doc-depth: checked %d documents, %d thin, %d allowlisted, %d stale allowlist entries" % (len(rows), thin, excused, len(stale)))
    return 1 if (args.strict and thin) else 0


if __name__ == "__main__":
    raise SystemExit(main())
