# P1-THEORY-12

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-12.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-THEORY-12-F01 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 1 | P1 | Evidence JSON: `h1_count` is `2`; source `00-theory/system-design-fundamentals/system-design-interview-delivery-framework.md:1` has an H1 and `apps/portal/src/components/content/ContentArticlePage.tsx:65-67` adds another H1 for the page title. | Remove the source-level H1 when rendering article content, or otherwise ensure the page has one H1 while retaining a clear visible title. |
| P1-THEORY-12-F02 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 4 | P1 | Evidence JSON: `level_badges_shown` contains `"beginner"`. `apps/portal/src/content/registry.ts:168-185` assigns theory articles `difficulty: "beginner"`. The source lesson combines requirements, time-boxing, capacity estimates, APIs/data modeling, architecture, and trade-offs (`00-theory/system-design-fundamentals/system-design-interview-delivery-framework.md:19-53,57-64,79-96`), matching the rubric's intermediate signals. | Classify this as intermediate; avoid hard-coding every theory article to beginner and assign difficulty based on the lesson. |
| P1-THEORY-12-F03 | `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | 5 | P1 | Evidence JSON: `prev_next_links` contains `"Previous article: Sync Vs Async"` and `has_next` is `false`. `apps/portal/src/content/loader.ts:89-99` sorts article filenames alphabetically; `apps/portal/src/components/content/PrevNext.tsx:22-26,50-64` uses that registry order. The theory index also places this interview framework after concurrency topics (`00-theory/README.md:43-53`). | Organize this section by prerequisites and level rather than filename order. Place the interview framework after foundational system-design concepts (such as requirements, scaling, and estimation) and before advanced concurrency/distributed-systems material. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/theory/system-design-fundamentals/system-design-interview-delivery-framework/` | beginner | intermediate | It combines several system-design concepts and asks the reader to apply trade-offs and structure a standard interview response; it is beyond a single introductory idea but does not require senior-level production depth. |

## Not checked

- Round B's independent repeat of checks 1-7 is pending Phase 2 Instinct AI; these findings use the supplied 2026-12-05 rendered-crawl evidence and repository source review.
- Round C spot-check is pending. No claims are made about those verification rounds.
