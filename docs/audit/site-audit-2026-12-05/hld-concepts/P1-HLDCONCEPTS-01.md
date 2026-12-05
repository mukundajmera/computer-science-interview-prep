# P1-HLDCONCEPTS-01

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-HLDCONCEPTS-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-HLDCONCEPTS-01-F01 | /hld-concepts/ | 5 | P1 | `registry.ts` lines 242-251 discovers concepts in sorted directory order; `PrevNext.tsx` lines 23-26 says that registry order is the reading order. But `03-hld-concepts/README.md` lines 183-200 recommends CAP theorem → database concepts → caching, which the alphabetical list does not follow. | Add a prerequisite-based study path/grouping and align the index and article navigation with it; retain alphabetical browsing as a separate option if useful. |
| P1-HLDCONCEPTS-01-F02 | /hld-concepts/ | 4 | P1 | Evidence JSON `/hld-concepts/`: `level_badges_shown: ["intermediate"]`, `level_badge_count: 64`. Registry `apps/portal/src/content/registry.ts` lines 240-251 assigns every HLD concept `difficulty: "intermediate"`. | Set difficulty per concept using the rubric and avoid presenting the full catalogue as uniformly intermediate. |
| P1-HLDCONCEPTS-01-F03 | /hld-concepts/api-design/ | 1 | P1 | Evidence JSON: `h1_count: 3`, `h1: ["Api Design", "API Design#", "Interview Questions: API Design#"]`. The page wrapper adds an h1 (`ContentArticlePage.tsx` line 66), while both Markdown sources begin with `#` (`api-design/THEORY.md` line 1; `api-design/INTERVIEW-QA.md` line 1). | Keep the page title as the sole h1; demote the two source-document titles to subordinate headings or omit them when rendering article sections. |
| P1-HLDCONCEPTS-01-F04 | /hld-concepts/api-gateway/ | 1 | P1 | Evidence JSON: `h1_count: 3`, `h1: ["Api Gateway", "API Gateway#", "Interview Questions: API Gateway#"]`. `ContentArticlePage.tsx` line 66 supplies the wrapper h1; both source docs start with h1 (`api-gateway/THEORY.md` line 1 and `api-gateway/INTERVIEW-QA.md` line 1). | Keep one page h1 and demote or omit the duplicated Markdown titles. |
| P1-HLDCONCEPTS-01-F05 | /hld-concepts/cache-invalidation-patterns/ | 1 | P1 | Evidence JSON: `h1_count: 3`, `h1: ["Cache Invalidation Patterns", "Cache Invalidation Disasters & Mitigations#", "Cache Invalidation Patterns - Interview Q&A#"]`. The wrapper h1 is at `ContentArticlePage.tsx` line 66; source h1s are at `cache-invalidation-patterns/THEORY.md` line 1 and `INTERVIEW-QA.md` line 1. | Keep one page h1 and demote or omit the duplicated Markdown titles. |
| P1-HLDCONCEPTS-01-F06 | /hld-concepts/caching/ | 1 | P1 | Evidence JSON: `h1_count: 3`, `h1: ["Caching", "Caching#", "Interview Questions: Caching#"]`. The wrapper h1 is at `ContentArticlePage.tsx` line 66; source h1s are at `caching/THEORY.md` line 1 and `INTERVIEW-QA.md` line 1. | Keep one page h1 and demote or omit the duplicated Markdown titles. |
| P1-HLDCONCEPTS-01-F07 | /hld-concepts/cap-theorem/ | 1 | P1 | Evidence JSON: `h1_count: 3`, `h1: ["Cap Theorem", "CAP Theorem#", "Interview Questions: CAP Theorem#"]`. The wrapper h1 is at `ContentArticlePage.tsx` line 66; source h1s are at `cap-theorem/THEORY.md` line 1 and `INTERVIEW-QA.md` line 1. | Keep one page h1 and demote or omit the duplicated Markdown titles. |
| P1-HLDCONCEPTS-01-F08 | /hld-concepts/cassandra/ | 1 | P1 | Evidence JSON: `h1_count: 3`, `h1: ["Cassandra", "Cassandra: Deep Dive and Architecture#", "Interview Questions: Cassandra#"]`. The wrapper h1 is at `ContentArticlePage.tsx` line 66; source h1s are at `cassandra/THEORY.md` line 1 and `INTERVIEW-QA.md` line 1. | Keep one page h1 and demote or omit the duplicated Markdown titles. |
| P1-HLDCONCEPTS-01-F09 | /hld-concepts/cdn/ | 1 | P1 | Evidence JSON: `h1_count: 3`, `h1: ["Cdn", "Content Delivery Network (CDN)#", "Interview Questions: CDN (Content Delivery Network)#"]`. The wrapper h1 is at `ContentArticlePage.tsx` line 66; source h1s are at `cdn/THEORY.md` line 1 and `INTERVIEW-QA.md` line 1. | Keep one page h1 and demote or omit the duplicated Markdown titles. |
| P1-HLDCONCEPTS-01-F10 | /hld-concepts/api-gateway/ | 1 | P2 | `03-hld-concepts/api-gateway/THEORY.md` line 256 contains literal `\n## Conclusion\n\n` in the source; the Markdown renderer consumes the file as Markdown (`markdown-sections.ts` lines 26-30), so these escape sequences are not actual line breaks/headings. | Replace the literal backslash-n sequences with Markdown line breaks and a proper heading; review the resulting rendered paragraph. |
| P1-HLDCONCEPTS-01-F11 | /hld-concepts/cache-invalidation-patterns/ | 1 | P2 | Source `03-hld-concepts/cache-invalidation-patterns/THEORY.md` lines 131-139 uses `$...$` and `\frac` math notation. The portal Markdown pipeline (`apps/portal/src/content/loader.ts` lines 2-12) has no math-rendering plugin, so these formulas appear as unformatted source notation rather than rendered equations. | Convert formulas to accessible plain-text/Unicode notation or add an approved math-rendering path and verify it on the live page. |
| P1-HLDCONCEPTS-01-F12 | /hld-concepts/api-gateway/ | 4 | P1 | Evidence JSON `/hld-concepts/api-gateway/`: `level_badges_shown: ["intermediate"]`. The theory includes control/data planes, a numeric latency budget, multiple failure modes, and service-mesh/gateway comparisons (`api-gateway/THEORY.md` lines 19-22, 68-92); rubric signals advanced for production failure and scale detail. | Propose and display advanced for this lesson. |
| P1-HLDCONCEPTS-01-F13 | /hld-concepts/cache-invalidation-patterns/ | 4 | P1 | Evidence JSON `/hld-concepts/cache-invalidation-patterns/`: `level_badges_shown: ["intermediate"]`. The theory covers concurrent cache/DB races and CDC invalidation (`cache-invalidation-patterns/THEORY.md` lines 60-72) as well as Bloom-filter sizing (`lines 130-139`), matching the rubric's advanced failure/concurrency signals. | Propose and display advanced for this lesson. |
| P1-HLDCONCEPTS-01-F14 | /hld-concepts/cassandra/ | 4 | P1 | Evidence JSON `/hld-concepts/cassandra/`: `level_badges_shown: ["intermediate"]`. `cassandra/THEORY.md` lines 12-17 covers partition-key modeling/hotspots; lines 35-47 covers quorum consistency, replica failures, and repair; lines 58-59 discusses latency/availability trade-offs and operational discipline. This matches the rubric's advanced prerequisite and failure-depth signals. | Propose and display advanced for this lesson. |
| P1-HLDCONCEPTS-01-F15 | /hld-concepts/cdn/ | 4 | P1 | Evidence JSON `/hld-concepts/cdn/`: `level_badges_shown: ["intermediate"]`. `cdn/THEORY.md` lines 98-112 compares GeoDNS and Anycast/BGP with failover trade-offs; lines 140-146 covers costs and security; the lesson also discusses global scaling. Rubric rule 4 says to pick the higher level when both fit. | Propose and display advanced for this lesson. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| /hld-concepts/ | intermediate | beginner | This is a navigation catalogue, not a lesson requiring distributed-systems prerequisites; the badge should not imply intermediate lesson depth. |
| /hld-concepts/api-design/ | intermediate | intermediate | Combines API styles, pagination, idempotency, security, and evolution trade-offs for a standard interview discussion. |
| /hld-concepts/api-gateway/ | intermediate | advanced | Assumes several HLD building blocks and treats control/data planes, latency budgets, production failure modes, and resilience. |
| /hld-concepts/cache-invalidation-patterns/ | intermediate | advanced | Requires cache fundamentals and concurrency/distributed-failure reasoning, with CDC and sizing detail. |
| /hld-concepts/caching/ | intermediate | intermediate | Combines common cache patterns, freshness, and trade-offs at standard interview depth. |
| /hld-concepts/cap-theorem/ | intermediate | intermediate | Applies consistency/availability trade-offs to interview scenarios; depth is more than a simple definition but does not require production-scale design. |
| /hld-concepts/cassandra/ | intermediate | advanced | Depends on NoSQL, partitioning, and consistency concepts and covers distributed storage behavior and operational failure trade-offs. |
| /hld-concepts/cdn/ | intermediate | advanced | Combines global routing/caching alternatives with scale, security, failure, and cost considerations. |

## Changes since 2026-12-04

- The earlier report's duplicate-H1 findings remain supported by today's rendered evidence; they are retained above (one per article page).
- The earlier level concerns for cache invalidation, Cassandra, and CDN remain supported; API Gateway's level mismatch is also retained because the current badge remains intermediate and the source depth supports advanced.
- The earlier assertions that linked GitHub resources made the lessons incomplete are not retained: today's crawl records only supplementary diagram/flashcard source links, no broken/blocked links, and the page route renders both THEORY and INTERVIEW-QA (`hld-concepts/[concept]/page.tsx` lines 51-63). Runnable source code is supplementary to the lesson, not evidence that the on-page lesson is cut off.
- The prior index navigation concern is not retained: the index has a breadcrumb and is itself the section root; previous/next article controls are appropriate to individual articles, not the catalogue. The index's separate ordering issue is retained as F01.
- A source-content issue newly recorded this round is the literal escaped newline in API Gateway theory (F10); today's evidence does not report raw Markdown, but source line 256 still contains the malformed sequence.

## Not checked

- Round B's independent checks 1-7 are pending Phase 2 Instinct AI; no Round B confirmation is claimed.
- The supplied evidence crawl reports all listed pages loaded with HTTP 200, no console errors, no raw Markdown outside code, no unrendered Mermaid after the wait, no desktop/mobile overflow, and empty `broken_or_blocked_links` arrays. I relied on that crawl as instructed and did not launch a separate browser session or re-run link requests.
- The evidence does not include a visual screenshot or exact target-by-target link inventory. This report therefore does not claim a fresh visual inspection beyond the crawl fields, nor does it independently validate each link target.
