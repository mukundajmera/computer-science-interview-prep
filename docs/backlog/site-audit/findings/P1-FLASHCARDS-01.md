# P1-FLASHCARDS-01

- Task ID: P1-FLASHCARDS-01
- Round A: AGY CLI (Gemini 4 Hydrogen medium)
- Round B: Copilot CLI
- Date: 2026-12-04
- Evidence: orchestrator crawl of the live site on 2026-12-04 (static HTML); client-side rendering not observed.

## Findings

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| P1-FLASHCARDS-01-F01 | `/flashcards/` | 4 | P1 | Evidence pack shows `level badge shown: intermediate` and every deck card labeled `intermediate`; `apps/portal/src/content/flashcards.ts` line 85 hardcodes `difficulty: "intermediate"` for all decks. | Remove the section-level `intermediate` badge and assign per-deck levels from `LEVEL-RUBRIC.md`. |
| P1-FLASHCARDS-01-F02 | `/flashcards/` | 5 | P1 | Evidence pack excerpt lists decks in alphabetical order (`AI Coding Interview`, `AI Coding Interviews`, `Applied ML System Design`, `Backtracking`, `Behavioral Interviews`, `BFS / DFS`, `Binary Search`, `Database Internals`, `Design Patterns`); `apps/portal/src/content/flashcards.ts` line 38 reads `fs.readdirSync` without a curriculum sort. | Sort decks by prerequisite order, then level, then interview frequency. |
| P1-FLASHCARDS-01-F03 | `/flashcards/` | 4 | P2 | Evidence pack excerpt labels `Applied ML System Design` as `HLD` and `Database Internals` as `Coding`; `apps/portal/src/content/flashcards.ts` lines 25-31 match `applied-ml` in the `HLD` branch and fall through to `Coding` for `database-internals`. | Route `applied-ml-system-design` to `GenAI` (or ML) and `database-internals` to `HLD`. |
| P1-FLASHCARDS-01-F04 | `/flashcards/ai-coding-interview/`, `/flashcards/ai-coding-interviews/`, `/flashcards/applied-ml-system-design/`, `/flashcards/backtracking/`, `/flashcards/behavioral-interviews/`, `/flashcards/bfs-dfs/`, `/flashcards/binary-search/`, `/flashcards/database-internals/`, `/flashcards/design-patterns/` | 1 | P2 | Evidence pack shows `title tag: System Design Prep` on all 9 deck pages; `apps/portal/src/app/flashcards/[deck]/page.tsx` has no `generateMetadata`. | Export `generateMetadata` in `apps/portal/src/app/flashcards/[deck]/page.tsx` with each deck title. |
| P1-FLASHCARDS-01-F05 | `/flashcards/ai-coding-interview/`, `/flashcards/ai-coding-interviews/`, `/flashcards/applied-ml-system-design/`, `/flashcards/behavioral-interviews/` | 1 | P1 | Each card in `flashcards/ai-coding-interview.md`, `flashcards/ai-coding-interviews.md`, `flashcards/applied-ml-system-design.md`, and `flashcards/behavioral-interviews.md` has two `Back:` lines; `apps/portal/src/content/flashcards.ts` line 57 captures from the first `Back:` to end of section, leaving the literal `Back:` prefix in rendered card backs. | Consolidate each card to one `Back:` field or strip repeated `Back:` markers in the parser. |
| P1-FLASHCARDS-01-F06 | `/flashcards/backtracking/`, `/flashcards/bfs-dfs/`, `/flashcards/binary-search/`, `/flashcards/database-internals/`, `/flashcards/design-patterns/` | 2 | P1 | `flashcards/backtracking.md` (40 cards), `flashcards/bfs-dfs.md` (40 cards), `flashcards/binary-search.md` (40 cards), `flashcards/database-internals.md` (40 cards), and `flashcards/design-patterns.md` (100 cards) have 0 `Back:` answers; `apps/portal/src/content/flashcards.ts` line 66 injects a placeholder telling readers to check source material elsewhere. All 260 cards lack answers on the site. | Add concise interview-ready answers to all 260 cards in these 5 decks. |
| P1-FLASHCARDS-01-F07 | `/flashcards/ai-coding-interview/`, `/flashcards/ai-coding-interviews/`, `/flashcards/applied-ml-system-design/`, `/flashcards/behavioral-interviews/` | 2, 7 | P1 | Card backs in `flashcards/ai-coding-interview.md` (24 cards), `flashcards/ai-coding-interviews.md` (36 cards), `flashcards/applied-ml-system-design.md` (40 cards), and `flashcards/behavioral-interviews.md` (60 cards) use auto-generated filler templates that splice single words from the question (for example `Specifically, regarding 'about'` in `ai-coding-interview.md` Card 4, `operational is crucial` in `ai-coding-interviews.md` Card 7, `minimum is essential` in `applied-ml-system-design.md` Card 1, and `regarding 'answer'` in `behavioral-interviews.md` Card 3). | Replace all 160 templated card backs with specific, accurate answers. |
| P1-FLASHCARDS-01-F08 | `/flashcards/ai-coding-interview/`, `/flashcards/ai-coding-interviews/` | 7 | P2 | `/flashcards/` excerpt and `flashcards/README.md` lines 18-19 list two nearly identical deck names (`AI Coding Interview`, 24 cards, and `AI Coding Interviews`, 36 cards) in the same `GenAI` category. | Merge the two decks or rename them to clearly separate their scope. |
| P1-FLASHCARDS-01-F09 | `/flashcards/ai-coding-interview/`, `/flashcards/ai-coding-interviews/`, `/flashcards/applied-ml-system-design/`, `/flashcards/backtracking/`, `/flashcards/behavioral-interviews/`, `/flashcards/bfs-dfs/`, `/flashcards/binary-search/`, `/flashcards/database-internals/`, `/flashcards/design-patterns/` | 4 | P1 | Evidence pack shows `level badge shown: none` on all 9 deck pages; `apps/portal/src/app/flashcards/[deck]/page.tsx` does not render `DifficultyBadge`. | Render `DifficultyBadge` with each deck's rubric-assigned level in `apps/portal/src/app/flashcards/[deck]/page.tsx`. |
| P1-FLASHCARDS-01-F10 | `/flashcards/ai-coding-interview/`, `/flashcards/ai-coding-interviews/`, `/flashcards/applied-ml-system-design/`, `/flashcards/backtracking/`, `/flashcards/behavioral-interviews/`, `/flashcards/bfs-dfs/`, `/flashcards/binary-search/`, `/flashcards/database-internals/`, `/flashcards/design-patterns/` | 6 | P1 | Evidence pack shows `previous/next nav: False` on all 9 deck pages; `apps/portal/src/app/flashcards/[deck]/page.tsx` and `FlashcardViewer.tsx` only link back to `/flashcards` and provide no previous/next deck links. | Add previous-deck and next-deck links ordered by the curriculum sequence. |

## Level proposals

| Page | Level now | Proposed level | Reason |
|---|---|---|---|
| `/flashcards/` | intermediate | mixed (no single badge) | Catalog holds decks from beginner to advanced; `LEVEL-RUBRIC.md` states levels belong to units, not sections. |
| `/flashcards/ai-coding-interview/` | none | intermediate | Assumes basic coding and LLM-workflow familiarity; focuses on prompt constraints, ownership boundaries, and verification trade-offs. |
| `/flashcards/ai-coding-interviews/` | none | intermediate | Combines coding basics with interview-format strategy, codebase orientation, and verification discipline. |
| `/flashcards/applied-ml-system-design/` | none | advanced | Assumes ML fundamentals plus production system design (offline/online leakage, drift, shadow/canary deployment, failure costs). |
| `/flashcards/backtracking/` | none | intermediate | Requires recursion and basic data structures; covers standard interview problems, pruning trade-offs, and trie integration. |
| `/flashcards/behavioral-interviews/` | none | beginner | Requires no technical or site prerequisites; teaches foundational STAR/CARL structure and story selection. |
| `/flashcards/bfs-dfs/` | none | intermediate | Requires tree/graph/queue/stack basics; covers standard traversal patterns, cycle detection, and bidirectional BFS. |
| `/flashcards/binary-search/` | none | intermediate | Covers rotated arrays, answer-space search, and median partition search in addition to basic bounds; higher level applies per rubric. |
| `/flashcards/database-internals/` | none | advanced | Assumes data-structure and OS/disk basics; covers WAL recovery, B+Trees vs LSM-Trees, compaction, 2PL, and MVCC. |
| `/flashcards/design-patterns/` | none | intermediate | Assumes OOP basics; compares GoF pattern trade-offs, participants, and concurrency details such as double-checked locking. |

## Round B

| Round A ID | Verdict | Note |
|---|---|---|
| P1-FLASHCARDS-01-F01 | CONFIRMED | Every catalog deck is labeled intermediate; the portal source hard-codes that difficulty for every deck. It is not a single section badge, but the per-deck labels still fail to distinguish levels. |
| P1-FLASHCARDS-01-F02 | CONFIRMED | The displayed catalog order is alphabetical rather than prerequisite- or level-based. |
| P1-FLASHCARDS-01-F03 | NOT REPRODUCIBLE | The category mappings are not level labels, and category correctness is outside checks 1–7. The applied-ML HLD category is reasonable. |
| P1-FLASHCARDS-01-F04 | NOT REPRODUCIBLE | The evidence reports one clear, correctly named H1 per detail page. The generic document title tag is metadata, not an unclear visible page title under check 1. |
| P1-FLASHCARDS-01-F05 | CONFIRMED | The four named Markdown sources have two `Back:` blocks per card; the portal parser captures through the end of the card, leaving the later `Back:` marker in the displayed answer. |
| P1-FLASHCARDS-01-F06 | NOT REPRODUCIBLE | The decks are intentionally question-only: `flashcards/AGENTS.md` and `flashcards/README.md` say learners answer the front themselves, with companion answers optional and separate. The cards are not thereby cut off or half-missing. |
| P1-FLASHCARDS-01-F07 | CONFIRMED | The four named decks contain repeated templated answers, including the cited word-spliced filler; these are presented as backs by the viewer. |
| P1-FLASHCARDS-01-F08 | NOT REPRODUCIBLE | The titles are similar, but the source descriptions and prompts separate AI-assisted build ownership from AI-enabled interview-format strategy. Name similarity alone does not establish a tone failure. |
| P1-FLASHCARDS-01-F09 | CONFIRMED | All nine detail pages have no visible level badge in the supplied evidence; the detail page source renders no difficulty badge. |
| P1-FLASHCARDS-01-F10 | CONFIRMED | The viewer has Prev/Next controls for cards and a Back to Decks link, but no links to the previous or next deck page. |

| ID | Page | Check (1-7) | Severity | Evidence | Recommended fix |
|---|---|---|---|---|---|
| — | — | — | — | No additional Round A misses were substantiated; Round B's independent findings are covered by F01, F02, F07, and F09. | — |

**Level-proposal disagreement**

| Page | Round A proposal | Round B proposal | Note |
|---|---|---|---|
| `/flashcards/` | mixed (no single badge) | beginner | Round B treated the catalog as a low-prerequisite orientation page. On reconsideration, the rubric assigns levels to units, not sections; the catalog should have no single level badge, consistent with Round A. |

## Not checked

- Client-side rendering and interactive behavior on `/flashcards/` (search box, category filter tabs, local-storage progress bars, and `due today` counts) and on the 9 deck pages (card flip animation, SM-2 grading buttons, shuffle toggle, Anki TSV export, and desktop layout): not observed because the evidence pack only contains static HTML.
- Cards 2 through N in static HTML on the 9 deck pages: only Card 1's front question is present in static HTML (`article words` 18-25); remaining cards were verified from the Markdown source files in `flashcards/` instead of the live rendered DOM.

## Round C

Orchestrator (Claude) re-check on 2026-12-05: live re-fetch of sampled pages compared with the crawl used by rounds A and B.

| Page | Status now | h1 count now / crawl | Words now / crawl | Result |
|---|---|---|---|---|
| `/flashcards/` | 200 | 1 / 1 | 210 / 210 | matches crawl |
| `/flashcards/applied-ml-system-design/` | 200 | 1 / 1 | 22 / 22 | matches crawl |
| `/flashcards/bfs-dfs/` | 200 | 1 / 1 | 22 / 22 | matches crawl |

P0 rows re-checked: 0.
- none
