#!/usr/bin/env python3
"""Report Markdown prose that spells a common technical term inconsistently.

The check holds a small list of canonical spellings (Kubernetes, PostgreSQL,
gRPC, OAuth, ...). Each term also knows its usual misspellings and spacing
variants ("Postgresql", "Web Socket", "Elastic Search"). A match in prose that
differs from the canonical spelling prints one TERM line.

Not checked: fenced code (any indentation), inline code, link targets, bare URLs, HTML tags,
and any match touching a letter, digit or one of "-_@\\#" on either side, or
a "." "/" ":" directly before it or directly before-and-followed-by a letter or
digit after it (identifiers, file names, package names, host names). A period
that ends a sentence does not hide a match. Skips .git, hidden
folders, docs/backlog and node_modules.

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted finding.
Read-only, standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    relative/path/file.md | reason
"""

from __future__ import annotations

import argparse
import re
import sys
from collections import Counter
from pathlib import Path
from typing import Dict, List, Sequence, Tuple

SKIP_DIRS = {".git", "node_modules", "__pycache__"}
SKIP_PREFIXES = ("docs/backlog/",)

# canonical spelling -> regex source that matches every spelling to review
TERMS: Dict[str, str] = {
    "Kubernetes": r"kubernetes",
    "PostgreSQL": r"postgre ?sql|postgres ?sql",
    "MySQL": r"my ?sql",
    "MongoDB": r"mongo ?db",
    "DynamoDB": r"dynamo ?db",
    "Redis": r"redis",
    "Memcached": r"mem ?cached",
    "Cassandra": r"cassandra",
    "Elasticsearch": r"elastic ?search",
    "RabbitMQ": r"rabbit ?mq",
    "Kafka": r"kafka",
    "ZooKeeper": r"zoo ?keeper",
    "gRPC": r"grpc",
    "GraphQL": r"graph ?ql",
    "OAuth": r"o ?auth",
    "JWT": r"jwt",
    "JSON": r"json",
    "YAML": r"yaml",
    "HTTP": r"http",
    "HTTPS": r"https",
    "TCP": r"tcp",
    "UDP": r"udp",
    "DNS": r"dns",
    "CDN": r"cdn",
    "API": r"api",
    "SQL": r"sql",
    "NoSQL": r"no ?sql|no-sql",
    "WebSocket": r"web ?socket",
    "WebSockets": r"web ?sockets",
    "GitHub": r"git ?hub",
    "GitLab": r"git ?lab",
    "JavaScript": r"java ?script",
    "TypeScript": r"type ?script",
    "Node.js": r"node ?\.? ?js",
    "Docker": r"docker",
    "Terraform": r"terraform",
    "Prometheus": r"prometheus",
    "Grafana": r"grafana",
    "CloudFront": r"cloud ?front",
    "Cloudflare": r"cloud ?flare",
    "PyTorch": r"py ?torch",
    "TensorFlow": r"tensor ?flow",
    "OpenAI": r"open ?ai",
    "LLM": r"llm",
    "LLMs": r"llms",
    "iOS": r"ios",
    "macOS": r"mac ?os",
}

BEFORE = r"A-Za-z0-9\-_./@:\\#"
AFTER = r"A-Za-z0-9\-_@\\#"
COMPILED = [
    (canon, re.compile(r"(?<![%s])(?:%s)(?![%s])(?![./:][A-Za-z0-9])" % (BEFORE, src, AFTER), re.IGNORECASE))
    for canon, src in TERMS.items()
]
FENCE_RE = re.compile(r"^(\s*)(`{3,}|~{3,})")
INLINE_CODE_RE = re.compile(r"`[^`\n]*`")
LINK_TARGET_RE = re.compile(r"\]\([^)\n]*\)|\]\[[^\]\n]*\]|^\s*\[[^\]\n]+\]:\s*\S+")
URL_RE = re.compile(r"(?:https?://|www\.)\S+")
TAG_RE = re.compile(r"<[^>\n]*>")


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except (OSError, UnicodeDecodeError) as error:
        reason = getattr(error, "strerror", None) or error
        print("terminology: cannot read allowlist %s: %s" % (path, reason), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip()] = reason.strip()
    return entries


def prose_lines(text: str) -> List[Tuple[int, str]]:
    """(line number, line with code, links, URLs and tags blanked) for prose lines only."""
    out: List[Tuple[int, str]] = []
    fence = ""
    for number, line in enumerate(text.splitlines(), 1):
        opened = FENCE_RE.match(line)
        if fence:
            if opened and opened.group(2)[0] == fence[0] and len(opened.group(2)) >= len(fence) \
                    and not line.strip()[len(opened.group(2)):].strip():
                fence = ""
            continue
        if opened:
            fence = opened.group(2)
            continue
        for pattern in (INLINE_CODE_RE, LINK_TARGET_RE, URL_RE, TAG_RE):
            line = pattern.sub(lambda m: " " * len(m.group(0)), line)
        out.append((number, line))
    return out


def scan(text: str) -> List[Tuple[int, str, str]]:
    """(line number, spelling found, canonical spelling) for each inconsistent match."""
    found: List[Tuple[int, str, str]] = []
    for number, line in prose_lines(text):
        for canon, pattern in COMPILED:
            for match in pattern.finditer(line):
                if match.group(0) != canon:
                    found.append((number, match.group(0), canon))
    return found


def markdown_files(root: Path) -> List[Path]:
    files: List[Path] = []
    for path in sorted(root.rglob("*.md")):
        rel = path.relative_to(root).as_posix()
        parts = rel.split("/")
        if any(p in SKIP_DIRS or (p.startswith(".") and p != ".github") for p in parts[:-1]):
            continue
        if rel.startswith(SKIP_PREFIXES):
            continue
        if path.is_file():
            files.append(path)
    return files


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Report inconsistent spellings of common technical terms.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' excused files.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted finding.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    root = args.root.resolve()
    if not root.is_dir():
        print("terminology: root %s is not a directory" % root, file=sys.stderr)
        return 2
    allow = load_allowlist(args.allowlist) if args.allowlist else {}

    flagged = 0
    excused = 0
    checked = 0
    per_term: Counter = Counter()
    files_with_findings = set()
    for path in markdown_files(root):
        rel = path.relative_to(root).as_posix()
        try:
            text = path.read_text(encoding="utf-8", errors="replace")
        except OSError as error:
            print("terminology: cannot read %s: %s" % (rel, error.strerror or error), file=sys.stderr)
            return 2
        checked += 1
        for number, found, canon in scan(text):
            if rel in allow:
                excused += 1
                continue
            flagged += 1
            per_term[canon] += 1
            files_with_findings.add(rel)
            print("TERM %s:%d: '%s' should be '%s'" % (rel, number, found, canon))
    known = {path.relative_to(root).as_posix() for path in markdown_files(root)}
    stale = sorted(p for p in allow if p not in known)
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but the file is gone" % path)
    breakdown = ", ".join("%s=%d" % (t, n) for t, n in sorted(per_term.items()))
    print("terminology: checked %d files, %d findings in %d files%s, %d findings allowlisted, %d stale allowlist entries"
          % (checked, flagged, len(files_with_findings), " (" + breakdown + ")" if breakdown else "",
             excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
