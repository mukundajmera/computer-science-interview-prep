#!/usr/bin/env python3
"""Print content counts per teaching section so READMEs can cite real numbers.

For each of the six teaching sections it prints: units, Markdown docs, words
in those docs, diagrams (.mmd files plus fenced mermaid blocks), version track
folders (v1*, v2*, v3* under java or python), and test files. Output goes to
stdout only; the script never writes a file. Use --format json for a machine
readable form. Read-only, standard library only.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Sequence

SECTIONS = (
    "02-lld-projects",
    "03-hld-concepts",
    "04-hld-projects",
    "06-genai-systems/00-concepts",
    "06-genai-systems/01-llm-lld-projects",
    "06-genai-systems/02-llm-hld-projects",
)
FIELDS = ("units", "docs", "words", "diagrams", "tracks", "tests")
IGNORED_DIRS = {"test_helpers", "tools", "__pycache__", "node_modules", "diagrams"}
TRACK_RE = re.compile(r"^v[123](?:[-_].*)?$")
FENCE_RE = re.compile(r"^[ \t]*(?:```|~~~)[ \t]*mermaid\b", re.MULTILINE | re.IGNORECASE)
TEST_NAME_RE = re.compile(r"(^test_.*\.py$|.*_test\.py$|.*Test\.java$|.*Tests\.java$|^Test.*\.java$)")
# TestHelper.java, TestUtils.java and similar support classes start with "Test" but hold no tests.
TEST_SUPPORT_RE = re.compile(r"^Test.*(Helper|Helpers|Util|Utils|Data|Fixture|Fixtures|Base|Support)\.java$")


def hidden(parts: Sequence[str]) -> bool:
    return any(part.startswith(".") for part in parts)


def unit_stats(unit: Path) -> Dict[str, int]:
    stats = {field: 0 for field in FIELDS}
    stats["units"] = 1
    for path in unit.rglob("*"):
        rel = path.relative_to(unit)
        parts = rel.parts
        if hidden(parts) or "__pycache__" in parts or "node_modules" in parts:
            continue
        if path.is_dir():
            if TRACK_RE.match(path.name) and len(parts) == 2 and parts[0] in ("java", "python"):
                stats["tracks"] += 1
            continue
        if not path.is_file():
            continue  # broken symlink or special file
        if path.suffix.lower() == ".mmd":
            stats["diagrams"] += 1
        elif path.suffix.lower() == ".md":
            try:
                text = path.read_text(encoding="utf-8", errors="replace")
            except OSError as error:
                print("content-stats: cannot read %s: %s" % (path, error.strerror or error), file=sys.stderr)
                raise SystemExit(2)
            stats["diagrams"] += len(FENCE_RE.findall(text))
            if len(parts) == 1:
                stats["docs"] += 1
                stats["words"] += len(text.split())
        if TEST_NAME_RE.match(path.name) and not TEST_SUPPORT_RE.match(path.name):
            stats["tests"] += 1
    return stats


def collect(root: Path) -> Dict[str, Dict[str, int]]:
    result: Dict[str, Dict[str, int]] = {}
    for section in SECTIONS:
        total = {field: 0 for field in FIELDS}
        base = root / section
        if base.is_dir():
            for unit in sorted(p for p in base.iterdir() if p.is_dir() and p.name not in IGNORED_DIRS
                               and not p.name.startswith(".")):
                for field, value in unit_stats(unit).items():
                    total[field] += value
        result[section] = total
    return result


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Print content counts per teaching section.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--format", choices=("text", "json"), default="text", help="Output format.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    root = args.root.resolve()
    if not root.is_dir():
        print("content-stats: root %s is not a directory" % root, file=sys.stderr)
        return 2
    stats = collect(root)
    if args.format == "json":
        print(json.dumps(stats, indent=2, sort_keys=True))
        return 0
    width = max(len(section) for section in SECTIONS)
    print("%-*s %s" % (width, "section", " ".join("%8s" % f for f in FIELDS)))
    for section in SECTIONS:
        print("%-*s %s" % (width, section, " ".join("%8d" % stats[section][f] for f in FIELDS)))
    print("%-*s %s" % (width, "total", " ".join("%8d" % sum(stats[s][f] for s in SECTIONS) for f in FIELDS)))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
