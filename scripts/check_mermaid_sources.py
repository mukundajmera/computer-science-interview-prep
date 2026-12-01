#!/usr/bin/env python3
"""Validate tracked Mermaid source files (.mmd); --render-all adds an opt-in full render."""

from __future__ import annotations

import argparse
import os
import re
import shutil
import subprocess
import sys
import tempfile
from dataclasses import dataclass
from pathlib import Path
from typing import List, Sequence, Tuple


DIAGRAM_KEYWORDS = (
    "graph",
    "flowchart",
    "sequenceDiagram",
    "classDiagram",
    "stateDiagram",
    "erDiagram",
    "gantt",
    "pie",
    "journey",
    "quadrantChart",
    "block-beta",
    "mindmap",
    "timeline",
    "gitGraph",
)
FENCE_MARKER = "```"
COMMENT_MARKER = "%%"
FRONT_MATTER_MARKER = "---"


RENDER_TIMEOUT_SECONDS = 60
BLOCKED_EXIT = 3
MD_FENCE_RE = re.compile(r"^[ \t]*```[ \t]*mermaid[ \t]*\n(.*?)^[ \t]*```[ \t]*$", re.MULTILINE | re.DOTALL)


@dataclass(frozen=True)
class Finding:
    kind: str
    path: str
    line: int
    message: str


def tracked_mmd_files(root: Path) -> List[str]:
    result = subprocess.run(
        ["git", "ls-files", "*.mmd"],
        cwd=str(root),
        text=True,
        stdout=subprocess.PIPE,
        check=True,
    )
    return sorted(name for name in result.stdout.splitlines() if name)


def content_lines(lines: List[str]) -> List[Tuple[int, str]]:
    """Return (line number, stripped text) for real content lines.

    Skips blank lines, %% comment lines, and one optional --- front-matter
    block when it opens on the first non-blank line and is closed later.
    """
    index = 0
    total = len(lines)
    while index < total and not lines[index].strip():
        index += 1
    if index < total and lines[index].strip() == FRONT_MATTER_MARKER:
        closing = index + 1
        while closing < total and lines[closing].strip() != FRONT_MATTER_MARKER:
            closing += 1
        if closing < total:
            index = closing + 1
    found: List[Tuple[int, str]] = []
    for offset in range(index, total):
        stripped = lines[offset].strip()
        if stripped and not stripped.startswith(COMMENT_MARKER):
            found.append((offset + 1, stripped))
    return found


def check_file(root: Path, relative: str) -> List[Finding]:
    raw = (root / relative).read_bytes()
    text = raw.decode("utf-8")
    lines = text.split("\n")
    findings: List[Finding] = []

    for number, line in enumerate(lines, start=1):
        if line.startswith(FENCE_MARKER):
            findings.append(
                Finding("fenced", relative, number, "line starts with a Markdown code fence")
            )

    crlf_line = next(
        (number for number, line in enumerate(lines, start=1) if line.endswith("\r")),
        None,
    )
    if crlf_line is not None:
        findings.append(
            Finding("crlf", relative, crlf_line, "file contains CRLF line endings")
        )

    if findings and any(f.kind == "fenced" for f in findings):
        return findings

    content = content_lines(lines)
    if not content:
        findings.append(
            Finding("empty", relative, 1, "no diagram content apart from blank or %% comment lines")
        )
    elif not content[0][1].startswith(DIAGRAM_KEYWORDS):
        findings.append(
            Finding(
                "no-diagram-keyword",
                relative,
                content[0][0],
                "first content line does not start with a known Mermaid diagram keyword",
            )
        )
    return findings


def tracked_md_files(root: Path) -> List[str]:
    result = subprocess.run(
        ["git", "ls-files", "*.md"],
        cwd=str(root),
        text=True,
        stdout=subprocess.PIPE,
        check=True,
    )
    return sorted(name for name in result.stdout.splitlines() if name)


def fenced_blocks(text: str) -> List[str]:
    """Return the body of every fenced mermaid block in Markdown text."""
    return [match.group(1) for match in MD_FENCE_RE.finditer(text)]


def find_mmdc() -> str:
    """Return the usable Mermaid CLI command (MMDC_PATH or mmdc), or an empty string."""
    command = os.environ.get("MMDC_PATH", "mmdc")
    try:
        subprocess.run([command, "-V"], check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    except (subprocess.CalledProcessError, OSError):
        return ""
    return command


def render_all(root: Path, files: List[str], out_dir: Path) -> Tuple[int, int, List[Finding]]:
    """Render every tracked .mmd file and fenced Mermaid block with mmdc.

    Returns (rendered count, attempted count, failures). Outputs go to out_dir,
    never into the source tree.
    """
    command = find_mmdc()
    if not command:
        raise FileNotFoundError("mmdc")
    jobs: List[Tuple[str, int, str]] = []
    for relative in files:
        jobs.append((relative, 1, (root / relative).read_text(encoding="utf-8")))
    for relative in tracked_md_files(root):
        text = (root / relative).read_text(encoding="utf-8", errors="replace")
        for index, body in enumerate(fenced_blocks(text), start=1):
            jobs.append((relative, index, body))
    failures: List[Finding] = []
    rendered = 0
    for number, (relative, index, body) in enumerate(jobs):
        source = out_dir / ("src%d.mmd" % number)
        source.write_text(body, encoding="utf-8")
        target = out_dir / ("out%d.svg" % number)
        try:
            result = subprocess.run(
                [command, "-i", str(source), "-o", str(target)],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                universal_newlines=True,
                timeout=RENDER_TIMEOUT_SECONDS,
            )
            ok = result.returncode == 0 and target.exists()
            detail = (result.stderr or result.stdout or "").strip().splitlines()
        except subprocess.TimeoutExpired:
            ok, detail = False, ["timed out after %d seconds" % RENDER_TIMEOUT_SECONDS]
        if ok:
            rendered += 1
        else:
            failures.append(Finding("render-failed", relative, index, detail[0] if detail else "mmdc failed"))
    return rendered, len(jobs), failures


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--root",
        default=".",
        help="repository root used as cwd for `git ls-files '*.mmd'` (default: current directory)",
    )
    parser.add_argument(
        "--render-all",
        action="store_true",
        help="also render every tracked .mmd file and fenced mermaid block with mmdc into a temp dir "
        "(opt-in; prints BLOCKED and exits 3 when mmdc is missing, never a pass)",
    )
    args = parser.parse_args(argv)
    root = Path(args.root).resolve()

    findings: List[Finding] = []
    files = tracked_mmd_files(root)
    for relative in files:
        findings.extend(check_file(root, relative))

    for finding in findings:
        print(f"{finding.path}:{finding.line}: {finding.kind}: {finding.message}")

    blocked = False
    if args.render_all:
        out_dir = Path(tempfile.mkdtemp(prefix="mmd_render_"))
        try:
            rendered, attempted, failures = render_all(root, files, out_dir)
        except FileNotFoundError:
            blocked = True
            print("mermaid-render: BLOCKED (Mermaid CLI mmdc not found; set MMDC_PATH or install it)")
        else:
            for failure in failures:
                print(f"{failure.path}:{failure.line}: {failure.kind}: {failure.message}")
            print(f"mermaid-render: {rendered}/{attempted} diagrams rendered")
            findings.extend(failures)
        finally:
            shutil.rmtree(str(out_dir), ignore_errors=True)

    if findings:
        counts = {}
        for finding in findings:
            counts[finding.kind] = counts.get(finding.kind, 0) + 1
        summary = ", ".join(f"{kind}={counts[kind]}" for kind in sorted(counts))
        print(f"mermaid-sources: {len(findings)} findings ({summary}) in {len(files)} tracked .mmd files")
        return 1
    if blocked:
        print(f"mermaid-sources: source checks ok ({len(files)} files), render BLOCKED")
        return BLOCKED_EXIT
    print(f"mermaid-sources: ok ({len(files)} files)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
