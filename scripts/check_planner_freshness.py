#!/usr/bin/env python3
"""Check that README trackers, section READMEs, GenAI READMEs, and study plans
match the actual directories in the repository.

Advisory by default (exit 0) so repo-smoke.yml can ratchet the finding count
while existing drift is resolved; pass --strict to exit 1 on any finding.
Read-only, Python 3.8 standard library only.

Usage:
    python3 -B scripts/check_planner_freshness.py [--root .] [--strict] [--json]
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set, Tuple

IGNORED_DIRS = {"test_helpers", "tools", "__pycache__", "node_modules", "diagrams"}
PATTERN_CATEGORIES = ("creational", "structural", "behavioral")

LINK_RE = re.compile(r"\[[^\]]+\]\(([^)\s]+)\)")
TABLE_ROW_RE = re.compile(r"^\s*\|(.+)\|\s*$")
SEPARATOR_CELL_RE = re.compile(r"^:?-{2,}:?$")
COMING_SOON_RE = re.compile(r"(?:🔜|coming\s+soon)", re.IGNORECASE)
TRACK_STATUS_RE = re.compile(r"\bv[123]\s*(?:🔜|✅|🚧)", re.IGNORECASE)


def list_unit_dirs(base: Path) -> List[str]:
    if not base.is_dir() or base.is_symlink():
        return []
    return sorted(
        p.name
        for p in base.iterdir()
        if p.is_dir()
        and not p.is_symlink()
        and not p.name.startswith(".")
        and p.name not in IGNORED_DIRS
    )


def count_pattern_dirs(root: Path) -> Dict[str, int]:
    counts: Dict[str, int] = {}
    base = root / "01-design-patterns"
    for cat in PATTERN_CATEGORIES:
        counts[cat] = len(list_unit_dirs(base / cat))
    return counts


def parse_table_rows(text: str) -> List[Tuple[int, List[str], List[str]]]:
    """Return (line_no, headers_lower, cells) for Markdown data rows."""
    rows: List[Tuple[int, List[str], List[str]]] = []
    headers: Optional[List[str]] = None
    in_table = False
    for lineno, raw in enumerate(text.splitlines(), start=1):
        match = TABLE_ROW_RE.match(raw)
        if not match:
            headers = None
            in_table = False
            continue
        cells = [cell.strip() for cell in match.group(1).split("|")]
        if not in_table:
            headers = [c.lower() for c in cells]
            in_table = True
            continue
        if all(SEPARATOR_CELL_RE.match(c.replace(" ", "")) for c in cells if c):
            continue
        rows.append((lineno, headers or [], cells))
    return rows


def extract_slug(target: str, prefix: str = "") -> Optional[str]:
    clean = target.split("#", 1)[0].strip()
    if not clean or clean.startswith(("http://", "https://", "mailto:")):
        return None
    if clean.startswith("./"):
        clean = clean[2:]
    if prefix:
        if not clean.startswith(prefix + "/"):
            return None
        clean = clean[len(prefix) + 1 :]
    clean = clean.rstrip("/")
    if not clean or "/" in clean or clean in (".", ".."):
        return None
    if clean.endswith(".md"):
        return None
    return clean


def resolve_target(source_file: Path, target: str) -> Optional[Path]:
    clean = target.split("#", 1)[0].strip()
    if not clean or clean.startswith(("http://", "https://", "mailto:")):
        return None
    return (source_file.parent / clean).resolve()


def check_count(
    findings: List[str],
    rel_file: str,
    label: str,
    text: str,
    pattern: str,
    actual: int,
) -> None:
    match = re.search(pattern, text, re.MULTILINE)
    if not match:
        return
    claimed = int(match.group(1))
    if claimed != actual:
        findings.append(
            "COUNT-MISMATCH %s: %s claims %d, found %d directories on disk"
            % (rel_file, label, claimed, actual)
        )


def check_root_readme(root: Path, findings: List[str]) -> None:
    readme = root / "README.md"
    if not readme.is_file():
        return
    text = readme.read_text(encoding="utf-8")

    pattern_counts = count_pattern_dirs(root)
    if (root / "01-design-patterns").is_dir():
        check_count(
            findings,
            "README.md",
            "Design Patterns heading",
            text,
            r"^###\s+Design Patterns\s+\((\d+)\)",
            sum(pattern_counts.values()),
        )

    if (root / "02-lld-projects").is_dir():
        check_count(
            findings,
            "README.md",
            "LLD Projects heading",
            text,
            r"^###\s+LLD Projects\s+\((\d+)\)",
            len(list_unit_dirs(root / "02-lld-projects")),
        )

    if (root / "06-genai-systems" / "00-concepts").is_dir():
        check_count(
            findings,
            "README.md",
            "GenAI Concepts",
            text,
            r"^\*\*Concepts\*\*\s+\((\d+)\)",
            len(list_unit_dirs(root / "06-genai-systems" / "00-concepts")),
        )
    if (root / "06-genai-systems" / "01-llm-lld-projects").is_dir():
        check_count(
            findings,
            "README.md",
            "GenAI LLD Components",
            text,
            r"^\*\*LLD Components\*\*\s+\((\d+)\)",
            len(list_unit_dirs(root / "06-genai-systems" / "01-llm-lld-projects")),
        )
    if (root / "06-genai-systems" / "02-llm-hld-projects").is_dir():
        check_count(
            findings,
            "README.md",
            "GenAI HLD Systems",
            text,
            r"^\*\*HLD Systems\*\*\s+\((\d+)\)",
            len(list_unit_dirs(root / "06-genai-systems" / "02-llm-hld-projects")),
        )
    if (root / "case-studies").is_dir():
        check_count(
            findings,
            "README.md",
            "Case Studies tree",
            text,
            r"case-studies/\s+#\s+(\d+)\s+Real Company Case Studies",
            len(list_unit_dirs(root / "case-studies")),
        )


def check_section_counts(root: Path, findings: List[str]) -> None:
    dp_readme = root / "01-design-patterns" / "README.md"
    if dp_readme.is_file():
        text = dp_readme.read_text(encoding="utf-8")
        counts = count_pattern_dirs(root)
        for cat in PATTERN_CATEGORIES:
            if (root / "01-design-patterns" / cat).is_dir():
                check_count(
                    findings,
                    "01-design-patterns/README.md",
                    "%s category" % cat,
                    text,
                    r"\|\s*\[" + cat.capitalize() + r"\]\(\./" + cat + r"/\)\s*\|\s*(\d+)\s*\|",
                    counts[cat],
                )

    lld_readme = root / "02-lld-projects" / "README.md"
    if lld_readme.is_file() and (root / "02-lld-projects").is_dir():
        check_count(
            findings,
            "02-lld-projects/README.md",
            "Total projects",
            lld_readme.read_text(encoding="utf-8"),
            r"\*\*Total projects:\*\*\s*(\d+)",
            len(list_unit_dirs(root / "02-lld-projects")),
        )

    genai_readme = root / "06-genai-systems" / "README.md"
    if genai_readme.is_file():
        text = genai_readme.read_text(encoding="utf-8")
        checks = (
            ("00-concepts", r"\|\s*\[00-concepts\]\(\./00-concepts/\)\s*\|[^|]*\|\s*[^|\d]*(\d+)\s+concepts"),
            ("01-llm-lld-projects", r"\|\s*\[01-llm-lld-projects\]\(\./01-llm-lld-projects/\)\s*\|[^|]*\|\s*[^|\d]*(\d+)\s+of\s+\d+\s+shipped"),
            ("02-llm-hld-projects", r"\|\s*\[02-llm-hld-projects\]\(\./02-llm-hld-projects/\)\s*\|[^|]*\|\s*[^|\d]*(\d+)\s+projects"),
        )
        for sub, pat in checks:
            subdir = root / "06-genai-systems" / sub
            if subdir.is_dir():
                check_count(
                    findings,
                    "06-genai-systems/README.md",
                    sub,
                    text,
                    pat,
                    len(list_unit_dirs(subdir)),
                )

    for sub, noun in (
        ("01-llm-lld-projects", "LLD"),
        ("02-llm-hld-projects", "HLD"),
    ):
        sub_readme = root / "06-genai-systems" / sub / "README.md"
        subdir = root / "06-genai-systems" / sub
        if sub_readme.is_file() and subdir.is_dir():
            check_count(
                findings,
                "06-genai-systems/%s/README.md" % sub,
                "footer total",
                sub_readme.read_text(encoding="utf-8"),
                r"All\s+(\d+)\s+GenAI\s+" + noun + r"\s+projects\s+are\s+available",
                len(list_unit_dirs(subdir)),
            )


def check_section_catalog(
    root: Path,
    section_rel: str,
    readme_rel: str,
    findings: List[str],
    prefix: str = "",
) -> None:
    section_dir = root / section_rel
    readme = root / readme_rel
    if not section_dir.is_dir() or not readme.is_file():
        return

    actual_dirs = set(list_unit_dirs(section_dir))
    text = readme.read_text(encoding="utf-8")
    linked_dirs: Set[str] = set()

    for lineno, headers, cells in parse_table_rows(text):
        status_idx = headers.index("status") if "status" in headers else None
        status_text = cells[status_idx] if status_idx is not None and status_idx < len(cells) else ""
        row_is_coming_soon = bool(status_text and COMING_SOON_RE.search(status_text) and not TRACK_STATUS_RE.search(status_text))

        for cell in cells:
            for target in LINK_RE.findall(cell):
                slug = extract_slug(target, prefix=prefix)
                if not slug:
                    continue
                linked_dirs.add(slug)
                if row_is_coming_soon and slug in actual_dirs:
                    findings.append(
                        "STALE-COMING-SOON %s:%d: '%s' is marked coming soon but %s/%s exists"
                        % (readme_rel, lineno, slug, section_rel, slug)
                    )
                elif not row_is_coming_soon and slug not in actual_dirs:
                    findings.append(
                        "MISSING-DIR %s:%d: tracker links '%s' but %s/%s does not exist"
                        % (readme_rel, lineno, slug, section_rel, slug)
                    )

    for slug in sorted(actual_dirs - linked_dirs):
        findings.append(
            "MISSING-FROM-TRACKER %s: directory %s/%s is not listed in tracker"
            % (readme_rel, section_rel, slug)
        )


def check_coming_soon_links(root: Path, rel_paths: Sequence[str], findings: List[str]) -> None:
    """Flag any line outside Code versions tables that pairs a coming-soon marker with an existing target."""
    for rel in rel_paths:
        path = root / rel
        if not path.is_file():
            continue
        text = path.read_text(encoding="utf-8")
        for lineno, line in enumerate(text.splitlines(), start=1):
            if not COMING_SOON_RE.search(line):
                continue
            if TRACK_STATUS_RE.search(line):
                continue
            # Table rows in section READMEs are already checked with column precision.
            if TABLE_ROW_RE.match(line):
                continue
            for target in LINK_RE.findall(line):
                resolved = resolve_target(path, target)
                if resolved is not None and resolved.exists():
                    findings.append(
                        "STALE-COMING-SOON %s:%d: coming-soon marker next to existing target '%s'"
                        % (rel, lineno, target)
                    )


def collect_findings(root: Path) -> List[str]:
    findings: List[str] = []
    check_root_readme(root, findings)
    check_section_counts(root, findings)

    check_section_catalog(root, "00-theory", "00-theory/README.md", findings)
    for cat in PATTERN_CATEGORIES:
        check_section_catalog(
            root,
            "01-design-patterns/" + cat,
            "01-design-patterns/README.md",
            findings,
            prefix=cat,
        )
    check_section_catalog(root, "02-lld-projects", "02-lld-projects/README.md", findings)
    check_section_catalog(root, "03-hld-concepts", "03-hld-concepts/README.md", findings)
    check_section_catalog(root, "04-hld-projects", "04-hld-projects/README.md", findings)
    check_section_catalog(
        root,
        "06-genai-systems/00-concepts",
        "06-genai-systems/00-concepts/README.md",
        findings,
    )
    check_section_catalog(
        root,
        "06-genai-systems/01-llm-lld-projects",
        "06-genai-systems/01-llm-lld-projects/README.md",
        findings,
    )
    check_section_catalog(
        root,
        "06-genai-systems/02-llm-hld-projects",
        "06-genai-systems/02-llm-hld-projects/README.md",
        findings,
    )
    check_section_catalog(root, "case-studies", "case-studies/README.md", findings)

    study_plans_dir = root / "resources" / "study-plans"
    extra_docs = ["README.md"]
    if study_plans_dir.is_dir():
        for md in sorted(study_plans_dir.glob("*.md")):
            extra_docs.append(md.relative_to(root).as_posix())
    check_coming_soon_links(root, extra_docs, findings)

    return findings


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Check planner and tracker freshness against directories.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any finding.")
    parser.add_argument("--json", action="store_true", help="Output findings as JSON.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])

    root = args.root.resolve()
    if not root.is_dir():
        print("planner-freshness: root %s is not a directory" % root, file=sys.stderr)
        return 2

    findings = collect_findings(root)
    if args.json:
        print(json.dumps({"findings": findings, "count": len(findings)}, indent=2))
    else:
        for item in findings:
            print(item)
        print("planner-freshness: %d findings" % len(findings))

    return 1 if (args.strict and findings) else 0


if __name__ == "__main__":
    raise SystemExit(main())
