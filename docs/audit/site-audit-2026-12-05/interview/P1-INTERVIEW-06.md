# P1-INTERVIEW-06

Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out  
Round B: Phase 2 Instinct AI (pending)  
Date: 2026-12-05  
Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-INTERVIEW-06.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-INTERVIEW-06-F01 | All 14 pages listed below | 5 | P1 | `apps/portal/src/content/interviews.ts:74-91` sorts LLD entries by title (`a.title.localeCompare(b.title)`), yielding alphabetical order rather than prerequisites, level, then interview frequency as required by `docs/backlog/site-audit/LEVEL-RUBRIC.md`. The listed pages span introductory cache/library designs and more involved storage, queueing, scheduler, and sandbox designs. | Order LLD interview items by prerequisite and proposed difficulty, then interview frequency; document a sensible sequence (e.g., LRU/cache and library fundamentals before concurrency-heavy systems and LSM/code-judge designs). |
| P1-INTERVIEW-06-F02 | All 14 pages listed below | 6 | P1 | The evidence record for each route has `breadcrumb: true` but `prev_next_links: []`, `has_previous: false`, and `has_next: false`. The route list is sorted in `apps/portal/src/content/interviews.ts:74-91`; the page route itself only renders the stepper and solution reveal (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`). | Keep the breadcrumb and add previous/next problem links based on a learner-oriented LLD order, including clear first/last behavior. |
| P1-INTERVIEW-06-F03 | All 14 pages listed below | 4 | P1 | Every page record has `level_badges_shown: []` and `level_badge_count: 0`. The curated source entries set all 14 LLD items to `difficulty: "advanced"` (`apps/portal/src/components/interview/interview-data.ts:896-991`), while the live pages do not show that label. | Display a difficulty badge on each page and align the source classification with the proposals below. |
| P1-INTERVIEW-06-F04 | All 14 pages listed below | 1 | P2 | Every record has `title_tag: "System Design Prep"` while its `h1` identifies the specific problem. Site-wide metadata sets `title: SITE_TITLE` (`apps/portal/src/app/layout.tsx:20-24`); the session route does not provide page-specific metadata (`apps/portal/src/app/interview/[type]/[project]/page.tsx:20-35`). | Set a per-session document title using the problem title and interview mode, while retaining the visible H1. |
| P1-INTERVIEW-06-F05 | `/interview/lld/key-value-store-lsm/`, `/interview/lld/linkedin-connection/`, `/interview/lld/lru-cache/` | 1 | P2 | Live H1 values are respectively `Key Value Store Lsm`, `Linkedin Connection`, and `Lru Cache` (their `h1` fields in the evidence). Matching curated titles use those exact forms (`apps/portal/src/components/interview/interview-data.ts:903-942`). | Correct acronym/proper-name capitalization in curated titles: “Key-Value Store (LSM)”, “LinkedIn Connection”, and “LRU Cache”. |

The routes covered by F01–F04 are `/interview/lld/job-scheduler/`, `/interview/lld/key-value-store-lsm/`, `/interview/lld/library-management/`, `/interview/lld/linkedin-connection/`, `/interview/lld/live-comments/`, `/interview/lld/logging-framework/`, `/interview/lld/lru-cache/`, `/interview/lld/meeting-room-scheduler/`, `/interview/lld/message-queue/`, `/interview/lld/movie-ticket-booking/`, `/interview/lld/multi-policy-cache/`, `/interview/lld/notification-service/`, `/interview/lld/online-auction/`, and `/interview/lld/online-code-judge/`.

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/interview/lld/job-scheduler/` | Not shown (source: advanced) | Advanced | The coach solution points to the project’s strong answer; scheduler design entails concurrency and failure/recovery concerns beyond a basic object-model warm-up. |
| `/interview/lld/key-value-store-lsm/` | Not shown (source: advanced) | Advanced | The solution describes WAL, MemTable, SSTables, tombstones, and compaction (`solutions/lld-key-value-store-lsm.md`); this combines storage internals and trade-offs. |
| `/interview/lld/library-management/` | Not shown (source: advanced) | Intermediate | The source solution labels it Medium and describes a standard 45-minute LLD with entities, patterns, and concurrency (`solutions/lld-library-management.md`). |
| `/interview/lld/linkedin-connection/` | Not shown (source: advanced) | Intermediate | The source solution labels it Intermediate; the interview requires a conventional LLD with entity modeling and concurrency discussion (`solutions/lld-linkedin-connection.md`). |
| `/interview/lld/live-comments/` | Not shown (source: advanced) | Advanced | Its canonical answer owns failure modes and code across Java/Python (`solutions/lld-live-comments.md`); real-time comments require concurrency and delivery considerations. |
| `/interview/lld/logging-framework/` | Not shown (source: advanced) | Advanced | The solution calls out a non-blocking configurable pipeline, concurrent async logging, delivery guarantees, and v1–v3 deltas (`solutions/lld-logging-framework.md`). |
| `/interview/lld/lru-cache/` | Not shown (source: advanced) | Intermediate | The solution centers on the standard HashMap+doubly-linked-list O(1) cache design, with thread safety as an extension (`solutions/lld-lru-cache.md`). |
| `/interview/lld/meeting-room-scheduler/` | Not shown (source: advanced) | Intermediate | The solution is a standard 45-minute entity/data-structure exercise, with overlapping reservations and concurrency as the main extension (`solutions/lld-meeting-room-scheduler.md`). |
| `/interview/lld/message-queue/` | Not shown (source: advanced) | Advanced | The solution links to a full canonical answer and three implementation versions (`solutions/lld-message-queue.md`); queue delivery and concurrency make this a deeper-than-basics exercise. |
| `/interview/lld/movie-ticket-booking/` | Not shown (source: advanced) | Intermediate | The source presents a standard 45-minute LLD coach answer and canonical reference (`solutions/lld-movie-ticket-booking.md`); it fits a typical interview problem. |
| `/interview/lld/multi-policy-cache/` | Not shown (source: advanced) | Advanced | The solution involves pluggable eviction policies under strict memory bounds and thread-safe operations (`solutions/lld-multi-policy-cache.md`). |
| `/interview/lld/notification-service/` | Not shown (source: advanced) | Advanced | The solution combines patterns, concurrent dispatch, rate limiting, retries, bounded capacity, and horizontal scaling trade-offs (`solutions/lld-notification-service.md`). |
| `/interview/lld/online-auction/` | Not shown (source: advanced) | Advanced | The solution highlights simultaneous bids, per-auction locks, settlement finality, idempotency, and failure handling (`solutions/lld-online-auction.md`). |
| `/interview/lld/online-code-judge/` | Not shown (source: advanced) | Advanced | The solution includes async submissions, concurrent worker queues, resource limits, sandbox isolation, and distributed queueing (`solutions/lld-online-code-judge.md`). |

## Not checked

- I treated the supplied rendered crawl as the live-page observation and did not open the pages in a separate browser. The evidence records `broken_or_blocked_links: []`, but the crawl method states the external check used HEAD/GET; it does not establish successful navigation of each internal link. In particular, the “Reveal Solution” fetch was not activated, so its runtime success and the loaded answer’s links were not verified.
- Check 2 (completeness) is not conclusively verified: the live crawl summary does not capture the entire six-step interaction or the revealed coach answer. The source page renders a shared generic LLD stepper and an in-page solution reveal (`apps/portal/src/app/interview/[type]/[project]/page.tsx:29-35`); several source coach answers are navigational wrappers to project `STRONG-ANSWER.md` files (for example, `solutions/lld-library-management.md`). I therefore cannot establish from this evidence whether each session delivers its entire answer on-page or whether answer material is reached through repository links.
- The crawl reports `headings_with_no_body: ["Requirements Clarification"]` on each page. I did not count this as an empty section: the shared stepper renders a prompt and tips for that step (`apps/portal/src/components/interview/interview-data.ts:31-40`, `apps/portal/src/components/interview/InterviewStepper.tsx:129-145`).
- No external links appear in the page records (`link_counts.external: 0`), so there were no external destinations to verify. No 403/429 links were reported.
- The evidence reports successful HTTP 200 loads, one H1, no raw Markdown or unrendered Mermaid, no measured desktop/mobile overflow, no console errors, and no reported broken/blocked URLs for these pages. I did not independently repeat those live checks.
