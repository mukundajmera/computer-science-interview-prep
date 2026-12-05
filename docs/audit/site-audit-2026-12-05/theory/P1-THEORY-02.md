# P1-THEORY-02 — Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out

- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Live evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-THEORY-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-THEORY-02-F01 | `/theory/cheat-sheets/interview-followups/` | 1 | P2 | Evidence `h1_count: 2`; `00-theory/cheat-sheets/interview-followups.md:1` has a Markdown H1 while `ContentArticlePage.tsx` renders another H1 for the registry title. | Remove the redundant source H1 or suppress the generated title for this content pattern; preserve one semantic page H1. |
| P1-THEORY-02-F02 | `/theory/cheat-sheets/lld-patterns-guide/` | 1 | P2 | Evidence `h1_count: 2`; `00-theory/cheat-sheets/lld-patterns-guide.md:1` has a Markdown H1 in addition to `ContentArticlePage.tsx`'s H1. | Keep one H1; retain “LLD” capitalization in the chosen title. |
| P1-THEORY-02-F03 | `/theory/cheat-sheets/performance-numbers/` | 1 | P2 | Evidence `h1_count: 2`; `00-theory/cheat-sheets/performance-numbers.md:1` plus `ContentArticlePage.tsx`'s generated H1. | Remove the redundant source H1 or otherwise ensure a single semantic page H1. |
| P1-THEORY-02-F04 | `/theory/complexity-analysis/big-o-notation/` | 1 | P2 | Evidence `h1_count: 2`; `00-theory/complexity-analysis/big-o-notation.md:8` has `# Big O Notation`, in addition to the H1 emitted by `ContentArticlePage.tsx`. | Remove the duplicate Markdown H1 or change the renderer to avoid duplicate page titles. |
| P1-THEORY-02-F05 | `/theory/complexity-analysis/common-complexities/` | 1 | P2 | Evidence `h1_count: 2`; source starts with `# Common Algorithm Complexities` (`00-theory/complexity-analysis/common-complexities.md:1`), alongside the generated title H1. | Keep one semantic page H1. |
| P1-THEORY-02-F06 | `/theory/concurrency/deadlock-theory-and-coffman-conditions/` | 1 | P2 | Evidence `h1_count: 2`; `00-theory/concurrency/deadlock-theory-and-coffman-conditions.md:1` has a Markdown H1 in addition to the generated H1. | Keep one semantic page H1. |
| P1-THEORY-02-F07 | `/theory/complexity-analysis/` | 1 | P2 | Evidence `title_tag: "System Design Prep"` while H1 is `Complexity Analysis`; `apps/portal/src/app/theory/[topicArea]/page.tsx` has no route metadata generation, so the layout default title remains. | Add section-page metadata with a descriptive title (and suitable description). |
| P1-THEORY-02-F08 | `/theory/concurrency/` | 1 | P2 | Evidence `title_tag: "System Design Prep"` while H1 is `Concurrency`; `apps/portal/src/app/theory/[topicArea]/page.tsx` has no route metadata generation, so the layout default title remains. | Add section-page metadata with a descriptive title (and suitable description). |
| P1-THEORY-02-F09 | `/theory/cheat-sheets/interview-followups/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; source asks about scaling, sharding, concurrent requests, race conditions and locks (`00-theory/cheat-sheets/interview-followups.md:42-57`), beyond a one-idea beginner page. Registry assigns every theory article `difficulty: "beginner"` (`apps/portal/src/content/registry.ts:171-179`). | Set this interview-application cheat sheet to intermediate. |
| P1-THEORY-02-F10 | `/theory/cheat-sheets/lld-patterns-guide/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; it maps several GoF patterns onto LLD designs and gives recognition/misuse guidance (`00-theory/cheat-sheets/lld-patterns-guide.md:15-29,32-59,97-102`). Registry hard-codes theory difficulty as beginner (`apps/portal/src/content/registry.ts:171-179`). | Set to intermediate: applying multiple patterns and their trade-offs presumes pattern/LLD basics. |
| P1-THEORY-02-F11 | `/theory/cheat-sheets/performance-numbers/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; the page uses latency/throughput ranges, p95/p99, SLOs and scale-trigger cues (`00-theory/cheat-sheets/performance-numbers.md:23-49,53-64`). Registry hard-codes theory difficulty as beginner (`apps/portal/src/content/registry.ts:171-179`). | Set to intermediate: it is a system-design interview application/reference rather than a first fundamentals lesson. |
| P1-THEORY-02-F12 | `/theory/complexity-analysis/big-o-notation/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; beyond definitions it combines time/space analysis, amortized complexity, boundary trade-offs and code examples (`00-theory/complexity-analysis/big-o-notation.md:45-49,95-113,292-323`). Registry hard-codes theory difficulty as beginner (`apps/portal/src/content/registry.ts:171-179`). | Set to intermediate to reflect the assumed programming/algorithm basics and combined application. |
| P1-THEORY-02-F13 | `/theory/complexity-analysis/common-complexities/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; this reference compares sorting, tree, graph and heap algorithm complexities (`00-theory/complexity-analysis/common-complexities.md:1-7,101-110,187-197,269-278`). Registry hard-codes theory difficulty as beginner (`apps/portal/src/content/registry.ts:171-179`). | Set to intermediate: the breadth assumes familiarity with common data structures and algorithms. |
| P1-THEORY-02-F14 | `/theory/concurrency/deadlock-theory-and-coffman-conditions/` | 4 | P1 | Evidence `level_badges_shown: ["beginner"]`; lesson spans resource-allocation graphs, lock ordering, Banker's algorithm, and database wait-die/wound-wait schemes (`00-theory/concurrency/deadlock-theory-and-coffman-conditions.md:22-53,67-73,175-187,191-217`). Registry hard-codes theory difficulty as beginner (`apps/portal/src/content/registry.ts:171-179`). | Set to advanced: it assumes concurrency/locking and graph or transaction concepts and covers multiple prevention/avoidance designs. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/theory/cheat-sheets/interview-followups/` | beginner | intermediate | Assumes LLD and asks learners to apply scaling, failure and concurrency concepts. |
| `/theory/cheat-sheets/lld-patterns-guide/` | beginner | intermediate | Maps and applies multiple patterns across standard LLD problems. |
| `/theory/cheat-sheets/performance-numbers/` | beginner | intermediate | Uses scale metrics and SLO/traffic reasoning in interview designs. |
| `/theory/complexity-analysis/` | beginner | beginner | This is a short navigational index, not a lesson; its level badges describe listed child articles. |
| `/theory/complexity-analysis/big-o-notation/` | beginner | intermediate | Combines time and space analysis, amortized analysis, examples and trade-offs. |
| `/theory/complexity-analysis/common-complexities/` | beginner | intermediate | Assumes basic algorithms/data structures and compares complexity across several families. |
| `/theory/concurrency/` | beginner | beginner | This is a navigational index rather than a standalone lesson; its badges describe child articles. |
| `/theory/concurrency/deadlock-theory-and-coffman-conditions/` | beginner | advanced | Requires concurrency/locking and graph/transaction concepts; covers multiple production-oriented techniques. |

## Not checked

- Round A used the provided live-site crawl and link-check evidence as the observation; I did not independently reopen the live pages or repeat the external link requests. Thus link status is reported only as recorded in the evidence (`broken_or_blocked_links: []` for all eight page records), not as a separately repeated check. The supplied method used one attempt and notes that external 403/429 responses can be bot blocking.
- The evidence contains no broken/blocked links, no console errors, no raw Markdown outside code, no unrendered Mermaid after wait, and no desktop/mobile overflow for the listed pages. I found no corresponding NO for checks 2, 3, 5, 6, or 7 in the supplied crawl/source review. Round B must independently repeat all seven checks.
