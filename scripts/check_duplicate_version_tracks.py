#!/usr/bin/env python3
"""Warn when a version track is an exact copy of the previous one.

Advisory only: walks 02-lld-projects/*/(java|python) and
04-hld-projects/*/(java|python), compares each consecutive pair of
version tracks (vN, vN+1) by relative file names and contents, and
prints one WARN line per identical pair. Always exits 0.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Dict, List, Sequence, Tuple

PROJECT_DIRS = ("02-lld-projects", "04-hld-projects")
LANGUAGES = ("java", "python")
SKIP_PARTS = {"__pycache__", ".pytest_cache"}
VERSION_RE = re.compile(r"^v(?P<num>\d+)-(?P<label>.+)$")


def find_version_tracks(language_dir: Path) -> List[Tuple[int, str, Path]]:
    """Version track directories under a language dir, ordered by number."""
    tracks: List[Tuple[int, str, Path]] = []
    if not language_dir.is_dir():
        return tracks
    for child in language_dir.iterdir():
        if not child.is_dir():
            continue
        match = VERSION_RE.match(child.name)
        if match:
            tracks.append((int(match.group("num")), child.name, child))
    tracks.sort(key=lambda item: item[0])
    return tracks


def snapshot_tree(track_dir: Path) -> Dict[str, bytes]:
    """Relative path -> file bytes for every file in a track."""
    snapshot: Dict[str, bytes] = {}
    for path in sorted(track_dir.rglob("*")):
        if not path.is_file():
            continue
        if SKIP_PARTS.intersection(path.parts):
            continue
        relative = path.relative_to(track_dir).as_posix()
        snapshot[relative] = path.read_bytes()
    return snapshot


def find_duplicate_tracks(root: Path) -> List[str]:
    """One WARN line per (project, language, vN, vN+1) identical pair."""
    warnings: List[str] = []
    for project_dir_name in PROJECT_DIRS:
        project_dir = root / project_dir_name
        if not project_dir.is_dir():
            continue
        for project in sorted(p for p in project_dir.iterdir() if p.is_dir()):
            for language in LANGUAGES:
                language_dir = project / language
                tracks = find_version_tracks(language_dir)
                for previous, current in zip(tracks, tracks[1:]):
                    prev_num, prev_name, prev_path = previous
                    curr_num, curr_name, curr_path = current
                    if curr_num != prev_num + 1:
                        continue
                    if snapshot_tree(prev_path) == snapshot_tree(curr_path):
                        warnings.append(
                            "WARN {project}/{language}: {prev} and {curr} "
                            "are identical".format(
                                project=project.name,
                                language=language,
                                prev=prev_name,
                                curr=curr_name,
                            )
                        )
    return warnings


def main(argv: Sequence[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--root",
        type=Path,
        default=Path("."),
        help="repository root (default: current directory)",
    )
    args = parser.parse_args(argv)

    warnings = find_duplicate_tracks(args.root)
    for line in warnings:
        print(line)
    if not warnings:
        print("OK: no version track is an exact copy of the previous one")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
