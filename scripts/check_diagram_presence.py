#!/usr/bin/env python3
"""Report units that have no Mermaid diagram at all.

For each unit in the six teaching sections the checker counts two things:
.mmd files anywhere under the unit (usually in diagrams/) and fenced
```mermaid blocks inside the unit's Markdown files. A unit with neither gets
one NODIAGRAM line. Allowlist the units whose diagrams are still pending.

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted unit.
Read-only, standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    relative/unit/path | reason
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Tuple

SECTIONS = (
    "02-lld-projects",
    "03-hld-concepts",
    "04-hld-projects",
    "06-genai-systems/00-concepts",
    "06-genai-systems/01-llm-lld-projects",
    "06-genai-systems/02-llm-hld-projects",
)
IGNORED_DIRS = {"test_helpers", "tools", "__pycache__", "node_modules"}
MERMAID_FENCE_RE = re.compile(r"^[ \t]*(?:```|~~~)[ \t]*mermaid\b", re.MULTILINE | re.IGNORECASE)


def count_diagrams(unit: Path) -> Tuple[int, int]:
    """Return (.mmd file count, fenced mermaid block count) under a unit."""
    mmd = 0
    blocks = 0
    for path in unit.rglob("*"):
        parts = set(path.relative_to(unit).parts)
        if not path.is_file() or IGNORED_DIRS & parts or any(p.startswith(".") for p in parts):
            continue
        if path.suffix == ".mmd":
            mmd += 1
        elif path.suffix.lower() == ".md":
            blocks += len(MERMAID_FENCE_RE.findall(path.read_text(encoding="utf-8", errors="replace")))
    return mmd, blocks


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("diagram-presence: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip()] = reason.strip()
    return entries


def collect(root: Path) -> List[Tuple[str, int, int]]:
    rows: List[Tuple[str, int, int]] = []
    for section in SECTIONS:
        base = root / section
        if not base.is_dir():
            continue
        for unit in sorted(p for p in base.iterdir() if p.is_dir() and p.name not in IGNORED_DIRS
                           and p.name != "diagrams" and not p.name.startswith(".")):
            mmd, blocks = count_diagrams(unit)
            rows.append((unit.relative_to(root).as_posix(), mmd, blocks))
    return rows


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Report units with no Mermaid diagram.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' exceptions.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted unit.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    rows = collect(args.root.resolve())
    flagged = 0
    excused = 0
    empty = {unit for unit, mmd, blocks in rows if mmd + blocks == 0}
    for unit, mmd, blocks in rows:
        if mmd + blocks:
            continue
        if unit in allow:
            excused += 1
            print("ALLOW %s: no diagram (%s)" % (unit, allow[unit] or "no reason given"))
        else:
            flagged += 1
            print("NODIAGRAM %s: 0 .mmd files, 0 mermaid blocks" % unit)
    stale = sorted(p for p in allow if p not in empty)
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but unit has a diagram or does not exist" % path)
    print("diagram-presence: %d units, %d without a diagram, %d allowlisted, %d stale allowlist entries"
          % (len(rows), flagged, excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
