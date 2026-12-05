# P1-INTERVIEW-08

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-08.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-08-F01 | `/interview/lld/text-editor/`, `/interview/lld/tic-tac-toe/`, `/interview/lld/unix-vfs/`, `/interview/lld/vending-machine/`, `/interview/lld/web-crawler/`, `/interview/lld/webhook-dispatcher/`, `/interview/lld/youtube-top-k/` | 2 | P1 | Evidence JSON: each page has `words_in_main` 92 or 94, `link_counts.github_repo` 0. The route renders only `InterviewStepper` plus `SolutionReveal` (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`); the stepper uses the same generic LLD prompts (`apps/portal/src/components/interview/interview-data.ts:25-99`). Each problem has further material in its `02-lld-projects/<slug>/{PROBLEM,DESIGN,APPROACH,CODE-WALKTHROUGH,RUBRIC,PITFALLS,FOLLOW-UPS,STRONG-ANSWER}.md` source files, while the page's answer is separately revealed (`apps/portal/src/components/interview/SolutionReveal.tsx:7-16`). | Make the page explicitly a timed practice session and link the relevant problem brief/design material in-page; keep the coach answer optional, but avoid presenting this short generic session as the complete lesson. |
| P1-INTERVIEW-08-F02 | All seven pages listed in F01 | 4 | P1 | Evidence JSON: each page has `level_badge_count: 0` and `level_badges_shown: []`. The interview-problem records carry a difficulty in `apps/portal/src/components/interview/interview-data.ts:1085-1132`, but `apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35` passes only the template and title to the rendered page. | Pass and display an interview-level badge on each page; align its value with the proposals below rather than omitting it. |
| P1-INTERVIEW-08-F03 | All seven pages listed in F01 | 5 | P2 | `apps/portal/src/content/interviews.ts:74-91` sorts LLD interview problems by title, i.e. alphabetically; the task's set spans beginner through advanced topics. Evidence JSON confirms these pages have no previous/next links, so the alphabetical position is not exposed as a learner progression. | Put the interview list in prerequisite/difficulty order, e.g. Tic Tac Toe and Vending Machine, then Text Editor, then Unix VFS/Web Crawler/Webhook Dispatcher/YouTube Top K; label optional prerequisites where useful. |
| P1-INTERVIEW-08-F04 | All seven pages listed in F01 | 6 | P1 | Evidence JSON: each page has `prev_next_links: []`, `has_previous: false`, and `has_next: false`; the route renders no `PrevNext` component (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`). The breadcrumb is present on each page, but it does not provide adjacent-problem navigation. | Add previous/next controls following the chosen learning order, retaining the breadcrumb as the route back to the interview section. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/lld/text-editor/` | - | Intermediate | The source problem combines editing operations and undo/redo, and its approach compares Command and Memento plus buffer data structures (`02-lld-projects/text-editor/APPROACH.md`). |
| `/interview/lld/tic-tac-toe/` | - | Beginner | The core is a small, self-contained game-state and move-validation problem; the larger-board/AI extensions can be stretch follow-ups (`02-lld-projects/tic-tac-toe/PROBLEM.md`). |
| `/interview/lld/unix-vfs/` | - | Advanced | It assumes POSIX filesystem concepts and combines inode/dirent/file-descriptor lifetime, permissions, symlink traversal, and failure cases (`02-lld-projects/unix-vfs/PROBLEM.md`). |
| `/interview/lld/vending-machine/` | - | Beginner | This is a contained domain-modeling/state-transition exercise suitable for a first LLD interview problem (`02-lld-projects/vending-machine/PROBLEM.md`). |
| `/interview/lld/web-crawler/` | - | Advanced | The source includes crawling policy, deduplication, politeness, concurrency, and distributed frontier/failure trade-offs (`02-lld-projects/web-crawler/APPROACH.md`). |
| `/interview/lld/webhook-dispatcher/` | - | Advanced | Its requirements combine async workers, retries/jitter, per-destination concurrency, signatures, and a DLQ (`02-lld-projects/webhook-dispatcher/PROBLEM.md`). |
| `/interview/lld/youtube-top-k/` | - | Advanced | It assumes streaming/windowing and probabilistic aggregation, with distributed partitioning and approximation trade-offs (`02-lld-projects/youtube-top-k/APPROACH.md`). |

## Not checked

- No fresh browser session or separate live-link requests were made in this round. The supplied 2026-12-05 rendered Playwright crawl is treated as the live-page observation, as instructed. Its link audit reports no broken or blocked links for these pages; each record has `broken_or_blocked_links: []` and only two internal links.
- The provided task requests a Round B comparison, but Round B is pending and was not performed. No Round B confirmation status is asserted here.
- The rubric's ordering proposal for these seven interview-mode pages is an order recommendation based on the source problem material, not a claim that every prerequisite relationship between the underlying LLD lessons has been independently audited.
