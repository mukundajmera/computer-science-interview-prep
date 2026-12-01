#!/usr/bin/env python3
"""Report units that miss a v1/v2/v3 code track or tests for a track.

A unit is any directory that holds a language folder (java or python) with
version-track folders in it. A track folder is any folder named v1*, v2* or
v3* (v1-basic, v2-extended, v2-scaled, v3-distributed, v2_extended, v2, ...),
so the checker does not depend on one naming scheme. Per unit and language it
reports:

  TRACK  a v1, v2 or v3 track is missing
  TESTS  a track has no tests

Tests for a track count when the language's tests/ folder has a non-empty
folder named like the track, or a test file whose name carries the track
number (for example test_x_v2.py or TestV2Foo.java). Tests with no version
marker count for v1. In GenAI units (06-genai-systems) only Python is
expected, so a missing java folder is not reported.

Gap: a unit with no v* track folder in any language is not found at all, so it
receives no TRACK finding (the unit-structure checker covers missing code).

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted finding.
Read-only, standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    relative/unit/path | reason
Use "relative/unit/path/lang" to excuse one language only.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set, Tuple

LANGS = ("java", "python")
TRACKS = ("1", "2", "3")
TRACK_RE = re.compile(r"^v([123])(?:[-_].*)?$")
IGNORED_DIRS = {"test_helpers", "tools", "__pycache__", "diagrams", "node_modules"}
GENAI_PREFIX = "06-genai-systems"
SKIP_PARTS = {".git", ".github", "docs", "scripts", "resources"}
MARKER_RE = re.compile(r"(?<![a-z0-9])v([123])(?![0-9])|V([123])(?![0-9])")


def track_dirs(lang_dir: Path) -> Dict[str, List[Path]]:
    found: Dict[str, List[Path]] = {}
    for child in sorted(lang_dir.iterdir()):
        match = TRACK_RE.match(child.name)
        if child.is_dir() and match:
            found.setdefault(match.group(1), []).append(child)
    return found


def test_files(tests_dir: Path) -> List[Path]:
    return [p for p in sorted(tests_dir.rglob("*"))
            if p.is_file() and p.name != "__init__.py" and "__pycache__" not in p.parts
            and ("test" in p.name.lower())]


def tracks_with_tests(lang_dir: Path) -> Set[str]:
    covered: Set[str] = set()
    tests_dir = lang_dir / "tests"
    if not tests_dir.is_dir():
        return covered
    for sub in tests_dir.iterdir():
        match = TRACK_RE.match(sub.name)
        if sub.is_dir() and match and any(p.is_file() and p.name != "__init__.py" for p in sub.rglob("*")):
            covered.add(match.group(1))
    for path in test_files(tests_dir):
        rel = path.relative_to(tests_dir)
        text = "/".join(rel.parts)
        marks = {a or b for a, b in MARKER_RE.findall(text.replace("_", " ").replace("-", " "))}
        marks |= {m for m in TRACKS if re.search(r"(?:(?<![A-Za-z0-9])v|V)%s(?![0-9])" % m, text)}
        covered |= marks if marks else {"1"}
    return covered


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("version-tracks: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip()] = reason.strip()
    return entries


def find_units(root: Path) -> Dict[str, Dict[str, Path]]:
    """Map unit relative path -> {lang: lang dir} for every unit with a track folder."""
    units: Dict[str, Dict[str, Path]] = {}
    for lang in LANGS:
        for lang_dir in sorted(root.rglob(lang)):
            rel = lang_dir.relative_to(root)
            if not lang_dir.is_dir() or SKIP_PARTS & set(rel.parts) or IGNORED_DIRS & set(rel.parts):
                continue
            if any(part.startswith(".") for part in rel.parts) or not track_dirs(lang_dir):
                continue
            units.setdefault(rel.parent.as_posix(), {})[lang] = lang_dir
    return units


def findings(root: Path) -> Tuple[List[Tuple[str, str, str]], int]:
    """(key, kind, message) findings plus the number of unit-language pairs checked."""
    out: List[Tuple[str, str, str]] = []
    checked = 0
    for unit, langs in sorted(find_units(root).items()):
        genai = unit.startswith(GENAI_PREFIX)
        for lang in LANGS:
            if lang == "java" and genai:
                continue
            key = "%s/%s" % (unit, lang)
            if lang not in langs:
                out.append((key, "TRACK", "no %s track folders found (%s is expected outside GenAI units)" % (lang, lang)))
                continue
            checked += 1
            tracks = track_dirs(langs[lang])
            covered = tracks_with_tests(langs[lang])
            for number in TRACKS:
                if number not in tracks:
                    out.append((key, "TRACK", "missing v%s track" % number))
                elif number not in covered:
                    out.append((key, "TESTS", "v%s has no tests" % number))
    return out, checked


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Report units missing v1/v2/v3 tracks or tests.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' exceptions.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted finding.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    found, checked = findings(args.root.resolve())
    flagged = 0
    excused = 0
    keys_seen: Set[str] = set()
    for key, kind, message in found:
        unit = key.rsplit("/", 1)[0]
        hit = key if key in allow else (unit if unit in allow else None)
        if hit:
            keys_seen.add(hit)
            excused += 1
            print("ALLOW %s: %s %s (%s)" % (key, kind, message, allow[hit] or "no reason given"))
        else:
            flagged += 1
            print("%s %s: %s" % (kind, key, message))
    stale = sorted(p for p in allow if p not in keys_seen)
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but no finding" % path)
    print("version-tracks: %d unit-language pairs, %d findings, %d allowlisted, %d stale allowlist entries"
          % (checked, flagged, excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
