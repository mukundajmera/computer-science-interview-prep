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

Known limits, stated rather than hidden:
- The prose rule only catches a rename when the sentence links the file it is
  talking about, or when the old title appears nowhere else in the repository.
  A doc that quotes a stale title with no link, while another file still has a
  heading by that name, is not reported.
- Anchors are compared in a loose form (letters and digits only), so two
  headings that differ only in punctuation share an anchor here and a link to
  either is accepted.
- Every Markdown link on the sentence's line counts as a target, so a line that
  links two files while naming one section will flag the other. Nothing in the
  tree does that today; it is a latent false failure, not a defect being fixed.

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
HTML_ANCHOR_RE = re.compile(r"<a\s[^>]*?(?:id|name)\s*=\s*[\"']([^\"']+)[\"']", re.IGNORECASE)
NUMBERING_RE = re.compile(r"^\s*\d+[.)]\s*")
ANCHOR_LINK_RE = re.compile(r"\]\(\s*([^)\s]+\.md)#([^)\s]+)\s*\)")
MD_LINK_RE = re.compile(r"\]\(\s*([^)\s]+\.md)(?:#[^)\s]*)?\s*\)")
SECTION_QUOTED_RE = re.compile(r'section\s+["\u201c]([^"\u201d]+)["\u201d]')
QUOTED_SECTION_RE = re.compile(r'["\u201c]([^"\u201d]+)["\u201d]\s+section\b')


def normalize_title(title: str) -> str:
    """Compare titles after dropping numbering, backticks, emphasis and extra spaces."""
    text = title.replace("`", "").replace("*", "").replace("_", "")
    text = " ".join(text.split()).strip()
    return NUMBERING_RE.sub("", text).strip().lower()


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
        slugs.add(slugify(NUMBERING_RE.sub("", title)))
    # An explicit HTML anchor is a real target even though it is not a heading:
    # authors add one exactly so a stable anchor survives a heading rename.
    for anchor in HTML_ANCHOR_RE.findall(text):
        slugs.add(slugify(anchor))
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
                line_start = text.rfind("\n", 0, match.start()) + 1
                line_end = text.find("\n", match.end())
                line = text[line_start:line_end if line_end != -1 else len(text)]
                targets = [
                    (path.parent / linked).resolve()
                    for linked in MD_LINK_RE.findall(line)
                    if "://" not in linked
                ]
                if targets:
                    # The sentence links the doc it is talking about, so the title
                    # must be a heading in that file. A twin unit with a
                    # same-named heading must not excuse it.
                    missing = []
                    for target in targets:
                        slugs = per_file_slugs.get(target)
                        if slugs is None:
                            try:
                                _, slugs = headings_of(target.read_text(encoding="utf-8"))
                            except (OSError, UnicodeDecodeError):
                                continue
                        if slugify(match.group(1)) not in slugs:
                            missing.append(target.relative_to(root).as_posix())
                    if missing:
                        findings.append(
                            '%s: names the section "%s", which is not a heading in %s'
                            % (relative, match.group(1).strip(), ", ".join(sorted(missing)))
                        )
                elif title not in global_titles:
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
