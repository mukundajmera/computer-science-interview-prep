# P1-LLD-01 Findings

- Task ID: P1-LLD-01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-LLD-01-F01 | `/lld/` | 1 | P2 | Evidence pack: `title tag: System Design Prep` instead of a page-specific title. | Set `<title>` in `apps/portal/src/app/lld/page.tsx` metadata to `LLD Projects - System Design Prep`. |
| P1-LLD-01-F02 | `/lld/` | 2 | P1 | Evidence pack: `article words: 230`; excerpt shows only project titles and difficulty badges with no descriptions or learning path. | Add a short introduction, prerequisite guidance, and one-line summaries per project card. |
| P1-LLD-01-F03 | `/lld/` | 5 | P1 | Evidence pack excerpt and `apps/portal/src/content/registry.ts` (line 216): projects inside Beginner, Intermediate, and Advanced groups are listed in strict alphabetical order (`Connect Four`, `Deck Of Cards`, ...; `Amazon Locker`, `Api Gateway`, ...). | Order projects by prerequisites first, then level, then interview frequency per `LEVEL-RUBRIC.md`. |
| P1-LLD-01-F04 | `/lld/` | 6 | P2 | Evidence pack: `previous/next nav: False; navs: ['', 'Breadcrumb']`. | Add previous/next section links (e.g., to Design Patterns and HLD Concepts) so learners can move between sections without the browser back button. |
| P1-LLD-01-F05 | `/lld/ad-click-aggregator/` | 1 | P1 | Evidence pack: 8 `h1 elements` (`['Ad Click Aggregator', 'Ad Click Aggregator', ...]`). `ContentArticlePage.tsx` (line 66) renders `<h1>` and each embedded Markdown file starts with `#`. | Demote Markdown `#` headings inside `MarkdownRenderer` or strip duplicate leading `#` headings so each page has one `<h1>`. |
| P1-LLD-01-F06 | `/lld/ad-click-aggregator/` | 2 | P1 | Evidence pack: `github link texts: Strong answer`. `apps/portal/src/app/lld/[project]/page.tsx` (lines 51-68) omits `strongAnswer` (`STRONG-ANSWER.md`) and does not render `java/` or `python/` source/test files. | Render `STRONG-ANSWER.md` as a section on the page and embed or tab the Java/Python implementations and tests. |
| P1-LLD-01-F07 | `/lld/ad-click-aggregator/` | 5 | P1 | `PrevNext.tsx` (lines 25-26, 39) uses alphabetical `registry.lldProjects` order, placing this advanced project first in the section with no previous link and next pointing to intermediate `amazon-locker`. | Group `PrevNext` by difficulty/prerequisite order so beginner and intermediate projects precede `ad-click-aggregator`. |
| P1-LLD-01-F08 | `/lld/amazon-locker/` | 1 | P1 | Evidence pack: 8 `h1 elements` (`['Amazon Locker', 'Amazon Locker', ...]`). | Ensure only the page title renders as `<h1>` and embedded Markdown headings start at `<h2>`. |
| P1-LLD-01-F09 | `/lld/amazon-locker/` | 2 | P1 | Evidence pack: `github link texts: Deposit pickup lifecycle, Strong answer`. Both `./diagrams/deposit-pickup-lifecycle.mmd` and `STRONG-ANSWER.md` are linked to GitHub; Java/Python code and tests are not on the page. | Inline the `.mmd` diagram as a Mermaid block, render `STRONG-ANSWER.md` on the page, and include code/test tabs. |
| P1-LLD-01-F10 | `/lld/amazon-locker/` | 5 | P1 | `PrevNext.tsx` places `amazon-locker` (intermediate) second alphabetically, right after `ad-click-aggregator` (advanced) and before `api-gateway`. | Order `PrevNext` by prerequisites and level (e.g., after `parking-lot` and State/Strategy patterns, before `api-gateway`). |
| P1-LLD-01-F11 | `/lld/api-gateway-middleware/` | 1 | P1 | Evidence pack: 8 `h1 elements`, and `title tag: Api Gateway Middleware` / `h1: 'Api Gateway Middleware'` has lowercase `Api` from `slugToTitle` (`registry.ts` line 221). | Fix `slugToTitle` acronym casing (`API`) and ensure only one `<h1>` per page. |
| P1-LLD-01-F12 | `/lld/api-gateway-middleware/` | 2 | P1 | Evidence pack: `mermaid code blocks in static HTML: 0` and `github link texts: Filter chain request flow, Strong answer`. `02-lld-projects/api-gateway-middleware/DESIGN.md` (line 48) links to `./diagrams/filter-chain-request-flow.mmd` on GitHub; `STRONG-ANSWER.md` and Java/Python code/tests are also off-page. | Render the `.mmd` diagram inline, render `STRONG-ANSWER.md` on the page, and include Java/Python code and tests. |
| P1-LLD-01-F13 | `/lld/api-gateway-middleware/` | 5 | P1 | `PrevNext.tsx` places `api-gateway-middleware` after `api-gateway` alphabetically, even though the middleware filter chain is a narrower building block of the full gateway. | Place `api-gateway-middleware` before `api-gateway` in the learning order. |
| P1-LLD-01-F14 | `/lld/api-gateway/` | 1 | P1 | Evidence pack: 8 `h1 elements`, and `title tag: Api Gateway` / `h1: 'Api Gateway'` has `Api` instead of `API` (`registry.ts` line 221). | Fix `slugToTitle` acronym casing (`API`) and ensure only one `<h1>` per page. |
| P1-LLD-01-F15 | `/lld/api-gateway/` | 2 | P1 | Evidence pack: `github link texts: Strong answer`. `STRONG-ANSWER.md` is sent to GitHub and Java/Python code and tests are not rendered on the page. | Render `STRONG-ANSWER.md` and the Java/Python code and tests on the page. |
| P1-LLD-01-F16 | `/lld/api-gateway/` | 4 | P1 | Evidence pack: `level badge shown: intermediate`. `registry.ts` omits `api-gateway` from `DIFFICULTY` so it defaults to `intermediate`, but `02-lld-projects/api-gateway/PROBLEM.md` (lines 10-28) requires circuit breakers, deadline propagation, retry eligibility, and thread-safe concurrency. | Add `"api-gateway": "advanced"` to `DIFFICULTY` in `registry.ts`. |
| P1-LLD-01-F17 | `/lld/api-gateway/` | 5 | P1 | `PrevNext.tsx` orders `api-gateway` alphabetically before `api-gateway-middleware` and among intermediate projects. | Move `api-gateway` after `api-gateway-middleware`, `rate-limiter`, and `circuit-breaker` in the advanced tier. |
| P1-LLD-01-F18 | `/lld/atm-system/` | 1 | P1 | Evidence pack: 8 `h1 elements`, and `title tag: Atm System` / `h1: 'Atm System'` has `Atm` instead of `ATM` (`registry.ts` line 221). | Fix `slugToTitle` acronym casing (`ATM`) and ensure only one `<h1>` per page. |
| P1-LLD-01-F19 | `/lld/atm-system/` | 2 | P1 | Evidence pack: `github link texts: Strong answer`. `STRONG-ANSWER.md` is sent to GitHub and Java/Python code and tests are not rendered on the page. | Render `STRONG-ANSWER.md` and the Java/Python code and tests on the page. |
| P1-LLD-01-F20 | `/lld/atm-system/` | 5 | P1 | `PrevNext.tsx` places `atm-system` between `api-gateway-middleware` and `car-rental` purely by alphabetical directory name. | Order `atm-system` within the intermediate tier after beginner state-machine projects such as `vending-machine`. |
| P1-LLD-01-F21 | `/lld/car-rental/` | 1 | P1 | Evidence pack: 8 `h1 elements` (`['Car Rental', 'Car Rental System', ...]`). | Ensure only one `<h1>` element is rendered per page. |
| P1-LLD-01-F22 | `/lld/car-rental/` | 2 | P1 | Evidence pack: `github link texts: Strong answer`. `STRONG-ANSWER.md` is sent to GitHub and Java/Python code and tests are not rendered on the page. | Render `STRONG-ANSWER.md` and the Java/Python code and tests on the page. |
| P1-LLD-01-F23 | `/lld/car-rental/` | 5 | P1 | `PrevNext.tsx` places `car-rental` alphabetically right before `chess-game` (labeled `advanced`). | Group `car-rental` with intermediate reservation/booking projects (e.g., after `parking-lot`, alongside `hotel-reservation`). |
| P1-LLD-01-F24 | `/lld/chess-game/` | 1 | P1 | Evidence pack: 8 `h1 elements` (`['Chess Game', 'Chess Game', ...]`). | Ensure only one `<h1>` element is rendered per page. |
| P1-LLD-01-F25 | `/lld/chess-game/` | 2 | P1 | Evidence pack: `github link texts: Strong answer`. `STRONG-ANSWER.md` is sent to GitHub and Java/Python code and tests are not rendered on the page. | Render `STRONG-ANSWER.md` and the Java/Python code and tests on the page. |
| P1-LLD-01-F26 | `/lld/chess-game/` | 4 | P1 | Evidence pack: `level badge shown: advanced` (`registry.ts` line 65). `02-lld-projects/chess-game/PROBLEM.md` and `DESIGN.md` cover local 8x8 board state, piece polymorphism, move validation, and undo with no scale numbers, concurrency, or distributed failure modes. | Change `"chess-game"` in `DIFFICULTY` (`registry.ts` line 65) from `"advanced"` to `"intermediate"`. |
| P1-LLD-01-F27 | `/lld/chess-game/` | 5 | P1 | `PrevNext.tsx` places `chess-game` alphabetically after `car-rental`. | Order `chess-game` in the intermediate tier after beginner board-game projects (`tic-tac-toe`, `connect-four`). |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/lld/` | beginner | N/A (section index) | Index page spans Beginner, Intermediate, and Advanced projects; `PageHeader.tsx` has no badge (crawler picked up the first card badge). |
| `/lld/ad-click-aggregator/` | advanced | advanced | Covers event-time watermarks, tumbling/sliding windows, exact dedup for billing, sharded state store, and snapshot replay (`02-lld-projects/ad-click-aggregator/PROBLEM.md`, `DESIGN.md`). |
| `/lld/amazon-locker/` | intermediate | intermediate | Combines Locker orchestration, State, Strategy allocation policies, and reserve-confirm lifecycle without distributed or concurrency complexity (`02-lld-projects/amazon-locker/PROBLEM.md`, `DESIGN.md`). |
| `/lld/api-gateway-middleware/` | intermediate | intermediate | Single-node blocking filter pipeline combining Chain of Responsibility, Decorator, and Proxy with short-circuit trade-offs (`02-lld-projects/api-gateway-middleware/PROBLEM.md`, `DESIGN.md`). |
| `/lld/api-gateway/` | intermediate | advanced | Combines 4+ topics including routing, rate limiting, circuit breaker failure modes, deadline propagation/retries, and thread-safe concurrency (`02-lld-projects/api-gateway/PROBLEM.md`). |
| `/lld/atm-system/` | intermediate | intermediate | Standard interview problem combining authentication, denomination dispensing, transaction limits, and hardware abstraction (`02-lld-projects/atm-system/PROBLEM.md`). |
| `/lld/car-rental/` | intermediate | intermediate | Standard interview problem combining vehicle inventory, reservation state machine, pricing strategy, and double-booking guard (`02-lld-projects/car-rental/PROBLEM.md`). |
| `/lld/chess-game/` | advanced | intermediate | Local two-player OOP board game with move validation and undo; lacks scale numbers, concurrency, or production failure modes (`02-lld-projects/chess-game/PROBLEM.md`, `DESIGN.md`). |

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-LLD-01-F01 | CONFIRMED | The supplied crawl pack reports the generic title tag `System Design Prep` for `/lld/`. |
| P1-LLD-01-F02 | CONFIRMED | The pack reports 230 article words and its excerpt shows a catalog of names and level badges, without project descriptions or an evident learning path. The section README is also a catalog list rather than a path with summaries. |
| P1-LLD-01-F03 | CONFIRMED | The crawl excerpt groups the catalog by level and alphabetically within the groups, and the section README lists the projects alphabetically. The rubric says alphabetical order is not a reason for learning order. |
| P1-LLD-01-F04 | NOT REPRODUCIBLE | `/lld/` is the section hub, not a lesson with preceding/following LLD pages; it has a breadcrumb and catalog links. The supplied evidence does not establish that the hub needs previous/next section links to satisfy check 6. |
| P1-LLD-01-F05 | CONFIRMED | The crawl reports eight h1 elements for this page, including repeated `Ad Click Aggregator`; this conflicts with the one-clear-title check. |
| P1-LLD-01-F06 | CONFIRMED | The crawl reports a GitHub link titled `Strong answer`; the article-body count is 556 against 4,668 words listed for the source lesson. I did not independently inspect rendered code tabs. |
| P1-LLD-01-F07 | NOT REPRODUCIBLE | The crawl confirms previous/next navigation exists but does not identify its destinations. Its catalog excerpt places advanced projects after the intermediate group, so the claimed exact previous/next targets are not established by my evidence. |
| P1-LLD-01-F08 | CONFIRMED | The crawl reports eight h1 elements for this page, including repeated `Amazon Locker`. |
| P1-LLD-01-F09 | CONFIRMED | The crawl reports GitHub links titled `Deposit pickup lifecycle` and `Strong answer`; the local design source links the diagram file. It reports 459 article words against 3,570 source words. Code/test rendering was not independently inspected. |
| P1-LLD-01-F10 | NOT REPRODUCIBLE | The crawl confirms previous/next navigation but does not expose its destinations; the catalog excerpt instead shows level-grouped ordering. |
| P1-LLD-01-F11 | CONFIRMED | The crawl reports the title tag and first h1 as `Api Gateway Middleware`, and eight h1 elements. |
| P1-LLD-01-F12 | CONFIRMED | The crawl reports zero Mermaid code blocks in static HTML and GitHub links titled `Filter chain request flow` and `Strong answer`. The source design links to the diagram file. |
| P1-LLD-01-F13 | CONFIRMED | The catalog excerpt lists `Api Gateway` before `Api Gateway Middleware`; the lesson source describes middleware as the narrower filter-chain focus and the gateway as the wider surface. |
| P1-LLD-01-F14 | CONFIRMED | The crawl reports title tag and first h1 `Api Gateway`, with eight h1 elements. |
| P1-LLD-01-F15 | CONFIRMED | The crawl reports a GitHub link titled `Strong answer`; article-body count is 436 against 4,013 source words. Code/test rendering was not independently inspected. |
| P1-LLD-01-F16 | CONFIRMED | The crawl reports an intermediate badge. The problem source combines routing, rate limiting, circuit breaking, retries, deadlines, cancellation, and concurrency; advanced is consistent with the rubric. |
| P1-LLD-01-F17 | NOT REPRODUCIBLE | The catalog excerpt shows API Gateway before Middleware, but the crawl does not expose previous/next destinations or establish its exact sequence relative to Rate Limiter and Circuit Breaker. |
| P1-LLD-01-F18 | CONFIRMED | The crawl reports the title tag and first h1 as `Atm System`, with eight h1 elements. |
| P1-LLD-01-F19 | CONFIRMED | The crawl reports a GitHub link titled `Strong answer`; article-body count is 503 against 4,743 source words. Code/test rendering was not independently inspected. |
| P1-LLD-01-F20 | NOT REPRODUCIBLE | The crawl does not expose previous/next destinations. Its catalog excerpt confirms alphabetical order within the intermediate group, but not the specific navigation implementation or proposed relationship to Vending Machine. |
| P1-LLD-01-F21 | CONFIRMED | The crawl reports eight h1 elements, including both `Car Rental` and `Car Rental System`. |
| P1-LLD-01-F22 | CONFIRMED | The crawl reports a GitHub link titled `Strong answer`; article-body count is 498 against 4,011 source words. Code/test rendering was not independently inspected. |
| P1-LLD-01-F23 | NOT REPRODUCIBLE | The crawl does not expose previous/next destinations. The catalog excerpt places Car Rental before Chess Game because the intermediate group precedes the advanced group, so the stated alphabetical cause is not established. |
| P1-LLD-01-F24 | CONFIRMED | The crawl reports eight h1 elements, including repeated `Chess Game`. |
| P1-LLD-01-F25 | CONFIRMED | The crawl reports a GitHub link titled `Strong answer`; article-body count is 444 against 5,027 source words. Code/test rendering was not independently inspected. |
| P1-LLD-01-F26 | CONFIRMED | The crawl reports an advanced badge. The source is a self-contained board-game LLD exercise; its optimized engine is an advanced versioned extension rather than a prerequisite for the core lesson. Intermediate is a reasonable proposal under the rubric. |
| P1-LLD-01-F27 | NOT REPRODUCIBLE | The crawl does not expose previous/next destinations; its catalog excerpt shows the advanced group after intermediate projects. The proposed placement among beginner board games is not established by the available navigation evidence. |

### Round A missed findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---:|---|---|---|
| P1-LLD-01-B01 | `/lld/ad-click-aggregator/` | 4 | P1 | The page badge is advanced, but the linked local `STRONG-ANSWER.md` labels the same lesson “Intermediate.” The source lesson's scale, event-time windows, watermarks, deduplication, replay, and concurrency support the advanced badge. | Align the strong-answer difficulty label with the page's advanced level. |

### Level-proposal disagreements

No disagreements with Round A's proposed levels. Round B did identify the Ad Click Aggregator metadata mismatch above; the proposed page level remains advanced.

## Not checked

- Client-side rendering of Mermaid diagrams on all pages (static HTML crawl only; `Client-side rendering (Mermaid diagrams, search dialog) is NOT visible in this data`).
- Visual desktop layout, spacing, responsive wrapping, and rendered card styling (no browser screenshot or DOM layout inspection in static HTML evidence).
- Interactive client-side navigation controls: search dialog, `MarkCompleteButton` state, and `On this page` table-of-contents anchor scrolling.
- Full text of `APPROACH.md`, `PITFALLS.md`, and `STRONG-ANSWER.md` for projects where only `PROBLEM.md`, `DESIGN.md`, `CODE-WALKTHROUGH.md`, `RUBRIC.md`, or `FOLLOW-UPS.md` were read in source.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/lld/` | 200 | 1 / 1 | 230 / 230 | matches crawl |
| `/lld/amazon-locker/` | 200 | 8 / 8 | 459 / 459 | matches crawl |
| `/lld/api-gateway/` | 200 | 8 / 8 | 436 / 436 | matches crawl |

P0 rows re-checked: 0.
- none
