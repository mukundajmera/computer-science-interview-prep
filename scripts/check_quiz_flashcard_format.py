#!/usr/bin/env python3
"""Check the format of quizzes/*-quiz.md and flashcards/*.md.

Quiz checks, per quizzes/<slug>-quiz.md:
  QUIZ-NUMBERING   "### Question N" headings do not run 1..N without a gap
  QUIZ-OPTIONS     a question has fewer than two lettered options (A) B) ...)
  QUIZ-NO-ANSWERS  quizzes/answers/<slug>-answers.md does not exist
  QUIZ-NO-ENTRY    the answers file has no entry for a question number
  QUIZ-COUNT       the intro claims "N questions" and N differs from the real count
An answers entry for question N is any of: a "### Question N" heading, a line
"N. **...", a line "N. X" or "N) X" (X is a letter A-F), or a table row
"| N |".

Flashcard checks, per flashcards/<deck>.md (README and AGENTS are skipped):
  CARD-NUMBERING   "### Card N" headings do not run 1..N without a gap
  CARD-EMPTY       a card heading has no text before the next heading or rule
  CARD-COUNT       the intro claims "N cards", "N flashcards" or "N flashcard questions" and N differs

Advisory by default (exit 0); --strict exits 1 on a non-allowlisted finding.
Read-only, standard library only.

Allowlist format, one entry per line ("#" starts a comment):
    relative/path/file.md | reason
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set, Tuple

QUESTION_RE = re.compile(r"^###\s+Question\s+(\d+)\b")
CARD_RE = re.compile(r"^###\s+Card\s+(\d+)\b")
OPTION_RE = re.compile(r"^\s*(?:[-*]\s+)?(?:\*\*)?([A-F])\)(?:\*\*)?\s*\S")
ENTRY_PATTERNS = (
    re.compile(r"^#{2,4}\s+(?:Question|Q)\s*(\d+)\b"),
    re.compile(r"^\s*(\d+)[.)]\s+\*\*"),
    re.compile(r"^\s*(\d+)[.)]\s+[A-F]\b"),
    re.compile(r"^\|\s*(\d+)\s*\|"),
)
QUIZ_CLAIM_RE = re.compile(r"\b(\d+)\s+(?:[A-Za-z-]+\s+){0,3}?questions\b", re.IGNORECASE)
CARD_CLAIM_RE = re.compile(r"\b(\d+)\s+(?:[A-Za-z-]+\s+){0,2}?(?:flashcards?|cards?|questions)\b", re.IGNORECASE)
Finding = Tuple[str, str, int, str]


def intro(lines: List[str]) -> str:
    """Text before the first Question/Card heading or the first 12 lines."""
    head: List[str] = []
    for line in lines[:12]:
        if QUESTION_RE.match(line) or CARD_RE.match(line):
            break
        head.append(line)
    return " ".join(head).replace("*", "")


def numbering_ok(numbers: List[int]) -> bool:
    return numbers == list(range(1, len(numbers) + 1))


def answer_entries(text: str) -> Set[int]:
    found: Set[int] = set()
    for line in text.splitlines():
        for pattern in ENTRY_PATTERNS:
            match = pattern.match(line)
            if match:
                found.add(int(match.group(1)))
    return found


def check_quiz(path: Path, rel: str, answers_dir: Path) -> List[Finding]:
    findings: List[Finding] = []
    lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
    heads = [(i + 1, int(m.group(1))) for i, m in ((i, QUESTION_RE.match(l)) for i, l in enumerate(lines)) if m]
    numbers = [n for _line, n in heads]
    if not numbers:
        return [("QUIZ-NUMBERING", rel, 1, "no '### Question N' headings found")]
    if not numbering_ok(numbers):
        findings.append(("QUIZ-NUMBERING", rel, heads[0][0], "question numbers are not 1..%d in order" % len(numbers)))
    for position, (line_no, number) in enumerate(heads):
        end = heads[position + 1][0] - 1 if position + 1 < len(heads) else len(lines)
        options = {m.group(1) for m in (OPTION_RE.match(l) for l in lines[line_no:end]) if m}
        if len(options) < 2:
            findings.append(("QUIZ-OPTIONS", rel, line_no, "question %d has fewer than two lettered options" % number))
    claim = QUIZ_CLAIM_RE.search(intro(lines))
    if claim and int(claim.group(1)) != len(numbers):
        findings.append(("QUIZ-COUNT", rel, 1, "intro says %s questions, found %d" % (claim.group(1), len(numbers))))
    slug = path.name[: -len("-quiz.md")]
    answers = answers_dir / ("%s-answers.md" % slug)
    if not answers.is_file():
        findings.append(("QUIZ-NO-ANSWERS", rel, 1, "no answers file %s" % answers.name))
    else:
        entries = answer_entries(answers.read_text(encoding="utf-8", errors="replace"))
        missing = sorted(set(numbers) - entries)
        if missing:
            shown = ", ".join(str(n) for n in missing[:8]) + (" ..." if len(missing) > 8 else "")
            findings.append(("QUIZ-NO-ENTRY", rel, 1, "answers file has no entry for question(s) %s" % shown))
    return findings


def check_deck(path: Path, rel: str) -> List[Finding]:
    findings: List[Finding] = []
    lines = path.read_text(encoding="utf-8", errors="replace").splitlines()
    heads = [(i + 1, int(m.group(1))) for i, m in ((i, CARD_RE.match(l)) for i, l in enumerate(lines)) if m]
    numbers = [n for _line, n in heads]
    if not numbers:
        return [("CARD-NUMBERING", rel, 1, "no '### Card N' headings found")]
    if not numbering_ok(numbers):
        findings.append(("CARD-NUMBERING", rel, heads[0][0], "card numbers are not 1..%d in order" % len(numbers)))
    for position, (line_no, number) in enumerate(heads):
        end = heads[position + 1][0] - 1 if position + 1 < len(heads) else len(lines)
        body = []
        for line in lines[line_no:end]:
            stripped = line.strip()
            if stripped.startswith(("## ", "---")):
                break
            if stripped:
                body.append(stripped)
        if not body:
            findings.append(("CARD-EMPTY", rel, line_no, "card %d has no text" % number))
    claim = CARD_CLAIM_RE.search(intro(lines))
    if claim and int(claim.group(1)) != len(numbers):
        findings.append(("CARD-COUNT", rel, 1, "intro says %s cards, found %d" % (claim.group(1), len(numbers))))
    return findings


def load_allowlist(path: Path) -> Dict[str, str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        print("quiz-flashcard: cannot read allowlist %s: %s" % (path, error.strerror or error), file=sys.stderr)
        raise SystemExit(2)
    entries: Dict[str, str] = {}
    for raw in text.splitlines():
        line = raw.strip()
        if line and not line.startswith("#"):
            name, _, reason = line.partition("|")
            entries[name.strip()] = reason.strip()
    return entries


def collect(root: Path) -> Tuple[List[Finding], int, int]:
    findings: List[Finding] = []
    quizzes = sorted((root / "quizzes").glob("*-quiz.md")) if (root / "quizzes").is_dir() else []
    decks = [p for p in sorted((root / "flashcards").glob("*.md")) if p.name not in ("README.md", "AGENTS.md")] \
        if (root / "flashcards").is_dir() else []
    for path in quizzes:
        findings.extend(check_quiz(path, path.relative_to(root).as_posix(), root / "quizzes" / "answers"))
    for path in decks:
        findings.extend(check_deck(path, path.relative_to(root).as_posix()))
    return findings, len(quizzes), len(decks)


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Check quiz and flashcard deck format.")
    parser.add_argument("--root", type=Path, default=Path.cwd(), help="Repository root.")
    parser.add_argument("--allowlist", type=Path, help="File of 'path | reason' exceptions.")
    parser.add_argument("--strict", action="store_true", help="Exit 1 on any non-allowlisted finding.")
    args = parser.parse_args(argv if argv is not None else sys.argv[1:])
    allow = load_allowlist(args.allowlist) if args.allowlist else {}
    findings, quizzes, decks = collect(args.root.resolve())
    flagged = 0
    excused = 0
    used: Set[str] = set()
    for kind, rel, line, message in findings:
        if rel in allow:
            used.add(rel)
            excused += 1
        else:
            flagged += 1
            print("%s %s:%d: %s" % (kind, rel, line, message))
    stale = sorted(p for p in allow if p not in used)
    for path in stale:
        print("STALE-ALLOW %s: allowlisted but no finding" % path)
    print("quiz-flashcard: %d quizzes, %d decks, %d findings, %d allowlisted, %d stale allowlist entries"
          % (quizzes, decks, flagged, excused, len(stale)))
    return 1 if (args.strict and flagged) else 0


if __name__ == "__main__":
    raise SystemExit(main())
