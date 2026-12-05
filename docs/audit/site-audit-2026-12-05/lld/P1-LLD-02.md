# P1-LLD-02 — LLD projects pages 2 of 8

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live-site evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-LLD-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-02-F01 | All eight listed pages (`/lld/circuit-breaker-engine/`, `/lld/circuit-breaker/`, `/lld/connect-four/`, `/lld/deck-of-cards/`, `/lld/distributed-counter/`, `/lld/dynamic-config-feature-flag/`, `/lld/dynamic-config-service/`, `/lld/elevator-system/`) | 1 | P1 | Each page record in the evidence has `h1_count: 8`; e.g. `/lld/connect-four/` has eight entries in `h1`. The portal adds the article title as an `<h1>` (`apps/portal/src/components/content/ContentArticlePage.tsx:63-68`), while rendered Markdown retains each document's top-level headings (`apps/portal/src/components/content/MarkdownRenderer.tsx:4-12`). | Render the article title as the sole page `<h1>` and demote each embedded document title to `<h2>` (or otherwise normalize heading levels during Markdown processing). |
| P1-LLD-02-F02 | `/lld/circuit-breaker-engine/` | 2 | P1 | Evidence record `link_counts.github_repo: 23`; `github_link_samples` includes `CircuitBreakerConfig.java`, `circuit_breaker_config.py`, `Clock.java`, `clock.py`, and other implementation files targeting GitHub. The page has a walkthrough, but its runnable implementation is therefore off-page. | Keep the walkthrough self-contained with a representative Java/Python implementation excerpt or clearly label the complete runnable code as an external companion; avoid making understanding the lesson depend on opening many repo files. |
| P1-LLD-02-F03 | `/lld/circuit-breaker/` | 4 | P1 | Evidence record shows `level_badges_shown: ["intermediate"]`. The source requires sliding-window failure/slow-call metrics, thread-safe transitions, fast-fail and fallback behavior (`02-lld-projects/circuit-breaker/PROBLEM.md:15-25`), and discusses bucket windows and concurrent state/metric updates (`02-lld-projects/circuit-breaker/DESIGN.md:58-80`). | Reclassify as advanced: it combines concurrency, sliding-window policy, and resilience failure behavior beyond a standard intermediate state-machine exercise. |
| P1-LLD-02-F04 | `/lld/dynamic-config-service/` | 4 | P1 | Evidence record shows `level_badges_shown: ["intermediate"]`. The source covers immutable snapshots, stale-version rejection, rollback and asynchronous listener constraints (`02-lld-projects/dynamic-config-service/APPROACH.md:21-47`); its rubric explicitly distinguishes beginner, senior, and staff paths and calls out invariants (`02-lld-projects/dynamic-config-service/RUBRIC.md:23-37`). | Reclassify as advanced, or split out a beginner/intermediate core and label the versioning, concurrency, and staff extensions as advanced. |
| P1-LLD-02-F05 | LLD article sequence, including `/lld/connect-four/` and `/lld/deck-of-cards/` | 5 | P1 | Evidence records `prev_next_links` place Circuit Breaker Engine before Connect Four, then Connect Four before Deck Of Cards; their badges are intermediate, beginner, beginner. `listDirs` sorts directory names (`apps/portal/src/content/loader.ts:75-86`), the registry preserves that order (`apps/portal/src/content/registry.ts:214-224`), and `PrevNext` explicitly uses registry order (`apps/portal/src/components/content/PrevNext.tsx:22-27,97-103`). | Use a deliberate learning sequence for LLD projects—prerequisites first, then level, then interview frequency—instead of alphabetical neighbors. The section index groups levels, but article navigation should follow that learner-oriented order too. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/lld/circuit-breaker-engine/` | intermediate | intermediate | A standard circuit-breaker design with State/Decorator/Strategy trade-offs and concurrency concerns; its scope remains a focused single service-resilience problem. |
| `/lld/circuit-breaker/` | intermediate | advanced | Sliding-window and slow-call metrics plus concurrency-safe state transitions and resilience failure cases meet the rubric's advanced depth signals. |
| `/lld/connect-four/` | beginner | beginner | A bounded game model with defined rules and no distributed-systems or concurrency prerequisites. |
| `/lld/deck-of-cards/` | beginner | beginner | A contained card/game object-model exercise that can be approached with basic programming knowledge. |
| `/lld/distributed-counter/` | intermediate | intermediate | The walkthrough clarifies this is a single-node thread-safe counter, not a network-distributed system; it adds meaningful contention and aggregation trade-offs (`02-lld-projects/distributed-counter/CODE-WALKTHROUGH.md:1-15`). |
| `/lld/dynamic-config-feature-flag/` | intermediate | intermediate | It combines common LLD patterns, deterministic rollout, updates, and concurrency trade-offs, but remains an application-level interview problem. |
| `/lld/dynamic-config-service/` | intermediate | advanced | Immutable/versioned snapshots, stale-update handling, listener failure behavior, and explicit senior/staff extensions exceed the current intermediate badge. |
| `/lld/elevator-system/` | intermediate | intermediate | It combines dispatch strategies, state modeling, and concurrency boundaries in a standard interview problem; the source explicitly limits production thread safety (`02-lld-projects/elevator-system/PROBLEM.md:92-98`). |

## Not checked

- Round B's independent repeat and comparison are pending for Phase 2 Instinct AI; no Round B confirmations or additions are claimed here.
- Round C spot-check has not been performed.
- I did not independently open the live pages in a browser. For this round I treated the supplied 2026-12-05 Playwright evidence as the live-page observation, as instructed, and used repository sources to assess causes, completeness, level, order, and tone.
- The evidence lists no broken or blocked links for these pages and no external links; the supplied crawl/link-check is the basis for link findings. No additional link-check run was performed.
