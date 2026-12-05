# P1-PATTERNS-02

- **Round A:** Codex CLI (Linux laptop), fallback because the AGY CLI Gemini quota ran out
- **Round B:** Phase 2 Instinct AI (pending)
- **Date:** 2026-12-05
- **Live evidence:** `docs/audit/site-audit-2026-12-05/evidence/P1-PATTERNS-02.json`

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-PATTERNS-02-F01 | `/patterns/behavioral/observer/` | 1 | P2 | Evidence `h1`: `Observer`; `Observer Pattern - Theory & Interview Guide#` (2 H1s). Source `01-design-patterns/behavioral/observer/THEORY.md:1` supplies the second title; `ContentArticlePage.tsx:66` supplies the page title. | Render the Markdown lesson title as a non-H1 (or omit it) so the page has one H1. |
| P1-PATTERNS-02-F02 | `/patterns/behavioral/state/` | 1 | P2 | Evidence `h1`: `State`; `State Pattern - Theory & Interview Guide#` (2 H1s). Source `01-design-patterns/behavioral/state/THEORY.md:1`; `ContentArticlePage.tsx:66`. | Render the Markdown lesson title as a non-H1 (or omit it) so the page has one H1. |
| P1-PATTERNS-02-F03 | `/patterns/behavioral/strategy/` | 1 | P2 | Evidence `h1`: `Strategy`; `Strategy Pattern - Theory & Interview Guide#` (2 H1s). Source `01-design-patterns/behavioral/strategy/THEORY.md:1`; `ContentArticlePage.tsx:66`. | Render the Markdown lesson title as a non-H1 (or omit it) so the page has one H1. |
| P1-PATTERNS-02-F04 | `/patterns/behavioral/template-method/` | 1 | P2 | Evidence `h1`: `Template Method`; `Template Method Pattern - Theory & Interview Guide#` (2 H1s). Source `01-design-patterns/behavioral/template-method/THEORY.md:1`; `ContentArticlePage.tsx:66`. | Render the Markdown lesson title as a non-H1 (or omit it) so the page has one H1. |
| P1-PATTERNS-02-F05 | `/patterns/behavioral/visitor/` | 1 | P2 | Evidence `h1`: `Visitor`; `Visitor Pattern - Theory & Interview Guide#` (2 H1s). Source `01-design-patterns/behavioral/visitor/THEORY.md:1`; `ContentArticlePage.tsx:66`. | Render the Markdown lesson title as a non-H1 (or omit it) so the page has one H1. |
| P1-PATTERNS-02-F06 | `/patterns/creational/abstract-factory/` | 1 | P2 | Evidence `h1`: `Abstract Factory`; `Abstract Factory Pattern - Theory & Interview Guide#` (2 H1s). Source `01-design-patterns/creational/abstract-factory/THEORY.md:1`; `ContentArticlePage.tsx:66`. | Render the Markdown lesson title as a non-H1 (or omit it) so the page has one H1. |
| P1-PATTERNS-02-F07 | `/patterns/creational/builder/` | 1 | P2 | Evidence `h1`: `Builder`; `Builder Pattern - Theory & Interview Guide#` (2 H1s). Source `01-design-patterns/creational/builder/THEORY.md:1`; `ContentArticlePage.tsx:66`. | Render the Markdown lesson title as a non-H1 (or omit it) so the page has one H1. |
| P1-PATTERNS-02-F08 | `/patterns/creational/` | 1 | P2 | Evidence `title_tag`: `System Design Prep`; `h1`: `Creational Patterns`. `apps/portal/src/app/patterns/[category]/page.tsx:20-33` renders a category page without page-specific metadata. | Add category-specific metadata so the browser title identifies Creational Patterns. |
| P1-PATTERNS-02-F09 | `/patterns/creational/` | 5 | P1 | `01-design-patterns/creational/README.md:19-30` specifies Singleton and Factory Method as beginner, Builder and Prototype as intermediate, Abstract Factory as advanced. `apps/portal/src/content/registry.ts:195-203` emits directory order, while `apps/portal/src/app/patterns/[category]/page.tsx:21-31` displays that order. | Use the stated learning order for the category list rather than alphabetical directory order. |
| P1-PATTERNS-02-F10 | `/patterns/creational/abstract-factory/` | 4 | P1 | Evidence `level_badges_shown`: `intermediate`. `01-design-patterns/creational/README.md:29-30` explicitly places Abstract Factory under Advanced; `apps/portal/src/content/registry.ts:202` assigns every pattern `intermediate`. | Set this pattern's difficulty to advanced; the product-family/factory-composition material is the advanced creational lesson in the source curriculum. |
| P1-PATTERNS-02-F11 | `/patterns/creational/abstract-factory/` | 2 | P1 | Evidence `github_link_samples` has Java and Python links to `.../abstract-factory/{java,python}/v1-basic`; `link_counts.github_repo`: 2. `01-design-patterns/creational/abstract-factory/THEORY.md:150-155` lists the implementation at those locations. | Keep the lesson's explanation and snippets, but make clear that the complete Java/Python implementation is off-page (or include it inline) so learners can complete the lesson without leaving it. |
| P1-PATTERNS-02-F12 | `/patterns/creational/builder/` | 2 | P1 | Evidence `github_link_samples` lists Java and Python links for `v1-basic`, `v2-variant`, and `v3-advanced`; `link_counts.github_repo`: 6. The lesson source `01-design-patterns/creational/builder/THEORY.md:130-180` provides illustrative snippets, not those full versioned implementations. | Clarify that all three complete Java/Python implementation tracks are off-page (or embed them / provide readable local pages); keep the current snippets as examples. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/patterns/behavioral/observer/` | intermediate | intermediate | Covers push/pull, coupling and failure/trade-offs, plus interview questions; standard application-level pattern lesson. |
| `/patterns/behavioral/state/` | intermediate | intermediate | Explains state transitions and contrasts State with Strategy; a standard interview application. |
| `/patterns/behavioral/strategy/` | intermediate | intermediate | Includes trade-offs, common mistakes, functional alternatives and State comparison; standard interview depth. |
| `/patterns/behavioral/template-method/` | intermediate | intermediate | Explains algorithm skeleton/hooks and alternatives/trade-offs at standard interview depth. |
| `/patterns/behavioral/visitor/` | intermediate | intermediate | Uses the visitor/double-dispatch structure and compares alternatives; suitable as a standard pattern interview lesson. |
| `/patterns/creational/` | intermediate badges appear on five cards | N/A — category index | This is a directory/index, not a lesson unit; show each pattern's level on its card but do not assign a level to the index itself. |
| `/patterns/creational/abstract-factory/` | intermediate | advanced | The source curriculum explicitly labels it advanced; it combines product families, factory selection, and relationships to other creational patterns. |
| `/patterns/creational/builder/` | intermediate | intermediate | Covers construction trade-offs, validation, mutability/thread-safety, and a worked pattern example; standard interview application. |

## Not checked

- No page was unreachable in the supplied crawl: all eight records show `http_status: 200` and `load_error: null`. The evidence reports no raw Markdown, unrendered Mermaid, overflow, console errors, or broken/blocked links on these pages; therefore no link is reported dead. No 403/429 external-link case was recorded.
- The supplied rendered crawl is treated as the live-page observation as instructed; I did not independently repeat the browser crawl or re-request links in this round.
- Round B's independent repeat is pending Phase 2 Instinct AI. No Round B confirmations are claimed here.
