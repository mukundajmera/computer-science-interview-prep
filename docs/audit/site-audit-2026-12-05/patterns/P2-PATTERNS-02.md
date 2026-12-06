# P2-PATTERNS-02 Findings

- Task ID: P2-PATTERNS-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/patterns/P1-PATTERNS-02.md`
- Live site reachable: yes. Fetched `/patterns/creational/abstract-factory/` on 2026-12-06; the page loads with the title "Abstract Factory". All other evidence is from `main` source (commit 71060134). Crawl counters such as `title_tag`, `h1_count` and `link_counts` were not re-measured; the underlying mechanisms were confirmed in source.

## Finding check

Verdict tally: 12 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 12 findings in all.

| ID | Verdict | Evidence |
|---|---|---|
| P1-PATTERNS-02-F01 | CONFIRMED | `01-design-patterns/behavioral/observer/THEORY.md:1` is `# Observer Pattern - Theory & Interview Guide` (verified); `ContentArticlePage.tsx:66` adds the page title h1; `MarkdownRenderer.tsx:7-11` does not demote headings, giving 2 h1. |
| P1-PATTERNS-02-F02 | CONFIRMED | `01-design-patterns/behavioral/state/THEORY.md:1` is `# State Pattern - Theory & Interview Guide` (verified); same 2-h1 mechanism. |
| P1-PATTERNS-02-F03 | CONFIRMED | `01-design-patterns/behavioral/strategy/THEORY.md:1` is `# Strategy Pattern - Theory & Interview Guide` (verified); same mechanism. |
| P1-PATTERNS-02-F04 | CONFIRMED | `01-design-patterns/behavioral/template-method/THEORY.md:1` is `# Template Method Pattern - Theory & Interview Guide` (verified); same mechanism. |
| P1-PATTERNS-02-F05 | CONFIRMED | `01-design-patterns/behavioral/visitor/THEORY.md:1` is `# Visitor Pattern - Theory & Interview Guide` (verified); same mechanism. |
| P1-PATTERNS-02-F06 | CONFIRMED | `01-design-patterns/creational/abstract-factory/THEORY.md:1` is `# Abstract Factory Pattern - Theory & Interview Guide` (verified); same mechanism. |
| P1-PATTERNS-02-F07 | CONFIRMED | `01-design-patterns/creational/builder/THEORY.md:1` is `# Builder Pattern - Theory & Interview Guide` (verified); same mechanism. |
| P1-PATTERNS-02-F08 | CONFIRMED | `apps/portal/src/app/patterns/[category]/page.tsx` exports no `metadata`/`generateMetadata` (grep finds none), so the category page falls back to the layout title "System Design Prep" (`app/layout.tsx:20-24`) while its visible h1 is "Creational Patterns". |
| P1-PATTERNS-02-F09 | CONFIRMED | `01-design-patterns/creational/README.md:19-30` specifies the curated learning order (beginner Singleton/Factory Method, intermediate Builder/Prototype, advanced Abstract Factory, verified); `registry.ts:189-205` emits patterns in directory order and `PrevNext.tsx:22-27` uses registry order, so the site sequence is alphabetical instead. |
| P1-PATTERNS-02-F10 | CONFIRMED | `01-design-patterns/creational/README.md:29-30` places Abstract Factory under Advanced (verified); `registry.ts:202` assigns every pattern `difficulty: "intermediate"` (verified in the registry block at 189-205). |
| P1-PATTERNS-02-F11 | CONFIRMED | `01-design-patterns/creational/abstract-factory/THEORY.md:150-155` is the implementations table linking `[Java](./java/v1-basic/)` / `[Python](./python/v1-basic/)` (verified), which resolve to GitHub on the live site. Crawl `link_counts.github_repo: 2` not re-measured. |
| P1-PATTERNS-02-F12 | CONFIRMED | `01-design-patterns/creational/builder/THEORY.md:130-180` contains the illustrative code-pattern sections (Java fluent builder at 130-135 and Python builder at 178-180, verified); the version links likewise point to repo directories. Crawl `link_counts.github_repo: 6` not re-measured. |

## New findings

None.

## Still failing

Only P0 and P1 findings are listed.

| Page | ID | Level | Finding | Source file to change |
|---|---|---|---|---|
| `/patterns/creational/` | P1-PATTERNS-02-F09 | P1 | Site sequence follows alphabetical directory order, not the README's curated learning order. | `PrevNext.tsx` / registry ordering |
| `/patterns/creational/abstract-factory/` | P1-PATTERNS-02-F10 | P1 | Badged intermediate; the repo's own README places Abstract Factory under Advanced. | `registry.ts` difficulty assignment |
| `/patterns/creational/abstract-factory/` | P1-PATTERNS-02-F11 | P1 | Implementation code reachable only via GitHub links. | `THEORY.md` / route rendering |
| `/patterns/creational/builder/` | P1-PATTERNS-02-F12 | P1 | Version implementations reachable only via GitHub links. | `THEORY.md` / route rendering |

## Level comparison

P1 proposes one change: `/patterns/creational/abstract-factory/` from intermediate to advanced, matching the repo README's own Advanced classification (verified above); `/patterns/creational/` is marked N/A as a category index, and the other six pages keep intermediate. The cited content evidence exists in source. I agree with the proposals.

## Not checked

- Live-site `title_tag`, `h1_count` and `link_counts` per page: not re-measured (mechanisms confirmed in source; one live page fetched).
- Interactive behavior of the pattern pages (code tabs) on the live site: not exercised.
- Reviewer-follow-up from prior rounds: none.
