# P1-PATTERNS-01

Task: P1-PATTERNS-01
Round A: Copilot CLI
Round B: AGY CLI (Gemini 4 Hydrogen medium)
Date: 2026-12-04
Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-PATTERNS-01-F01 | `/patterns/behavioral/chain-of-responsibility/` | 1 Renders | P1 | The crawl reports two h1 elements: "Chain Of Responsibility" and "Chain of Responsibility Pattern - Theory & Interview Guide". Source: `01-design-patterns/behavioral/chain-of-responsibility/THEORY.md` repeats the full guide title. | Render one page title h1 and demote the guide title or remove the duplicated heading. |
| P1-PATTERNS-01-F02 | `/patterns/behavioral/command/` | 1 Renders | P1 | The crawl reports two h1 elements: "Command" and "Command Pattern - Theory & Interview Guide". Source: `01-design-patterns/behavioral/command/THEORY.md` repeats the full guide title. | Render one page title h1 and demote the guide title or remove the duplicated heading. |
| P1-PATTERNS-01-F03 | `/patterns/behavioral/interpreter/` | 1 Renders | P1 | The crawl reports two h1 elements: "Interpreter" and "Interpreter Pattern - Theory & Interview Guide". Source: `01-design-patterns/behavioral/interpreter/THEORY.md` repeats the full guide title. | Render one page title h1 and demote the guide title or remove the duplicated heading. |
| P1-PATTERNS-01-F04 | `/patterns/behavioral/iterator/` | 1 Renders | P1 | The crawl reports two h1 elements: "Iterator" and "Iterator Pattern - Theory & Interview Guide". Source: `01-design-patterns/behavioral/iterator/THEORY.md` repeats the full guide title. | Render one page title h1 and demote the guide title or remove the duplicated heading. |
| P1-PATTERNS-01-F05 | `/patterns/behavioral/mediator/` | 1 Renders | P1 | The crawl reports two h1 elements: "Mediator" and "Mediator Pattern - Theory & Interview Guide". Source: `01-design-patterns/behavioral/mediator/THEORY.md` repeats the full guide title. | Render one page title h1 and demote the guide title or remove the duplicated heading. |
| P1-PATTERNS-01-F06 | `/patterns/behavioral/memento/` | 1 Renders | P1 | The crawl reports two h1 elements: "Memento" and "Memento Pattern - Theory & Interview Guide". Source: `01-design-patterns/behavioral/memento/THEORY.md` repeats the full guide title. | Render one page title h1 and demote the guide title or remove the duplicated heading. |
| P1-PATTERNS-01-F07 | `/patterns/` | 1 Renders | P1 | The crawl reports 67 article words. The page is primarily a 23-item catalog, with source text at `01-design-patterns/README.md` and no substantive lesson body. | Add a short explanation of category progression and pattern prerequisites instead of a catalog-only landing page. |
| P1-PATTERNS-01-F08 | `/patterns/behavioral/` | 1 Renders | P1 | The crawl reports 32 article words. Source: `01-design-patterns/behavioral/README.md` contains an overview, catalog, learning order, relationships, and selection guide, but the live crawl excerpt exposes only the heading and 11 pattern links. | Surface the behavioral overview and learning-order material on this hub rather than a 32-word catalog. |
| P1-PATTERNS-01-F09 | `/patterns/` | 6 Navigation | P1 | The crawl reports breadcrumb true and previous/next nav false. | Add previous and next article navigation for this section page, or explicitly link to the behavioral, structural, and creational learning paths. |
| P1-PATTERNS-01-F10 | `/patterns/behavioral/` | 6 Navigation | P1 | The crawl reports breadcrumb true and previous/next nav false. | Add previous and next navigation for the category hub and link back to the design-patterns index. |
| P1-PATTERNS-01-F11 | `/patterns/` | 4 Level | P1 | The crawl shows the intermediate badge. The root page is a navigation and catalog overview; it assumes only basic programming and names categories and patterns. Source: `01-design-patterns/README.md`. | Set the page level to beginner or present the level as category navigation rather than an intermediate lesson. |
| P1-PATTERNS-01-F12 | `/patterns/behavioral/` | 4 Level | P1 | The crawl shows the intermediate badge. The hub defines behavioral patterns and introduces a catalog without a worked problem or trade-offs. Source: `01-design-patterns/behavioral/README.md`. | Set the hub to beginner. |
| P1-PATTERNS-01-F13 | `/patterns/behavioral/chain-of-responsibility/` | 4 Level | P1 | The crawl shows intermediate. Source: `01-design-patterns/behavioral/README.md` places Chain of Responsibility in the advanced group, and the page covers chain configuration and middleware trade-offs. | Set the page level to advanced. |
| P1-PATTERNS-01-F14 | `/patterns/behavioral/interpreter/` | 4 Level | P1 | The crawl shows intermediate. The page assumes grammars, abstract syntax trees, parser generators, and performance trade-offs. Source: `01-design-patterns/behavioral/interpreter/THEORY.md` and `01-design-patterns/behavioral/README.md`, which places Interpreter in advanced. | Set the page level to advanced. |
| P1-PATTERNS-01-F15 | `/patterns/behavioral/mediator/` | 4 Level | P1 | The crawl shows intermediate. The page assumes object collaboration design and discusses centralized control, God-object risk, and alternatives. Source: `01-design-patterns/behavioral/mediator/THEORY.md` and `01-design-patterns/behavioral/README.md`, which places Mediator in advanced. | Set the page level to advanced. |
| P1-PATTERNS-01-F16 | `/patterns/behavioral/memento/` | 4 Level | P1 | The crawl shows intermediate. The page assumes encapsulation, undo/redo, snapshots, memory trade-offs, and nested Java implementation details. Source: `01-design-patterns/behavioral/memento/THEORY.md` and `01-design-patterns/behavioral/README.md`, which places Memento in advanced. | Set the page level to advanced. |
| P1-PATTERNS-01-F17 | `/patterns/` | 5 Order | P1 | The live catalog is presented by category as Creational, Structural, then Behavioral. Source: `01-design-patterns/README.md` defines a separate Recommended Learning Order across foundations, intermediate patterns, advanced patterns, and specialized patterns. | Replace the fixed category sequence with a progressive learner sequence or show both a learning sequence and an alphabetical reference catalog. |
| P1-PATTERNS-01-F18 | `/patterns/behavioral/` | 5 Order | P1 | The crawl lists behavioral patterns alphabetically. Source: `01-design-patterns/behavioral/README.md` defines the learner sequence Strategy, Observer, Command, Template Method, State, Iterator, Chain of Responsibility, Mediator, Memento, Visitor, and Interpreter. | Group or sort by the documented beginner, intermediate, and advanced sequence rather than directory name. |
| P1-PATTERNS-01-F19 | `/patterns/behavioral/chain-of-responsibility/` | 5 Order | P1 | Chain of Responsibility is alphabetically first in the live behavioral excerpt. Source: `01-design-patterns/behavioral/README.md` places it seventh, in the advanced group. | Place it after the intermediate behavioral patterns and link back to the category learning path. |
| P1-PATTERNS-01-F20 | `/patterns/behavioral/command/` | 5 Order | P1 | Command appears second in the live alphabetical excerpt. Source: `01-design-patterns/behavioral/README.md` places Command third in the beginner group. | Move Command earlier in the behavioral learning sequence, after Strategy and Observer. |
| P1-PATTERNS-01-F21 | `/patterns/behavioral/interpreter/` | 5 Order | P1 | Interpreter appears before the more foundational Iterator and Mediator patterns in the live alphabetical excerpt. Source: `01-design-patterns/behavioral/README.md` places Interpreter eleventh and in the advanced group. | Move Interpreter to the end of the behavioral sequence. |
| P1-PATTERNS-01-F22 | `/patterns/behavioral/iterator/` | 5 Order | P1 | Iterator appears between Interpreter and Mediator in the live alphabetical excerpt. Source: `01-design-patterns/behavioral/README.md` places Iterator sixth in the intermediate group. | Sequence Iterator after State and before Chain of Responsibility. |
| P1-PATTERNS-01-F23 | `/patterns/behavioral/mediator/` | 5 Order | P1 | Mediator appears between Iterator and Memento in the live alphabetical excerpt. Source: `01-design-patterns/behavioral/README.md` places Mediator eighth in the advanced group. | Sequence Mediator after Chain of Responsibility and before Memento. |
| P1-PATTERNS-01-F24 | `/patterns/behavioral/memento/` | 5 Order | P1 | Memento appears after Mediator in the live alphabetical excerpt. Source: `01-design-patterns/behavioral/README.md` places Memento ninth in the advanced group. | Sequence Memento after Mediator and before Visitor. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/patterns/` | intermediate | beginner | It is a catalog and navigation page rather than a lesson, with no required prerequisites beyond basic programming. |
| `/patterns/behavioral/` | intermediate | beginner | It defines and lists behavioral patterns without a worked interview problem or trade-off. |
| `/patterns/behavioral/chain-of-responsibility/` | intermediate | advanced | Source sequencing marks it advanced, and it assumes chain configuration, middleware, and handler trade-offs. |
| `/patterns/behavioral/command/` | intermediate | intermediate | It combines request encapsulation, invoker/receiver roles, undo/redo, and a worked interview question. |
| `/patterns/behavioral/interpreter/` | intermediate | advanced | It assumes grammar and AST concepts plus parser-generator and performance trade-offs. |
| `/patterns/behavioral/iterator/` | intermediate | intermediate | It combines collection internals, traversal interfaces, and language-specific iteration behavior. |
| `/patterns/behavioral/mediator/` | intermediate | advanced | It assumes object-collaboration design and compares centralized versus observer-style communication. |
| `/patterns/behavioral/memento/` | intermediate | advanced | It assumes encapsulation and undo/redo design, with memory trade-offs and snapshot implementation choices. |

## Round B

### Verification of Round A Findings

| Round A ID | Verdict | Note |
|---|---|---|
| P1-PATTERNS-01-F01 | CONFIRMED | Crawl shows two `<h1>` elements: `Chain Of Responsibility` and `Chain of Responsibility Pattern - Theory & Interview Guide` (from `theory.md`, matched case-insensitively as `THEORY.md`). |
| P1-PATTERNS-01-F02 | CONFIRMED | Crawl shows two `<h1>` elements: `Command` and `Command Pattern - Theory & Interview Guide`. |
| P1-PATTERNS-01-F03 | CONFIRMED | Crawl shows two `<h1>` elements: `Interpreter` and `Interpreter Pattern - Theory & Interview Guide`. |
| P1-PATTERNS-01-F04 | CONFIRMED | Crawl shows two `<h1>` elements: `Iterator` and `Iterator Pattern - Theory & Interview Guide`. |
| P1-PATTERNS-01-F05 | CONFIRMED | Crawl shows two `<h1>` elements: `Mediator` and `Mediator Pattern - Theory & Interview Guide`. |
| P1-PATTERNS-01-F06 | CONFIRMED | Crawl shows two `<h1>` elements: `Memento` and `Memento Pattern - Theory & Interview Guide`. |
| P1-PATTERNS-01-F07 | CONFIRMED | Crawl shows 67 article words; `01-design-patterns/README.md` overview, catalog table, learning order, and guidance are omitted on `/patterns/`. |
| P1-PATTERNS-01-F08 | CONFIRMED | Crawl shows 32 article words; `01-design-patterns/behavioral/README.md` overview, learning order, relationships, and selection guide are omitted on `/patterns/behavioral/`. |
| P1-PATTERNS-01-F09 | CONFIRMED | Crawl shows `breadcrumb: True; previous/next nav: False` on `/patterns/`. |
| P1-PATTERNS-01-F10 | CONFIRMED | Crawl shows `breadcrumb: True; previous/next nav: False` on `/patterns/behavioral/` (no prev/next between Creational, Structural, Behavioral). |
| P1-PATTERNS-01-F11 | CONFIRMED | Crawl shows `level badge shown: intermediate` on `/patterns/`. |
| P1-PATTERNS-01-F12 | CONFIRMED | Crawl shows `level badge shown: intermediate` on `/patterns/behavioral/`. |
| P1-PATTERNS-01-F13 | NOT REPRODUCIBLE | Crawl shows `intermediate`, and `theory.md` has no scale numbers, concurrency/consistency issues, or production failure modes required for `advanced` in `LEVEL-RUBRIC.md` (`behavioral/README.md` groups it as advanced for learning order, not rubric criteria). |
| P1-PATTERNS-01-F14 | NOT REPRODUCIBLE | Crawl shows `intermediate`, and `interpreter/theory.md` has no scale numbers, concurrency/consistency issues, or production failure modes required for `advanced` in `LEVEL-RUBRIC.md`. |
| P1-PATTERNS-01-F15 | NOT REPRODUCIBLE | Crawl shows `intermediate`, and `mediator/theory.md` has no scale numbers, concurrency/consistency issues, or production failure modes required for `advanced` in `LEVEL-RUBRIC.md`. |
| P1-PATTERNS-01-F16 | NOT REPRODUCIBLE | Crawl shows `intermediate`, and `memento/theory.md` has no scale numbers, concurrency/consistency issues, or production failure modes required for `advanced` in `LEVEL-RUBRIC.md`. |
| P1-PATTERNS-01-F17 | CONFIRMED | `/patterns/` lists Creational, Structural, Behavioral alphabetically inside each category rather than by the learning order in `01-design-patterns/README.md`. |
| P1-PATTERNS-01-F18 | CONFIRMED | `/patterns/behavioral/` lists all 11 patterns alphabetically rather than by the Beginner -> Intermediate -> Advanced order in `01-design-patterns/behavioral/README.md`. |
| P1-PATTERNS-01-F19 | CONFIRMED | Chain of Responsibility appears 1st alphabetically instead of 7th (after Strategy, Observer, Command, Template Method, State, Iterator). |
| P1-PATTERNS-01-F20 | CONFIRMED | Command appears 2nd alphabetically (after Chain of Responsibility) instead of after Strategy and Observer. |
| P1-PATTERNS-01-F21 | CONFIRMED | Interpreter appears 3rd alphabetically instead of at the end of the behavioral sequence. |
| P1-PATTERNS-01-F22 | CONFIRMED | Iterator appears 4th alphabetically (after Interpreter) instead of before Chain of Responsibility and Interpreter. |
| P1-PATTERNS-01-F23 | CONFIRMED | Mediator appears 5th alphabetically instead of after foundational patterns and Observer. |
| P1-PATTERNS-01-F24 | CONFIRMED | Memento appears 6th alphabetically instead of after Command and Mediator. |

### Findings Missed by Round A

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-PATTERNS-01-B01 | `/patterns/behavioral/command/` | 2 Complete | P1 | `PatternPage` renders only `command/theory.md` (304 article words). It has no Python code example (only Java snippets, despite `/patterns/` stating "23 GoF patterns in Java & Python"), lacks `When to Use`, `Structure`, and `Related Patterns` sections, and omits `README.md` Mermaid diagram plus `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests. | Add Python examples and missing sections to `command/theory.md`, and render or link `README.md` and `v1-basic`/`v2-variant`/`v3-advanced` code/tests on the pattern page. |
| P1-PATTERNS-01-B02 | `/patterns/behavioral/chain-of-responsibility/` | 2 Complete | P1 | `PatternPage` renders only `theory.md` (548 article words); `README.md` Mermaid class diagram and `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests are neither rendered nor linked. | Render or link `README.md` (including its Mermaid diagram) and the `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests. |
| P1-PATTERNS-01-B03 | `/patterns/behavioral/interpreter/` | 2 Complete | P1 | `PatternPage` renders only `theory.md` (471 article words); `README.md` Mermaid class diagram and `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests are neither rendered nor linked. | Render or link `README.md` (including its Mermaid diagram) and the `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests. |
| P1-PATTERNS-01-B04 | `/patterns/behavioral/iterator/` | 2 Complete | P1 | `PatternPage` renders only `theory.md` (496 article words); `README.md` Mermaid class diagram and `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests are neither rendered nor linked. | Render or link `README.md` (including its Mermaid diagram) and the `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests. |
| P1-PATTERNS-01-B05 | `/patterns/behavioral/mediator/` | 2 Complete | P1 | `PatternPage` renders only `theory.md` (483 article words); `README.md` Mermaid class diagram and `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests are neither rendered nor linked. | Render or link `README.md` (including its Mermaid diagram) and the `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests. |
| P1-PATTERNS-01-B06 | `/patterns/behavioral/memento/` | 2 Complete | P1 | `PatternPage` renders only `theory.md` (563 article words); `README.md` Mermaid class diagram and `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests are neither rendered nor linked. | Render or link `README.md` (including its Mermaid diagram) and the `v1-basic`/`v2-variant`/`v3-advanced` Java/Python implementations and tests. |
| P1-PATTERNS-01-B07 | `/patterns/behavioral/command/` | 4 Level | P1 | Labeled `intermediate`, but `command/theory.md` covers one concept with a small Button/Light example and basic undo stack and no site prerequisites, matching `beginner` in `LEVEL-RUBRIC.md` (and `01-design-patterns/behavioral/README.md` Beginner tier). | Set Command's level to `beginner`. |
| P1-PATTERNS-01-B08 | `/patterns/` | 4 Level | P1 | All 23 pattern links on `/patterns/` (and `/patterns/behavioral/`) show `intermediate` badges because `apps/portal/src/content/registry.ts` hardcodes `difficulty: "intermediate"` for every design pattern. | Add per-pattern entries to `DIFFICULTY` in `apps/portal/src/content/registry.ts` (or frontmatter metadata) per `LEVEL-RUBRIC.md`. |

### Level-Proposal Disagreements

- `/patterns/`: Round A proposes `beginner`; Round B proposes `intermediate` (catalog index spanning beginner, intermediate, and advanced patterns rather than a single beginner lesson).
- `/patterns/behavioral/`: Round A proposes `beginner`; Round B proposes `intermediate` (category index spanning beginner, intermediate, and advanced behavioral patterns).
- `/patterns/behavioral/chain-of-responsibility/`: Round A proposes `advanced`; Round B proposes `intermediate` (`theory.md` has no scale, concurrency/consistency, or production-failure detail required for `advanced` in `LEVEL-RUBRIC.md`).
- `/patterns/behavioral/command/`: Round A proposes `intermediate`; Round B proposes `beginner` (`command/theory.md` has a single concept, small example, and no site prerequisites).
- `/patterns/behavioral/interpreter/`: Round A proposes `advanced`; Round B proposes `intermediate` (`theory.md` lacks scale, concurrency/consistency, and production detail required for `advanced` in `LEVEL-RUBRIC.md`).
- `/patterns/behavioral/mediator/`: Round A proposes `advanced`; Round B proposes `intermediate` (`theory.md` lacks scale, concurrency/consistency, and production detail required for `advanced` in `LEVEL-RUBRIC.md`).
- `/patterns/behavioral/memento/`: Round A proposes `advanced`; Round B proposes `intermediate` (`theory.md` lacks scale, concurrency/consistency, and production detail required for `advanced` in `LEVEL-RUBRIC.md`).

## Not checked

- Desktop visual layout and broken layout behavior were not checked without browser evidence.
- Mermaid diagram rendering and rendered diagram text were not checked; static HTML showed no Mermaid code blocks.
- Client-side search, table-of-contents behavior, and mobile layout were not observed.
- Visual content cutoffs, empty sections, and exact previous/next link labels were not checked beyond the navigation facts in the crawl.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/patterns/` | 200 | 1 / 1 | 67 / 67 | matches crawl |
| `/patterns/behavioral/chain-of-responsibility/` | 200 | 2 / 2 | 548 / 548 | matches crawl |
| `/patterns/behavioral/interpreter/` | 200 | 2 / 2 | 471 / 471 | matches crawl |

P0 rows re-checked: 0.
- none
