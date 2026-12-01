#!/usr/bin/env python3
"""Report Markdown code fences with no language tag or a tag that fits badly.

  UNTAGGED  an opening fence has no language tag
  MISMATCH  the tag is python or java but the code looks like the other one

The mismatch test is a small heuristic. It scores the block for Java signs
(semicolons ending lines, "public class", "System.out", typed declarations)
and Python signs ("def name(...):", "self.", "import x" without a semicolon,
lines ending in a colon). A block is a mismatch only when the other language
scores at least 2 and the tagged language scores 0, so short or mixed
snippets are left alone.

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted finding.
Skips .git, hidden folders, docs/backlog and node_modules. Read-only,
standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    relative/path/file.md | reason
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set, Tuple

SKIP_DIRS = {".git", "node_modules", "__pycache__"}
SKIP_PREFIXES = ("docs/backlog/",)
OPEN_RE = re.compile(r"^( {0,3})(`{3,}|~{3,})[ \t]*([^\s`]*)[^`]*$")
JAVA_SIGNS = (
    re.compile(r"\b(public|private|protected)\s+(static\s+)?(final\s+)?[\w<>\[\], ?]+\s+\w+\s*\("),
    re.compile(r"\bpublic\s+(class|interface|enum)\b"),
    re.compile(r"System\.out\."),
    re.compile(r"\b(String|int|long|double|boolean|void)\s+\w+\s*(=|;|\()"),
    re.compile(r"\bnew\s+[A-Z]\w*(<[^>]*>)?\("),
)
PYTHON_SIGNS = (
    re.compile(r"^\s*def\s+\w+\(.*\)\s*(->\s*[^:]+)?:\s*$"),
    re.compile(r"^\s*class\s+\w+(\(.*\))?:\s*$"),
    re.compile(r"\bself\.\w+"),
    re.compile(r"^\s*(from\s+[\w.]+\s+)?import\s+[\w., ]+\s*$"),
    re.compile(r"^\s*(if|elif|else|for|while|try|except|with)\b.*:\s*$"),
    re.compile(r"^\s*print\("),
)


def score(lines: List[str], signs) -> int:
    return sum(1 for line in lines for sign in signs if sign.search(line))


def java_score(lines: List[str]) -> int:
    base = score(lines, JAVA_SIGNS)
    semis = sum(1 for line in lines if line.rstrip().endswith(";"))
    return base + (1 if semis >= 2 else 0)


def scan(text: str) -> List[Tuple[int, str, List[str]]]:
    """Return (line number, tag, body lines) for every fenced block."""
    blocks: List[Tuple[int, str, List[str]]] = []
    lines = text.splitlines()
    index = 0
    while index < len(lines):
        match = OPEN_RE.match(lines[index])
        if not match:
            index += 1
            continue
        marker = match.group(2)
        start = index + 1
        body: List[str] = []
        index += 1
        while index < len(lines):
            stripped = lines[index].strip()
            if stripped.startswith(marker[0] * len(marker)) and set(stripped) == {marker[0]}:
                break
            body.append(lines[index])
            index += 1
        blocks.append((start, match.group(3).lower(), body))
        index += 1
    return blocks


def classify(tag: str, body: List[str]) -> Optional[str]:
    if tag in ("python", "py"):
        if java_score(body) >= 2 and score(body, PYTHON_SIGNS) == 0:
            return "tagged python but the code looks like Java"
    elif tag == "java":
        if score(body, PYTHON_SIGNS) >= 2 and java_score(body) == 0:
            return "tagged java but the code looks like Python"
    return None


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("code-fences: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip()] = reason.strip()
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
    parser = argparse.ArgumentParser(description="Report untagged or mismatched Markdown code fences.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' exceptions.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted finding.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    root = args.root.resolve()
    flagged = 0
    excused = 0
    used: Set[str] = set()
    files = markdown_files(root)
    blocks_seen = 0
    for path in files:
        rel = path.relative_to(root).as_posix()
        for number, tag, body in scan(path.read_text(encoding="utf-8", errors="replace")):
            blocks_seen += 1
            if not tag:
                kind, message = "UNTAGGED", "code fence has no language tag"
            else:
                reason = classify(tag, body)
                if not reason:
                    continue
                kind, message = "MISMATCH", reason
            if rel in allow:
                used.add(rel)
                excused += 1
            else:
                flagged += 1
                print("%s %s:%d: %s" % (kind, rel, number, message))
    stale = sorted(p for p in allow if p not in used)
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but no finding" % path)
    print("code-fences: %d files, %d blocks, %d findings, %d allowlisted, %d stale allowlist entries"
          % (len(files), blocks_seen, flagged, excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
