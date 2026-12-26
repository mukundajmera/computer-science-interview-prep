# Backlog reconciliation (13 Dec 2026)

Checked against `main` at `59b145ec`. Repo Smoke and Portal Pages were green on that commit.

## Pull requests and branches

- Open pull requests: **0**.
- Remote branches with no pull request: **22**, plus one local-only branch (`fix/java-cross-version-compile`). **None holds work that still needs merging.**
- Every one of those 23 tips is saved as a tag named `archive/<branch>`, so nothing is lost when a branch is removed.

| Branches | What the comparison with `main` showed |
|---|---|
| `at-154`, `at-155`, `at-457`, local Java fix | A trial merge changes nothing |
| `at-116`, `at-227`, `at-231`, `at-234`, `at-235`, `at-236`, `at-458`, `at-459`, `at-464`, `fix-text-to-sql-v1-tenant-rls`, `GEM-036` | Their added lines are on `main` (one line of `at-227` differs) |
| `at-337` (two branches), `at-465`, `at-240`, `GEM-046`, `claude/ci-inventory-ledger-sync`, `claude/project-thread-b4gpsg` | Rewritten on `main` by later work |
| `assistant/dummy-pr-test-20261128` | Test note, not wanted |

## Backlogs

| Backlog | Planned | State on `main` |
|---|---:|---|
| Instinct tasks IT-001 to IT-120 and IT-900 | 121 | All done |
| GEM-001 to GEM-053 | 53 | All referenced by merged commits |
| AT-081 to AT-254 (batch 3) | 174 | Cannot be traced by ID: no merged commit carries these IDs. See below |
| Website SITE-01 to SITE-11 (W-01 to W-09) | 11 | All done. SITE-12 (progress sync behind login) is deferred |
| Former private backlog | 221 | 218 done, 2 dropped, 1 open (`06-genai-systems/conftest.py` is missing) |
| Site audit, Phase 1 and Phase 2 reports | 97 + 97 | All on `main` |
| Site audit findings | 1,017 | Partly fixed. **No file records which findings are closed** |
| World-class batch 4, AT-255 to AT-2863 | 2,609 | 73 IDs appear in merged pull requests. The other 2,536 are a plan that was never approved to run, and later work covers some of them |

### Batch 3

Its outcomes are what can be checked. The repository checkers report zero gaps for headings, thin documents, repeated paragraphs, version tracks, diagrams, code fences and quiz format. Portal tests exist for learning metadata, spaced repetition, scored quizzes, code tabs and draft gating. This is not a task-by-task proof.

## Open work

1. **Site audit findings.** The authoritative merged verdict snapshot is [`STATUS.csv`](../audit/site-audit-2026-12-05/recheck/STATUS.csv), summarized in [`RECHECK-SUMMARY.md`](../audit/site-audit-2026-12-05/recheck/RECHECK-SUMMARY.md): 1,044 findings — 620 closed, 301 open, 110 blocked-owner, 13 not-reproducible, 0 unknown. Triage and fix the open findings; resolve owner decisions and verification holds before changing their status. This is the only large approved item.
2. `06-genai-systems/conftest.py` from the former private backlog.
3. Owner decisions:
   - Branch protection on `main` is off.
   - `flashcards/AGENTS.md` asks for question-only decks, which conflicts with some audit fixes.
   - Whether to expand short interview and flashcard pages, and add level labels to reveal, quiz and resource pages.
   - SITE-12, and whether to run any of batch 4.

## How to re-check

```bash
gh pr list --state open
git ls-remote --heads --tags origin
python -B scripts/check_repo_smoke.py
```

On Windows without `javac`, or where `python3` is the Microsoft Store alias, some script unit tests fail locally. CI is the reference.
