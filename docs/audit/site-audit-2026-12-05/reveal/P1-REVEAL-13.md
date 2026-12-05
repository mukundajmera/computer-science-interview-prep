# P1-REVEAL-13

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-REVEAL-13.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-REVEAL-13-F01 | `/reveal/solution/lld/youtube-top-k/` | 2 | P1 | Evidence: `words_in_main`: `73`; `github_link_samples`: “Read the Strong Answer here -> https://github.com/mukundajmera/computer-science-interview-prep/blob/main/02-lld-projects/youtube-top-k/STRONG-ANSWER.md”. Source `solutions/lld-youtube-top-k.md:7-11` says the comprehensive step-by-step answer is in the project directory and links away; the fuller answer is in `02-lld-projects/youtube-top-k/STRONG-ANSWER.md:5-55`. | Render the substantive answer on this reveal page; keep the GitHub link as an optional source link rather than the only route to the answer. |
| P1-REVEAL-13-F02 | `/reveal/solution/lld/youtube-top-k/` | 4 | P1 | Evidence: `level_badges_shown`: `[]`; `level_badge_count`: `0`. The source answer labels itself “Difficulty: Intermediate” (`solutions/lld-youtube-top-k.md:3-5`), while curated classifications call it advanced (`apps/portal/src/components/interview/interview-data.ts:1127-1131`; `apps/portal/src/content/registry.ts:81-84`). The full answer discusses CMS/heap trade-offs, synchronization, distributed aggregation, and retry idempotency (`02-lld-projects/youtube-top-k/STRONG-ANSWER.md:12-22,51-55`). | Show a level label and reconcile the source metadata; propose Advanced for the full answer because its concurrency and distributed-processing assumptions exceed a standard intermediate LLD exercise. |
| P1-REVEAL-13-F03 | `/reveal/solution/lld/youtube-top-k/` | 5 | P1 | `apps/portal/src/content/interviews.ts:74-91` sorts LLD interview problems by title (`a.title.localeCompare(b.title)`), not by prerequisite or level. The rubric says order by prerequisites, then level, then interview frequency (`docs/backlog/site-audit/LEVEL-RUBRIC.md`, “Ordering inside a section”). | Place this advanced answer after the intermediate LLD/data-structure and stream-aggregation foundations it assumes; follow it with more advanced distributed-processing designs. Replace title-only ordering with an explicit learning sequence. |
| P1-REVEAL-13-F04 | `/reveal/solution/lld/youtube-top-k/` | 6 | P1 | Evidence: `breadcrumb`: `true`, but `prev_next_links`: `[]`, `has_previous`: `false`, and `has_next`: `false`. The route manifest registers individual reveal routes but no Reveal section route (`apps/portal/src/content/route-manifest.ts:253-269`); breadcrumbs link only known route prefixes (`apps/portal/src/components/layout/Breadcrumb.tsx:15-25`). | Add a direct link back to the LLD interview section and previous/next solution navigation, with destinations following the learner-oriented order. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/reveal/solution/lld/youtube-top-k/` | - (no visible badge) | Advanced | The full answer assumes concurrency and distributed stream-processing concepts and discusses synchronization, retries/idempotency, and scale; these are advanced signals in the rubric. The source's Intermediate label conflicts with the portal's Advanced classifications. |

## Not checked

- I did not independently reopen the live site in a browser during this pass; per the task instruction, I treated the supplied 2026-12-05 rendered Playwright crawl as the live-page observation. The crawl reports no broken or blocked links (`broken_or_blocked_links`: `[]`), no console errors, and no desktop/mobile overflow. No link failure was inferred from the GitHub destination.
- Round B verification is pending; no Round B confirmations or additions are claimed here.
