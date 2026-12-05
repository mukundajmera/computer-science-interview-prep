# P1-LLD-08 — Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out

- **Round B:** Phase 2 Instinct AI (pending)
- **Date:** 2026-12-05
- **Live evidence:** `docs/audit/site-audit-2026-12-05/evidence/P1-LLD-08.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-08-F01 | `/lld/tic-tac-toe/` | 1 | P1 | Evidence `pages[/lld/tic-tac-toe/].h1_count = 8`; `apps/portal/src/components/content/ContentArticlePage.tsx:40` renders each Markdown section, and source docs such as `02-lld-projects/tic-tac-toe/PROBLEM.md:1` start with `#`. | Keep the article title as the sole H1; render each included document heading at the next appropriate heading level. |
| P1-LLD-08-F02 | `/lld/unix-vfs/` | 1 | P1 | Evidence `pages[/lld/unix-vfs/].h1_count = 8`; `02-lld-projects/unix-vfs/PROBLEM.md:1` starts with `#`, and `ContentArticlePage.tsx:40` renders section HTML. | Keep the article title as the sole H1; render each included document heading at the next appropriate heading level. |
| P1-LLD-08-F03 | `/lld/vending-machine/` | 1 | P1 | Evidence `pages[/lld/vending-machine/].h1_count = 8`; `02-lld-projects/vending-machine/PROBLEM.md:1` starts with `#`, and `ContentArticlePage.tsx:40` renders section HTML. | Keep the article title as the sole H1; render each included document heading at the next appropriate heading level. |
| P1-LLD-08-F04 | `/lld/web-crawler/` | 1 | P1 | Evidence `pages[/lld/web-crawler/].h1_count = 8`; `02-lld-projects/web-crawler/PROBLEM.md:1` starts with `#`, and `ContentArticlePage.tsx:40` renders section HTML. | Keep the article title as the sole H1; render each included document heading at the next appropriate heading level. |
| P1-LLD-08-F05 | `/lld/webhook-dispatcher/` | 1 | P1 | Evidence `pages[/lld/webhook-dispatcher/].h1_count = 8`; `02-lld-projects/webhook-dispatcher/PROBLEM.md:1` starts with `#`, and `ContentArticlePage.tsx:40` renders section HTML. | Keep the article title as the sole H1; render each included document heading at the next appropriate heading level. |
| P1-LLD-08-F06 | `/lld/youtube-top-k/` | 1 | P1 | Evidence `pages[/lld/youtube-top-k/].h1_count = 8`; `02-lld-projects/youtube-top-k/PROBLEM.md:1` starts with `#`, and `ContentArticlePage.tsx:40` renders section HTML. | Keep the article title as the sole H1; render each included document heading at the next appropriate heading level. |
| P1-LLD-08-F07 | `/lld/tic-tac-toe/` | 2 | P1 | Evidence `github_link_samples` includes `STRONG-ANSWER.md` on GitHub. The page route renders only `problem`, `design`, `approach`, `walkthrough`, `rubric`, `pitfalls`, and `followUps` (`apps/portal/src/app/lld/[project]/page.tsx:51-68`); `strongAnswer` is registered at `apps/portal/src/content/registry.ts:235` but not included in either list. | Include the strong-answer material on the lesson page or clearly mark it as an optional external supplement; avoid making a core answer GitHub-only. |
| P1-LLD-08-F08 | `/lld/tic-tac-toe/` | 4 | P1 | Evidence `level_badges_shown = ["beginner"]`; `02-lld-projects/tic-tac-toe/APPROACH.md:32-52` applies five patterns, and `PROBLEM.md:137-139` progresses through minimax, alpha-beta pruning, and concurrent game sessions. | Raise the badge to intermediate: this page combines multiple design ideas and includes AI/concurrency extensions beyond the rubric's beginner signals. |
| P1-LLD-08-F09 | `/lld/vending-machine/` | 4 | P1 | Evidence `level_badges_shown = ["beginner"]`; `02-lld-projects/vending-machine/APPROACH.md:50-72` combines State and Strategy patterns, while `PROBLEM.md:122-124` progresses to multiple payments, refunds, and concurrent transactions. | Raise the badge to intermediate: the lesson combines patterns, payment/change trade-offs, and concurrency rather than one introductory idea. |
| P1-LLD-08-F10 | `/lld/unix-vfs/` | 5 | P1 | Evidence places Unix VFS between Tic Tac Toe and Vending Machine in `prev_next_links`; `apps/portal/src/content/registry.ts:216-224` uses `listDirs` order for projects, `PrevNext.tsx:98-100` preserves registry order, but `apps/portal/src/app/lld/page.tsx:9-13` groups the catalog by difficulty. Thus an intermediate page interrupts the beginner sequence in article navigation. | Make article-neighbor ordering follow the same level-grouped learner sequence as the LLD catalog (beginner pages first, then intermediate, then advanced), with prerequisite order within levels. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/lld/tic-tac-toe/` | beginner | intermediate | The lesson spans multiple patterns plus minimax/alpha-beta AI and concurrent game sessions, exceeding the rubric's one-idea, no-concurrency beginner scope. |
| `/lld/unix-vfs/` | intermediate | intermediate | POSIX filesystem identity, path resolution, descriptors, permissions, links, and allocation/cache behavior combine OS concepts and trade-offs; the existing intermediate label fits. |
| `/lld/vending-machine/` | beginner | intermediate | State and Strategy patterns, payment/refund/change handling, and thread-safe concurrent transactions combine multiple ideas. |
| `/lld/web-crawler/` | advanced | advanced | It covers distributed frontier/fetching, deduplication, politeness, concurrency, backpressure, and failure/scale constraints. |
| `/lld/webhook-dispatcher/` | advanced | advanced | It combines delivery semantics, per-destination concurrency, retries/DLQ, and failure/security trade-offs. |
| `/lld/youtube-top-k/` | advanced | advanced | It assumes stream/windowing and probabilistic top-K concepts, with distributed state, idempotency, concurrency, and scale trade-offs. |

## Not checked

- Round A used the supplied 2026-12-05 rendered Playwright/link-check evidence as the live-page observation; I did not independently launch a browser or repeat the external link requests. The evidence reports no broken/blocked links for these six pages, no raw Markdown or unrendered Mermaid, no console errors, and no desktop overflow.
- I did not run a second independent pass on all seven checks; Round B is pending. Round C is also pending.
- The evidence records heading nodes with no immediate body on some pages. I did not classify those as empty sections: the corresponding source structures include parent headings followed by child headings, so the evidence alone does not establish missing section content.
