#!/usr/bin/env python3
"""Report docs that point at a section heading that no longer exists.

Two ways a doc names a section:

1. An in-repo link with an anchor, ``[text](./OTHER.md#some-heading)``. The
   anchor must match a heading in the target file, using the GitHub slug rules
   (lower-case, punctuation dropped, spaces to hyphens).
2. Prose that names a heading, ``section "Some Title"`` or ``"Some Title"
   section``. The quoted title must match a heading that exists in some Markdown
   file in the repository. This is the case that catches a renamed heading: the
   doc keeps quoting the old title while the file it points at now says
   something else.

A rename is exactly when this breaks, and a broken reference is invisible until
a reader follows it, so this runs as a hard check. Standard library only,
read-only.

Usage:
    python3 -B scripts/check_doc_section_refs.py [--root .] [--json]
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Dict, List, Sequence, Set, Tuple

SKIP_DIRS = {".git", "node_modules", "__pycache__", ".next", "out", "site-packages"}
HEADING_RE = re.compile(r"^(#{1,6})\s+(.+?)\s*#*\s*$")
ANCHOR_LINK_RE = re.compile(r"\]\(\s*([^)\s]+\.md)#([^)\s]+)\s*\)")
SECTION_QUOTED_RE = re.compile(r'section\s+["\u201c]([^"\u201d]+)["\u201d]')
QUOTED_SECTION_RE = re.compile(r'["\u201c]([^"\u201d]+)["\u201d]\s+section\b')


def normalize_title(title: str) -> str:
    """Compare titles after dropping backticks, markdown emphasis and extra spaces."""
    text = title.replace("`", "").replace("*", "").replace("_", "")
    return " ".join(text.split()).strip().lower()


def slugify(title: str) -> str:
    """Reduce a heading or an anchor to the characters that survive a rename.

    GitHub turns a heading into a lower-case, hyphenated anchor, drops emoji and
    punctuation, and leaves a hyphen where a dropped character sat. Comparing a
    "loose" form (letters and digits only) on both sides accepts those cosmetic
    differences while still catching a heading that was renamed or removed.
    """
    text = title.replace("`", "").replace("*", "").strip().lower()
    text = text.replace("_", "-")
    return re.sub(r"[^a-z0-9]+", "", text)


def markdown_files(root: Path) -> List[Path]:
    found: List[Path] = []
    for path in root.rglob("*.md"):
        if any(part in SKIP_DIRS for part in path.parts):
            continue
        found.append(path)
    return sorted(found)


def headings_of(text: str) -> Tuple[Set[str], Set[str]]:
    titles: Set[str] = set()
    slugs: Set[str] = set()
    for line in text.splitlines():
        match = HEADING_RE.match(line)
        if not match:
            continue
        title = match.group(2)
        titles.add(normalize_title(title))
        slugs.add(slugify(title))
    return titles, slugs


def load_allowlist(path: Path) -> Dict[str, str]:
    """Read 'path | reason' lines; '#' starts a comment."""
    entries: Dict[str, str] = {}
    if not path.is_file():
        return entries
    for line in path.read_text(encoding="utf-8").splitlines():
        stripped = line.strip()
        if not stripped or stripped.startswith("#"):
            continue
        if "|" not in stripped:
            continue
        entry, reason = stripped.split("|", 1)
        entries[entry.strip()] = reason.strip()
    return entries


def finding_path(finding: str) -> str:
    return finding.split(":", 1)[0].strip()


def check(root: Path) -> List[str]:
    findings: List[str] = []
    files = markdown_files(root)
    global_titles: Set[str] = set()
    per_file_slugs: Dict[Path, Set[str]] = {}

    for path in files:
        try:
            text = path.read_text(encoding="utf-8")
        except (OSError, UnicodeDecodeError):
            continue
        titles, slugs = headings_of(text)
        global_titles |= titles
        per_file_slugs[path] = slugs

    for path in files:
        try:
            text = path.read_text(encoding="utf-8")
        except (OSError, UnicodeDecodeError):
            continue
        relative = path.relative_to(root).as_posix()

        for match in ANCHOR_LINK_RE.finditer(text):
            target, anchor = match.group(1), match.group(2)
            if "://" in target:
                continue
            target_path = (path.parent / target).resolve()
            if not target_path.is_file():
                continue  # a missing file is check_markdown_links' job
            slugs = per_file_slugs.get(target_path)
            if slugs is None:
                try:
                    _, slugs = headings_of(target_path.read_text(encoding="utf-8"))
                except (OSError, UnicodeDecodeError):
                    continue
            if slugify(anchor) not in slugs:
                findings.append(
                    "%s: link anchor #%s is not a heading in %s"
                    % (relative, anchor, target_path.relative_to(root).as_posix())
                )

        for pattern in (SECTION_QUOTED_RE, QUOTED_SECTION_RE):
            for match in pattern.finditer(text):
                title = normalize_title(match.group(1))
                if not title:
                    continue
                if title not in global_titles:
                    findings.append(
                        '%s: names the section "%s", which is not a heading anywhere in the repository'
                        % (relative, match.group(1).strip())
                    )

    return findings


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", default=".", help="repository root (default: current directory)")
    parser.add_argument("--json", action="store_true", help="emit JSON")
    parser.add_argument(
        "--allowlist",
        type=Path,
        default=None,
        help="File of 'path | reason' exceptions (default: resources/doc-section-refs-allowlist.txt)",
    )
    args = parser.parse_args(argv)

    root = Path(args.root).resolve()
    allowlist_path = args.allowlist or (root / "resources" / "doc-section-refs-allowlist.txt")
    allowlist = load_allowlist(allowlist_path)
    findings = check(root)

    kept: List[str] = []
    allowlisted: List[str] = []
    for finding in findings:
        if finding_path(finding) in allowlist:
            allowlisted.append(finding)
        else:
            kept.append(finding)

    used = {finding_path(finding) for finding in findings}
    stale = sorted(entry for entry in allowlist if entry not in used)

    if args.json:
        print(json.dumps(
            {
                "root": str(root),
                "findings": kept,
                "allowlisted": allowlisted,
                "stale_allowlist_entries": stale,
            },
            indent=2,
        ))
    else:
        for finding in kept:
            print("SECTION " + finding)
        for entry in stale:
            print("STALE-ALLOWLIST " + entry)
        print(
            "doc-section-refs: %d documents, %d findings, %d allowlisted, %d stale allowlist entries"
            % (len(markdown_files(root)), len(kept), len(allowlisted), len(stale))
        )
    return 1 if kept or stale else 0


if __name__ == "__main__":
    sys.exit(main())
