# P2-LLD-08 Findings

- Task ID: P2-LLD-08
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/lld/P1-LLD-08.md`
- Live site reachable: yes. Fetched `/lld/unix-vfs/` on 2026-12-06; the page loads with the title "Unix Vfs". All other evidence is from `main` source (commit 9fc5943a). Crawl counters such as `h1_count` and `prev_next_links` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 10 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 10 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-LLD-08-F01 | CONFIRMED | `02-lld-projects/tic-tac-toe/PROBLEM.md:1` starts with `# Tic-Tac-Toe` (verified); each of the 7 rendered docs has exactly 1 `# ` heading (fence-aware count), and `ContentArticlePage.tsx:66` adds the title h1, giving 8. `MarkdownRenderer.tsx:7-11` does not demote headings. (P1 cites `ContentArticlePage.tsx:40` for section rendering; the title h1 is at line 66.) |
| P1-LLD-08-F02 | CONFIRMED | `02-lld-projects/unix-vfs/PROBLEM.md:1` starts with `# Unix POSIX Virtual File System (VFS) - Problem...` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-08-F03 | CONFIRMED | `02-lld-projects/vending-machine/PROBLEM.md:1` starts with `# Vending Machine System` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-08-F04 | CONFIRMED | `02-lld-projects/web-crawler/PROBLEM.md:1` starts with `# Web Crawler` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-08-F05 | CONFIRMED | `02-lld-projects/webhook-dispatcher/PROBLEM.md:1` starts with `# Webhook Dispatcher - Problem Statement` (verified); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-08-F06 | CONFIRMED | `02-lld-projects/youtube-top-k/PROBLEM.md:2` starts with `# YouTube Top-K LLD` (verified; the `# ` is on line 2, not line 1); 7 doc h1 + title h1, same mechanism. |
| P1-LLD-08-F07 | CONFIRMED | The route renders 7 docs and omits `strongAnswer` (`app/lld/[project]/page.tsx:51-68`); `02-lld-projects/tic-tac-toe/STRONG-ANSWER.md` exists (870 words). |
| P1-LLD-08-F08 | CONFIRMED | Badge fact: `"tic-tac-toe": "beginner"` (`registry.ts:33`). Content fact: `APPROACH.md:32-52` applies design patterns (Strategy at 32-36, verified) and `PROBLEM.md:137-139` progresses v1→v3 through minimax, alpha-beta pruning and concurrent game sessions (verified). Whether that lifts the page to intermediate is P1's rubric judgment. |
| P1-LLD-08-F09 | CONFIRMED | Badge fact: `"vending-machine": "beginner"` (`registry.ts:34`). Content fact: `APPROACH.md:50-72` combines State and Strategy patterns (50-54 verified) and `PROBLEM.md:122-124` progresses to multiple payments, refunds and concurrent transactions (verified). The intermediate-level assessment is P1's judgment. |
| P1-LLD-08-F10 | CONFIRMED | Flat registry order (`registry.ts:216` sorted dirs; `PrevNext.tsx:98-100` comment: links "taken from the registry order") places unix-vfs between tic-tac-toe and vending-machine alphabetically. Crawl `prev_next_links` not re-measured. |

## New findings

| ID | Page | Severity | Finding | Evidence |
|---|---|---|---|---|
| P2-LLD-08-N01 | `/lld/unix-vfs/`, `/lld/vending-machine/`, `/lld/web-crawler/`, `/lld/webhook-dispatcher/`, `/lld/youtube-top-k/` | P1 | STRONG-ANSWER.md is also not rendered for these five projects (P1's F07 covers only tic-tac-toe). The same route omission (`app/lld/[project]/page.tsx:51-68`) applies; the files exist: unix-vfs (731 words), vending-machine (1029), web-crawler (655), webhook-dispatcher (523), youtube-top-k (730). | Source paths and word counts above |

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| All six pages | P1-LLD-08-F01..F06 | P1 | 8 h1 per page (title + 7 doc headings). | `ContentArticlePage.tsx` / `MarkdownRenderer.tsx` |
| `/lld/tic-tac-toe/` | P1-LLD-08-F07 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| Five other pages | P2-LLD-08-N01 | P1 | STRONG-ANSWER material only on GitHub. | `app/lld/[project]/page.tsx` |
| `/lld/tic-tac-toe/` | P1-LLD-08-F08 | P1 | Badged beginner; approach and version progression reach intermediate depth (P1's rubric judgment). | `registry.ts` DIFFICULTY map |
| `/lld/vending-machine/` | P1-LLD-08-F09 | P1 | Badged beginner; pattern mix and concurrency progression reach intermediate depth (P1's rubric judgment). | `registry.ts` DIFFICULTY map |
| `/lld/unix-vfs/` | P1-LLD-08-F10 | P1 | PrevNext follows alphabetical registry order, crossing levels. | `PrevNext.tsx` / registry ordering |

## Level comparison

P1 proposes two changes: `/lld/tic-tac-toe/` from beginner to intermediate (F08) and `/lld/vending-machine/` from beginner to intermediate (F09); the other four keep their current badges (unix-vfs intermediate; web-crawler, webhook-dispatcher and youtube-top-k advanced). The cited content evidence exists in source (registry entries and the cited APPROACH/PROBLEM lines verified above). Both promotions rest on rubric judgments I did not independently re-derive; I have no evidence contradicting them, so I agree with the proposals.

## Not checked

- Live-site `h1_count`, `prev_next_links` and badge evidence: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of tabs and rendered docs on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
