# Gap closing report, 2026-12-02

> Snapshot, kept as the record of that day. Every gap in it now reads 0 on `main` at 26f42ae, including the version-track row the table projected as 8: the two held units were built afterwards as IT-116 to IT-120 (merged as #774, #775, #777, #778 and #779, cleanup as #780), so that row closed too. The counts in the table below are the 2026-12-02 figures and are left as they were. [INDEX.md](./INDEX.md) has the current state.

## What is merged
PRs 319 (terminology and headings), 320 (Java compile fixes), 354 (15 unit-structure gaps) and 356 (33 diagrams) were merged on the owner's word. Repo Smoke and Portal Pages were green on `main` after 319; each later PR had green CI before merge.

## Open PRs (not merged, CI green)
| PR | What | Gap |
|---|---|---|
| 366 | Tag 1,018 untagged code fences, fix the networking quiz count | code fences 1,019 to 0, quiz format 1 to 0 |
| 367 | Add complexity to 274 coding-problem README headings, align 2 solution folders | coding problems 276 to 0 |
| the Instinct task PR | 116 self-contained tasks in this folder | none closed yet; they close the rest |

Merge 366, 367 and then this PR, before step 1 of `RUNBOOK.md`. Neither 366 nor 367 edits `repo-smoke.yml` any more: only IT-900 lowers the ceilings, so there is no conflict.

## Counts on `main` today, and after every PR and task lands
| Gap | Now on `main` | After 366, 367 | After all Instinct tasks |
|---|---:|---:|---:|
| Unit structure | 0 | 0 | 0 |
| Diagrams missing | 0 | 0 | 0 |
| Code fences | 1,019 | 0 | 0 |
| Quiz format | 1 | 0 | 0 |
| Coding problems | 276 | 0 | 0 |
| Doc headings | 22 | 22 | 0 |
| Thin docs | 266 | 266 | 0 (held units excluded) |
| Repeated paragraphs | 174 | 174 | 0 |
| Version-track findings | 469 | 469 | 8 (held units) |

Held for an owner decision, not tasks: `api-gateway-middleware` and `circuit-breaker-engine` (they overlap finished siblings). The `restaurant-management` duplicate-track warnings are out of scope.

## The task set
116 tasks in `tasks/`, indexed in `INDEX.md`, run order in `RUNBOOK.md`: 6 heading tasks, 39 thin-doc tasks, 2 dedupe tasks plus 1 for the ai-search-engine padding, 31 test tasks, 35 version-track tasks plus 1 layout move, and IT-900 to lower the CI ceilings last. Every task names its exact input (live checker output, with paths that exist), the allowed files, the steps, the commands that prove it, and the repo rules. Nothing depends on chat.

## Review log
- Round 1 (Sonnet): 6.5 of 10. 15 defects, including nonexistent README files, unlisted-file conflicts, oversized tracks tasks, IT-900 contradictions, vague dependencies. All fixed.
- Round 2 (Opus): 6.5 of 10. 12 defects, the big ones: wrong test frameworks (the units use JUnit 5 and pytest, not plain main tests and unittest), one task describing code that already exists, a dedupe rule that kept filler, broken style references. All fixed in the generator and the task files regenerated.
- Final pass by the author: checked the fixed tasks against the repo (style references exist, dependency ids, framework text, IT-900 expected values against live checker output).

## Honest score: 8 of 10
Not 9.5 because:
1. No agent has run these tasks yet. Both reviewers were Claude models reading the text, so wrong guesses about a real agent are still possible.
2. Java tests cannot be run where the JUnit jar is missing and downloading is not allowed. The tracks and tests tasks say what to do then, but Java test results stay unverified for those tasks.
3. The 36 version-track tasks (35 unit tracks plus the IT-106 move) are the riskiest: each asks for new working code in up to two languages, and the scope caps are untested against real unit sizes.
4. Thin-doc and dedupe tasks need real writing. The checkers can pass on weak text, so a human review of the first merged PRs is the real quality gate.
