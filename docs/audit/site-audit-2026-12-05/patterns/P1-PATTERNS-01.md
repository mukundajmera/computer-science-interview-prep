# P1-PATTERNS-01

- Round A: Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- Round B: Phase 2 Instinct AI (pending)
- Date: 2026-12-05
- Evidence: `docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-01.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-PATTERNS-01-F01 | `/patterns/`, `/patterns/behavioral/` | 1 | P2 | The evidence records `title_tag: "System Design Prep"` for both listing pages, rather than a page-specific title. The route components set visible headings (`apps/portal/src/app/patterns/page.tsx:23-25`; `apps/portal/src/app/patterns/[category]/page.tsx:27-30`) but define no route metadata. | Add route-specific page titles (e.g. “Design Patterns” and “Behavioral Patterns”) while retaining the site name as a suffix. |
| P1-PATTERNS-01-F02 | `/patterns/behavioral/chain-of-responsibility/`, `/patterns/behavioral/command/`, `/patterns/behavioral/interpreter/`, `/patterns/behavioral/iterator/`, `/patterns/behavioral/mediator/`, `/patterns/behavioral/memento/` | 1 | P1 | For each of these six evidence records, `h1_count` is `2`; e.g. Chain of Responsibility has `h1: ["Chain Of Responsibility", "Chain of Responsibility Pattern - Theory & Interview Guide#"]`. The route passes `pattern.title` to the article component (`apps/portal/src/app/patterns/[category]/[pattern]/page.tsx:63-70`), which renders an H1 (`apps/portal/src/components/content/ContentArticlePage.tsx:63-67`), while each selected `THEORY.md` also starts with an H1 (e.g. `01-design-patterns/behavioral/chain-of-responsibility/THEORY.md:1`). | Remove the redundant source H1 or have the article renderer demote/suppress it so each lesson has one H1. |
| P1-PATTERNS-01-F03 | `/patterns/behavioral/` and its listed lessons | 5 | P1 | The behavioral listing and the observed article navigation proceed alphabetically (Chain of Responsibility → Command → Interpreter → Iterator → Mediator → Memento). `apps/portal/src/components/content/PrevNext.tsx:22-26` says reading order is the registry's sorted directory/file order; the registry emits patterns while iterating category and pattern directories (`apps/portal/src/content/registry.ts:189-205`). The rubric says ordering must follow prerequisites, then level, then interview frequency, and “Alphabetical order is never a reason.” | Replace alphabetical ordering with a deliberate learning sequence based on prerequisites and interview frequency, and use that same sequence in the listing and previous/next navigation. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/patterns/` | intermediate | beginner | This is a navigation/index page with no topic prerequisites or lesson content; it can orient a new learner. |
| `/patterns/behavioral/` | intermediate | beginner | This is a category index, not a lesson, and requires no pattern knowledge to use. |
| `/patterns/behavioral/chain-of-responsibility/` | intermediate | intermediate | The theory guide includes standard interview questions and design trade-offs, beyond a definition and small example. |
| `/patterns/behavioral/command/` | intermediate | intermediate | The theory guide covers the pattern as an interview topic with implementation concepts and trade-offs. |
| `/patterns/behavioral/interpreter/` | intermediate | intermediate | The theory guide combines the pattern definition with implementation and interview-level discussion. |
| `/patterns/behavioral/iterator/` | intermediate | intermediate | The theory guide discusses Java/Python iteration and interview distinctions such as fail-fast behavior. |
| `/patterns/behavioral/mediator/` | intermediate | intermediate | The theory guide includes implementation examples and trade-offs such as the “God object” risk. |
| `/patterns/behavioral/memento/` | intermediate | intermediate | The theory guide compares undo approaches and discusses memory trade-offs alongside implementation. |

## Not checked

- Round B and Round C have not been performed; Round B is pending in Phase 2.
- The live evidence is the supplied rendered crawl and polite link check. No additional interactive browser session or independent external-link requests were performed. The evidence records no broken/blocked links for these pages; this report does not independently re-test them.
- The evidence records `headings_with_no_body` for several lesson pages, but the corresponding THEORY sources contain content under these headings (for example, `01-design-patterns/behavioral/mediator/THEORY.md:55-80`). I did not count those scanner flags alone as empty sections.
