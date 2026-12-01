#!/usr/bin/env python3
"""Flag long paragraphs that appear word for word in more than two documents.

Unit docs should be original prose. A paragraph counts when it has at least
--min-words words (default 40) after whitespace and case are normalized, and
it is reported when it appears in more than --max-docs documents (default 2).
Code fences, tables, headings and front matter are not paragraphs. One
DUPLICATE line is printed per repeated paragraph with its document count,
its id, a short excerpt and the first few files.

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted repeat.
Skips .git, hidden folders, node_modules and docs/backlog. Read-only,
standard library only.

Allowlist format, one entry per line ("#" starts a comment): the paragraph
id printed on each DUPLICATE line (a 10 character hash of the normalized
paragraph), then a reason:
    0123456789 | reason
"""

from __future__ import annotations

import argparse
import hashlib
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set

SKIP_DIRS = {".git", "node_modules", "__pycache__"}
SKIP_PREFIXES = ("docs/backlog/",)
FENCE_RE = re.compile(r"^[ \t]*(```|~~~)")
EXCERPT_WORDS = 12


def paragraphs(text: str) -> List[str]:
    """Return normalized plain-text paragraphs (no code, tables, headings)."""
    result: List[str] = []
    current: List[str] = []
    in_fence = False
    fence = ""

    def flush() -> None:
        if current:
            result.append(" ".join(" ".join(current).lower().split()))
            current.clear()

    lines = text.splitlines()
    if lines and lines[0].strip() == "---":
        for number in range(1, len(lines)):
            if lines[number].strip() == "---":
                lines = lines[number + 1:]
                break
    for line in lines:
        match = FENCE_RE.match(line)
        if match:
            marker = match.group(1)
            if not in_fence:
                flush()
                in_fence, fence = True, marker
            elif marker == fence:
                in_fence = False
            continue
        if in_fence:
            continue
        stripped = line.strip()
        if not stripped:
            flush()
        elif stripped.startswith(("#", "|")):
            flush()
        else:
            current.append(stripped)
    flush()
    return result


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("doc-duplication: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip().lower()] = reason.strip()
    return entries


def markdown_files(root: Path) -> List[Path]:
    found = []
    for path in sorted(root.rglob("*.md")):
        rel = path.relative_to(root)
        if SKIP_DIRS & set(rel.parts) or any(part.startswith(".") for part in rel.parts):
            continue
        if rel.as_posix().startswith(SKIP_PREFIXES) or not path.is_file():
            continue
        found.append(path)
    return found


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Flag long paragraphs repeated across documents.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--min-words", type=int, default=40, help="Shortest paragraph to compare (default 40).")
    parser.add_argument("--max-docs", type=int, default=2,
                        help="Report a paragraph found in more than this many documents (default 2).")
    parser.add_argument("--allowlist", type=Path, help="File of 'excerpt | reason' exceptions.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted repeat.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    root = args.root.resolve()
    files = markdown_files(root)
    seen: Dict[str, Set[str]] = {}
    for path in files:
        rel = path.relative_to(root).as_posix()
        for para in paragraphs(path.read_text(encoding="utf-8", errors="replace")):
            if len(para.split()) >= args.min_words:
                seen.setdefault(para, set()).add(rel)
    flagged = 0
    excused = 0
    used: Set[str] = set()
    for para in sorted(seen, key=lambda p: (-len(seen[p]), p)):
        docs = sorted(seen[para])
        if len(docs) <= args.max_docs:
            continue
        key = hashlib.sha1(para.encode("utf-8")).hexdigest()[:10]
        excerpt = " ".join(para.split()[:EXCERPT_WORDS])
        if key in allow:
            used.add(key)
            excused += 1
            continue
        flagged += 1
        more = "" if len(docs) <= 3 else " (+%d more)" % (len(docs) - 3)
        print("DUPLICATE %s %d docs: \"%s ...\" in %s%s" % (key, len(docs), excerpt, ", ".join(docs[:3]), more))
    stale = sorted(k for k in allow if k not in used)
    for key in stale:
        print("STALE-ALLOW %s: allowlisted but no repeated paragraph found" % key)
    print("doc-duplication: %d documents, %d repeated paragraphs, %d allowlisted, %d stale allowlist entries"
          % (len(files), flagged, excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
