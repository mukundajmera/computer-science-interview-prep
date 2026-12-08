# P1-FLASHCARDS-03 Findings

- Task ID: P1-FLASHCARDS-03
- Round A: AGY CLI (Gemini 4 Hydrogen High)
- Round B: Pending (Copilot CLI)
- Date: 2026-12-09
- Evidence: Live portal (`https://mukundajmera.github.io/computer-science-interview-prep/flashcards/` and all 9 target deck pages) inspected in headless Chromium at desktop width (`1440x900`) on 2026-12-09, including DOM layout/overlap checks, full card-by-card traversal across all 456 rendered cards, interactive flip/grade/shuffle/SiblingNav checks, HTTP status checks across all 30 unique links (`200` on all), and source comparison against `flashcards/*.md` and `resources/flashcard-answer-keys/`.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-FLASHCARDS-03-F01 | `/flashcards/infra-technologies/` | 1 Renders | P1 | Every card in `flashcards/infra-technologies.md` (56 of 56) contains two `Back:` lines; `apps/portal/src/content/flashcards.ts` captures from the first `Back:` to the end of the card section, rendering a literal `Back:` prefix inside the displayed Answer body on all 56 live cards (and causing internal vertical scrolling on 5 card backs). | Consolidate each card in `flashcards/infra-technologies.md` to a single `Back:` block (or strip repeated `Back:` markers in `apps/portal/src/content/flashcards.ts`). |
| P1-FLASHCARDS-03-F02 | `/flashcards/infra-technologies/` | 2 Complete | P1 | All 56 cards lack real, question-specific answers: every card back on the live page renders recycled generic paragraphs and word-spliced boilerplate instead of concrete DynamoDB, PostgreSQL, Flink, ZooKeeper, TSDB, and vector-DB explanations (56 of 56 real answers missing). | Replace all 56 boilerplate card backs in `flashcards/infra-technologies.md` with accurate, concise technical answers. |
| P1-FLASHCARDS-03-F03 | `/flashcards/infra-technologies/` | 7 Tone | P1 | All 56 card backs use auto-generated filler templates that splice single words from the question ungrammatically (for example, `typically optimizing for first or consistency` in Card 1, `typically optimizing for concise or consistency` in Card 13, `Specifically, regarding 'hyperloglog'` in Card 38, and `Specifically, regarding 'which'` in Card 43). | Rewrite all 56 card backs in serious, concise technical prose free of templated word-splicing. |
| P1-FLASHCARDS-03-F04 | `/flashcards/infra-technologies/` | 5 Order | P1 | Sits at position 17 of 28 (`PREVIOUS: HLD Concepts`, `NEXT: Distributed Systems Core`) before `distributed-systems-core` (#18), `distributed-storage-consensus` (#19), and `genai-rag-and-vectors` (#22), even though Cards 1-32 assume consistency/replication/leader-election concepts and Cards 45-56 assume vector retrieval/RAG. | Move `infra-technologies` after `hld-concepts`, `database-internals`, and `distributed-systems-core` (directly before `hld-projects`), and align its Vector DB cards with the GenAI retrieval sequence. |
| P1-FLASHCARDS-03-F05 | `/flashcards/salary-negotiation/` | 1 Renders | P1 | Every card in `flashcards/salary-negotiation.md` (60 of 60) contains two `Back:` lines, rendering a literal `Back:` prefix inside the Answer panel on all 60 live cards (and causing internal vertical scrolling on 11 card backs). | Consolidate each card in `flashcards/salary-negotiation.md` to a single `Back:` block (or strip repeated `Back:` markers in `apps/portal/src/content/flashcards.ts`). |
| P1-FLASHCARDS-03-F06 | `/flashcards/salary-negotiation/` | 2 Complete | P1 | All 60 cards lack real, question-specific answers: every live card back displays generic total-comp/stakeholder boilerplate rather than answering the prompt (60 of 60 real answers missing). | Replace all 60 boilerplate card backs in `flashcards/salary-negotiation.md` with concrete, question-specific negotiation guidance. |
| P1-FLASHCARDS-03-F07 | `/flashcards/salary-negotiation/` | 7 Tone | P1 | All 60 card backs use auto-generated filler templates that splice single question words ungrammatically (for example, `Core is a critical component...` in Card 1, `Safest is a critical component...` in Card 5, `Fastest is a critical component...` in Card 41, `Minimum is a critical component...` in Card 59, and `Specifically, regarding 'final"'` with a stray quote in Card 36). | Rewrite all 60 card backs in crisp, practical interview-prep prose without templated filler. |
| P1-FLASHCARDS-03-F08 | `/flashcards/salary-negotiation/` | 5 Order | P2 | Sits at position 28 of 28 (`PREVIOUS: Behavioral Interviews`, no `NEXT`) at the very end of the catalog after `advanced` GenAI decks, despite requiring no technical prerequisites (`beginner` per rubric). While offer negotiation naturally follows `behavioral-interviews`, placing a beginner deck at the end without level grouping or track labels breaks a strict beginner-to-advanced progression. | Group or tag `behavioral-interviews` and `salary-negotiation` as a distinct Career/Behavioral track (or place beginner decks earlier with clear track filtering). |
| P1-FLASHCARDS-03-F09 | `/flashcards/lld-projects/`, `/flashcards/networking-and-protocols/` | 2 Complete | P1 | All 40 cards on `/flashcards/lld-projects/` and all 40 cards on `/flashcards/networking-and-protocols/` (80 of 80 cards) render only the fallback text `(Question-only flashcard. Answer verbally and check your understanding against the source material.)`, even though 40 companion answers for each deck already exist in `resources/flashcard-answer-keys/lld-projects/` and `resources/flashcard-answer-keys/networking-and-protocols/` and are neither rendered nor linked. | Load or merge the companion answer keys from `resources/flashcard-answer-keys/lld-projects/` and `resources/flashcard-answer-keys/networking-and-protocols/` into the portal deck backs so all 80 answers appear on-page. |
| P1-FLASHCARDS-03-F10 | `/flashcards/lld-concepts/`, `/flashcards/sliding-window/`, `/flashcards/trie/`, `/flashcards/two-pointers/`, `/flashcards/union-find/` | 2 Complete | P1 | All 260 cards across these 5 decks (`lld-concepts` 100, `sliding-window` 40, `trie` 40, `two-pointers` 40, `union-find` 40) have 0 `Back:` answers in `flashcards/*.md` and no companion files in `resources/flashcard-answer-keys/`; every live card back displays the placeholder telling learners to check external source material (260 of 260 answers missing). | Add concise, interview-ready answers for all 260 cards (either in the deck source or integrated answer keys rendered by `apps/portal/src/content/flashcards.ts`). |
| P1-FLASHCARDS-03-F11 | `/flashcards/lld-concepts/`, `/flashcards/lld-projects/`, `/flashcards/networking-and-protocols/`, `/flashcards/sliding-window/`, `/flashcards/trie/`, `/flashcards/two-pointers/`, `/flashcards/union-find/` | 7 Tone | P2 | Although all 340 question fronts are serious and interview-appropriate, flipping any card in the live viewer reveals an empty/placeholder back (`(Question-only flashcard. Answer verbally and check your understanding against the source material.)`), leaving the answer half of the flip card effectively blank. | Populate real card backs or provide an explicit revealable model-answer summary on each flipped card. |
| P1-FLASHCARDS-03-F12 | `/flashcards/networking-and-protocols/` | 5 Order | P1 | Sits at position 14 of 28 (`PREVIOUS: 🏗️ LLD Projects`, `NEXT: Database Internals`) before `hld-concepts` (#16), placing an advanced protocol deep dive (HTTP/2, QUIC/HTTP/3, 0-RTT replay risk, gRPC, SSE vs WebSockets) ahead of foundational HLD concepts (client-server, APIs, scaling). | Move `networking-and-protocols` after `hld-concepts` (and before `hld-projects`). |
| P1-FLASHCARDS-03-F13 | `/flashcards/infra-technologies/`, `/flashcards/lld-concepts/`, `/flashcards/lld-projects/`, `/flashcards/networking-and-protocols/`, `/flashcards/salary-negotiation/`, `/flashcards/sliding-window/`, `/flashcards/trie/`, `/flashcards/two-pointers/`, `/flashcards/union-find/` | 4 Level | P1 | None of the 9 live deck detail pages display a difficulty badge (`apps/portal/src/app/flashcards/[deck]/page.tsx` does not render `DifficultyBadge`), while `/flashcards/` hardcodes `intermediate` for every deck in `apps/portal/src/content/flashcards.ts` line 87—mislabeling `beginner` (`salary-negotiation`) and `advanced` (`infra-technologies`, `networking-and-protocols`) decks. | Assign per-deck difficulty using `LEVEL-RUBRIC.md` metadata and render `DifficultyBadge` on both `/flashcards/` and `/flashcards/[deck]/`. |
| P1-FLASHCARDS-03-F14 | `/flashcards/lld-concepts/`, `/flashcards/lld-projects/`, `/flashcards/salary-negotiation/`, `/flashcards/sliding-window/`, `/flashcards/two-pointers/`, `/flashcards/infra-technologies/`, `/flashcards/union-find/` | 1 Renders | P2 | Cosmetic heading/breadcrumb inconsistency: 5 deck `<h1>` titles include leading emojis (`🏗️ LLD Concepts`, `🏗️ LLD Projects`, `💬 Salary Negotiation`, `🪟 Sliding Window`, `🔁 Two Pointers`) while 4 (`Infrastructure Technologies`, `Networking and Protocols`, `Trie`, `Union-Find`) do not; breadcrumbs also shorten `Infrastructure Technologies` to `Infra Technologies` and drop the hyphen in `Union Find`. | Standardize deck titles and breadcrumb labels across all 28 flashcard decks (either consistent plain text or consistent iconography, and preserve exact hyphenation/naming in breadcrumbs). |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/flashcards/infra-technologies/` | none (catalog: intermediate) | advanced | Assumes 3+ site areas (databases, replication/sharding, consensus, streaming, vector retrieval) and focuses on production failure modes, consistency/isolation trade-offs, and 10x scaling limits. |
| `/flashcards/lld-concepts/` | none (catalog: intermediate) | intermediate | Combines OOP/SOLID/UML with concurrency/thread-safety (locks, semaphores, permit leaks) and Connect Four / Amazon Locker drills; higher of beginner/intermediate applies per `LEVEL-RUBRIC.md`. |
| `/flashcards/lld-projects/` | none (catalog: intermediate) | intermediate | Requires OOP, SOLID, and GoF design-pattern prerequisites and applies them to standard LLD interview systems (Parking Lot, Vending Machine, LRU Cache, Rate Limiter, Amazon Locker). |
| `/flashcards/networking-and-protocols/` | none (catalog: intermediate) | advanced | Assumes HTTP, TCP/UDP, TLS, and microservices prerequisites and tests deep-dive failure/security modes (L4 vs L7 HoL blocking, 0-RTT replay risk, UDP congestion control, middlebox encryption); higher of intermediate/advanced applies per rubric. |
| `/flashcards/salary-negotiation/` | none (catalog: intermediate) | beginner | Requires no technical or site prerequisites; teaches offer-stage total-comp terms, recruiter routing, and negotiation basics without concurrency or distributed-systems knowledge. |
| `/flashcards/sliding-window/` | none (catalog: intermediate) | intermediate | Assumes arrays, hashing, and deque/Big-O prerequisites; covers fixed/variable invariants, `atMost(K)` counting, monotonic deque windows, and rate-limiter transfer. |
| `/flashcards/trie/` | none (catalog: intermediate) | intermediate | Assumes tree, recursion, and hashing prerequisites; covers wildcard branching, trie + backtracking (`Word Search II`), memory trade-offs, and autocomplete system-design transfer. |
| `/flashcards/two-pointers/` | none (catalog: intermediate) | intermediate | Assumes array/sorting and complexity prerequisites; covers invariant proofs, 3-Sum/Triangle/Dutch-National-Flag/Rain-Water variants, and sort-vs-hash trade-offs. |
| `/flashcards/union-find/` | none (catalog: intermediate) | intermediate | Assumes graph/tree and recursion prerequisites; covers path compression, union by rank/size, amortized complexity, cycle/merge patterns, rollback DSU, and identity-merge transfer. |

## Round B

Pending Round B verification by Copilot CLI.

| Round A ID | Verdict | Note |
|---|---|---|
| P1-FLASHCARDS-03-F01 | PENDING | |
| P1-FLASHCARDS-03-F02 | PENDING | |
| P1-FLASHCARDS-03-F03 | PENDING | |
| P1-FLASHCARDS-03-F04 | PENDING | |
| P1-FLASHCARDS-03-F05 | PENDING | |
| P1-FLASHCARDS-03-F06 | PENDING | |
| P1-FLASHCARDS-03-F07 | PENDING | |
| P1-FLASHCARDS-03-F08 | PENDING | |
| P1-FLASHCARDS-03-F09 | PENDING | |
| P1-FLASHCARDS-03-F10 | PENDING | |
| P1-FLASHCARDS-03-F11 | PENDING | |
| P1-FLASHCARDS-03-F12 | PENDING | |
| P1-FLASHCARDS-03-F13 | PENDING | |
| P1-FLASHCARDS-03-F14 | PENDING | |

### Findings missed by Round A

Pending Round B.

### Level-proposal disagreements

Pending Round B.

## Not checked

- Mobile and tablet responsive viewports (only desktop `1440x900` was inspected).
- `Export Anki TSV` file download output, `Review due` filter empty state, and `localStorage` persistence across full page reloads (only card flipping, `Good` grading, `due today` counter decrement, `Shuffle` toggle, `Next` traversal across all cards, and `SiblingNav` link clicks were exercised live).
- Individual content quality of the 80 companion answer-key cards in `resources/flashcard-answer-keys/lld-projects/` and `resources/flashcard-answer-keys/networking-and-protocols/` beyond confirming their existence and 40-card counts in the repo.
