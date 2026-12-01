#!/usr/bin/env python3
"""Scaffold the document set for a new teaching unit.

Given a section (for example 04-hld-projects) and a unit name, this prints
the files a unit of that section is expected to have, each with a skeleton:
a title and the level-2 headings that most existing units in the section
share for that document type, in the order those units usually use them,
each followed by a TODO placeholder line.

Dry run by default: nothing is written unless --write is given. Existing
files are never overwritten; they are reported as SKIP. The required set
comes from check_unit_structure.py and the heading consensus from
check_doc_headings.py, so a scaffolded unit passes both checkers' shape
rules. The TODO lines are placeholders to replace with real content.

Exit codes: 0 on success, 2 on bad input (unknown section, bad name,
missing root). Standard library only.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Dict, List, Sequence, Tuple

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent))

import check_doc_headings as headings_mod  # noqa: E402
import check_unit_structure as structure_mod  # noqa: E402

NAME_RE = re.compile(r"[a-z0-9][a-z0-9-]*")
SMALL_WORDS = {"and", "of", "to", "vs", "the", "a", "an", "in", "for", "on", "or"}
ACRONYMS = {"api", "hld", "lld", "qps", "sla", "slo", "rag", "llm", "cap", "uml", "cdn", "db",
            "ai", "genai", "faq", "qa", "id", "ui", "sql", "http", "grpc", "tcp"}


def display(normalized: str) -> str:
    words: List[str] = []
    for index, word in enumerate(normalized.split()):
        if word in ACRONYMS:
            words.append(word.upper())
        elif word in SMALL_WORDS and index > 0:
            words.append(word)
        else:
            words.append(word.capitalize())
    return " ".join(words)


def title_from_name(name: str) -> str:
    return " ".join(display(part) for part in name.split("-"))


def ordered_headings(path: Path) -> List[str]:
    text = headings_mod.FENCE_RE.sub("", path.read_text(encoding="utf-8", errors="replace"))
    seen: List[str] = []
    for raw in headings_mod.H2_RE.findall(text):
        norm = headings_mod.normalize(raw)
        if norm and norm not in seen:
            seen.append(norm)
    return seen


def consensus(root: Path, section: str, doc: str, threshold: float, min_units: int) -> List[str]:
    """Headings at least `threshold` of peer units share, by average position."""
    members: List[List[str]] = []
    base = root / section
    if base.is_dir():
        for unit in sorted(base.iterdir()):
            if (unit.is_dir() and unit.name not in structure_mod.IGNORED_DIRS
                    and not unit.name.startswith(".") and (unit / doc).is_file()):
                members.append(ordered_headings(unit / doc))
    if len(members) < min_units:
        return []
    positions: Dict[str, List[int]] = {}
    for heads in members:
        for index, head in enumerate(heads):
            positions.setdefault(head, []).append(index)
    keep = [h for h, where in positions.items() if len(where) / float(len(members)) >= threshold]
    return sorted(keep, key=lambda h: (sum(positions[h]) / float(len(positions[h])), h))


def skeleton(title: str, doc: str, heads: Sequence[str]) -> str:
    stem = doc[:-3] if doc.endswith(".md") else doc
    lines = ["# %s: %s" % (title, display(stem.lower().replace("-", " "))), ""]
    for head in heads:
        lines += ["## " + display(head), "", "TODO: replace this line with the %s content." % display(head).lower(), ""]
    if not heads:
        lines += ["TODO: replace this line with the document content.", ""]
    return "\n".join(lines)


def plan(root: Path, section: str, name: str, include_recommended: bool, threshold: float,
         min_units: int) -> List[Tuple[Path, str]]:
    _label, required, recommended = structure_mod.SECTIONS[section]
    docs = list(required) + (list(recommended) if include_recommended else [])
    title = title_from_name(name)
    out: List[Tuple[Path, str]] = []
    for doc in docs:
        heads = consensus(root, section, doc, threshold, min_units)
        out.append((root / section / name / doc, skeleton(title, doc, heads)))
    return out


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Scaffold the documents for a new unit (dry run by default).")
    parser.add_argument("--section", required=True, help="One of: " + ", ".join(structure_mod.SECTIONS))
    parser.add_argument("--name", required=True, help="Unit folder name: lowercase letters, digits, hyphens.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--write", action="store_true", help="Create the files (default is a dry run).")
    parser.add_argument("--include-recommended", action="store_true",
                        help="Also scaffold the recommended documents.")
    parser.add_argument("--show", action="store_true", help="Print each skeleton in a dry run.")
    parser.add_argument("--threshold", type=float, default=0.7,
                        help="Share of peer units that must have a heading to include it (default 0.7).")
    parser.add_argument("--min-units", type=int, default=5,
                        help="Use no headings for a document type with fewer peers than this (default 5).")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])

    if args.section not in structure_mod.SECTIONS:
        print("scaffold-unit: unknown section %r; choose one of: %s"
              % (args.section, ", ".join(structure_mod.SECTIONS)), file=sys.stderr)
        return 2
    if not NAME_RE.fullmatch(args.name):
        print("scaffold-unit: bad unit name %r; use lowercase letters, digits and hyphens" % args.name,
              file=sys.stderr)
        return 2
    if not 0.0 <= args.threshold <= 1.0:
        print("scaffold-unit: --threshold must be between 0 and 1, got %s" % args.threshold, file=sys.stderr)
        return 2
    if args.min_units < 0:
        print("scaffold-unit: --min-units must not be negative, got %d" % args.min_units, file=sys.stderr)
        return 2
    root = args.root.resolve()
    if not root.is_dir():
        print("scaffold-unit: root %s is not a directory" % root, file=sys.stderr)
        return 2

    files = plan(root, args.section, args.name, args.include_recommended, args.threshold, args.min_units)
    created = 0
    skipped = 0
    for path, content in files:
        rel = path.relative_to(root).as_posix()
        if path.exists():
            skipped += 1
            print("SKIP %s: already exists" % rel)
            continue
        if args.write:
            try:
                path.parent.mkdir(parents=True, exist_ok=True)
                with open(str(path), "x", encoding="utf-8") as handle:
                    handle.write(content)
            except OSError as error:
                print("scaffold-unit: cannot write %s: %s" % (rel, error.strerror or error), file=sys.stderr)
                return 2
            created += 1
            print("CREATE %s" % rel)
        else:
            created += 1
            print("WOULD CREATE %s (%d headings)" % (rel, content.count("\n## ") + (1 if content.startswith("## ") else 0)))
            if args.show:
                print("    " + content.rstrip().replace("\n", "\n    "))
    mode = "wrote" if args.write else "dry run, would create"
    print("scaffold-unit: %s %d files, skipped %d existing" % (mode, created, skipped))
    if not args.write:
        print("scaffold-unit: nothing was written; add --write to create the files")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
