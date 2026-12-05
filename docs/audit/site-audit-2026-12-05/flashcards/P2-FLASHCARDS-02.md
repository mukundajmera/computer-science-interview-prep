# P2-FLASHCARDS-02 Findings

- Task ID: P2-FLASHCARDS-02
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-02.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit a3b05eaa). No external links were flagged in this task, so none were fetched. No interactive browser, dark-mode or viewport measurement was used. To check the card parser I re-ran its regular expressions from `apps/portal/src/content/flashcards.ts` over the 10 deck files in a script; that is not the same as the live render.

## Finding check

Verdict tally: 12 CONFIRMED, 0 NOT SUPPORTED, 0 CANNOT TELL. 12 findings in all. Two counts in F06 could not be reproduced exactly; see that row. Counts from the Phase 1 crawl (`title_tag`, `words_in_main`, `link_counts`, `level_badge_count`, `prev_next_links`) are not re-measured.

| ID | Verdict | Evidence |
|---|---|---|
| P1-FLASHCARDS-02-F01 | CONFIRMED | `app/flashcards/[deck]/page.tsx` exports no `generateMetadata` or `metadata`; `app/layout.tsx` sets `title: SITE_TITLE`. |
| P1-FLASHCARDS-02-F02 | CONFIRMED | Replaying the parser, a `## ` heading lands in the front of these cards, matching Phase 1 exactly: `distributed-storage-consensus` 15, 30; `distributed-systems-core` 12, 24, 36, 48; `dynamic-programming` 10, 20, 30; `genai-inference-serving` 5, 15, 23, 30; `greedy` 10, 20, 30; `heap-priority-queue` 10, 20, 30; `hld-concepts` 18 cards (8, 16, 24, 32, 40, 48, 56, 62, 68, 74, 80, 84, 88, 92, 117, 129, 141, 147); `hld-projects` 8, 16, 24, 32. `genai-rag-and-vectors` has none. |
| P1-FLASHCARDS-02-F03 | CONFIRMED | `genai-system-design.md` has 60 cards and every card has exactly two `Back:` lines (120 in all). The replay puts a `## ` heading into the back of cards 12, 24, 34, 44 and 52. |
| P1-FLASHCARDS-02-F04 | CONFIRMED | `hld-projects` has 40 cards and none has a `Back:`, so the "Question-only flashcard" placeholder shows on all 40. `resources/flashcard-answer-keys/hld-projects/cards-001-020.md` and `cards-021-040.md` hold 20 cards each with Answer, Explanation and Boundary/Misconception fields. A search of `apps/portal/src` finds no reference to `flashcard-answer-keys`. |
| P1-FLASHCARDS-02-F05 | CONFIRMED | The 8 decks named in F05 have no `Back:` lines (`distributed-storage-consensus` 40 cards, `distributed-systems-core` 60, `dynamic-programming` 40, `genai-inference-serving` 40, `genai-rag-and-vectors` 40, `greedy` 40, `heap-priority-queue` 40, `hld-concepts` 150). `resources/flashcard-answer-keys/` has folders only for `hld-projects`, `lld-projects` and `networking-and-protocols`. The text before `### Card 1` is dropped by the parser: `genai-inference-serving.md` has a "Source alignment" list of 3 links and `genai-rag-and-vectors.md` one of 7. |
| P1-FLASHCARDS-02-F06 | CONFIRMED | `genai-system-design.md` has 120 `Back:` lines, of which 53 are distinct strings, and 48 of 60 cards contain a filler pattern ("Specifically, regarding '...", "In GenAI architecture, X is responsible", "is crucial", "is essential"). The cited lines match: line 99 "In GenAI architecture, minimum is responsible...", line 126 "Specifically, regarding 'should'...", line 293 "In GenAI architecture, react is responsible...", line 457 "Specifically, regarding 'appear'...". Card 15 (secrets in system prompts) and Card 60 (five GenAI HLD sections) get generic text that does not answer the question. Phase 1's "12 stock paragraphs" and "46 of 60 cards" were not reproduced; my pattern gives 48 and the paragraph count was not worked out. The "Source alignment" list at lines 5-13 has 8 links and is dropped by the parser. |
| P1-FLASHCARDS-02-F07 | CONFIRMED | `app/flashcards/[deck]/page.tsx` has no `DifficultyBadge`; `ContentArticlePage.tsx` line 67 and `FlashcardCatalog.tsx` render it. |
| P1-FLASHCARDS-02-F08 | CONFIRMED | `flashcards.ts` hardcodes `difficulty: "intermediate"` for every deck. Which decks deserve `advanced` is a rubric judgement; see the level table. |
| P1-FLASHCARDS-02-F09 | CONFIRMED | `getAllDecks()` uses `readdirSync` with no sort. Counting the 28 decks by file name, the positions Phase 1 cites hold: `distributed-storage-consensus` 10, `distributed-systems-core` 11, `dynamic-programming` 12, `genai-inference-serving` 13, `greedy` 16, `heap-priority-queue` 17, `hld-concepts` 18, `hld-projects` 19, `networking-and-protocols` 23. |
| P1-FLASHCARDS-02-F10 | CONFIRMED | The deck page renders no previous or next link. `PrevNext.tsx` builds its lists from `buildRegistry()` sections (theory, patterns, lld, hld, genai, coding, case studies) and has no flashcard list. |
| P1-FLASHCARDS-02-F11 | CONFIRMED | The 9 decks without `Back:` lines are the 9 named; each card shows the same fallback string. |
| P1-FLASHCARDS-02-F12 | CONFIRMED | Same evidence as F06: 48 of 60 cards with filler patterns on my count, against Phase 1's 46. |

Open policy question for F04, F05, F06, F11 and F12. `flashcards/AGENTS.md` line 7 says: "Maintain question-only Markdown decks; do not add answers to primary files." Nine of the ten decks here follow it; `genai-system-design.md` carries answers on every card and does not. Fixes that put answers inside `flashcards/*.md` go against line 7. Fixes that keep decks question-only and load answers from `resources/flashcard-answer-keys/` (F04, F05) do not, and neither does making `genai-system-design` question-only (F06, F12). Mukund decides whether answers may live on the site; the same question is open in P2-FLASHCARDS-01.

## New findings

None beyond the Phase 1 list for these 10 decks.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-FLASHCARDS-02-F01 | 10 deck pages | P2 | `app/flashcards/[deck]/page.tsx` |
| P1-FLASHCARDS-02-F02, F03 | 8 and 1 decks | P1 | `apps/portal/src/content/flashcards.ts` (parser); `genai-system-design.md` for the double `Back:` |
| P1-FLASHCARDS-02-F04, F05 | 9 decks | P1 | `flashcards.ts`, `resources/flashcard-answer-keys/`; partly blocked: the answer-key path can go ahead, adding answers to deck files waits on the policy question |
| P1-FLASHCARDS-02-F06, F12 | `/flashcards/genai-system-design/` | P1 | `flashcards/genai-system-design.md`; partly blocked: question-only or answer keys can go ahead, rewriting answers in place waits on the policy question |
| P1-FLASHCARDS-02-F07 | 10 deck pages | P1 | `app/flashcards/[deck]/page.tsx` |
| P1-FLASHCARDS-02-F08 | 7 decks | P1 | `flashcards.ts` (per-deck level) |
| P1-FLASHCARDS-02-F09 | catalog | P1 | `flashcards.ts` (sort) |
| P1-FLASHCARDS-02-F10 | 10 deck pages | P1 | `app/flashcards/[deck]/page.tsx` |
| P1-FLASHCARDS-02-F11 | 9 decks | P1 | same as F04, F05 |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/flashcards/distributed-storage-consensus/` | none (catalog: intermediate) | advanced | advanced (cards name Raft `nextIndex` and FLP) | Yes |
| `/flashcards/distributed-systems-core/` | none (catalog: intermediate) | advanced | advanced (TrueTime and related cards present) | Yes |
| `/flashcards/dynamic-programming/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/genai-inference-serving/` | none (catalog: intermediate) | advanced | advanced (PagedAttention cards present) | Yes |
| `/flashcards/genai-rag-and-vectors/` | none (catalog: intermediate) | advanced | advanced (`efSearch` card present) | Yes |
| `/flashcards/genai-system-design/` | none (catalog: intermediate) | advanced | advanced | Yes |
| `/flashcards/greedy/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/heap-priority-queue/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/hld-concepts/` | none (catalog: intermediate) | advanced | advanced (fencing and Staff-level cards present) | Yes |
| `/flashcards/hld-projects/` | none (catalog: intermediate) | advanced | advanced (CRDT and other end-to-end system cards present) | Yes |

The Phase 2 level column rests on keyword checks that the cited topics appear in the deck files, plus Phase 1's reading. Phase 2 did not re-read every card.

## Not checked

- Live site rendering (no browser crawl in this pass): badges, titles, word counts and link counts come from the Phase 1 crawl, not re-measured.
- Every card back in `genai-system-design.md`; the filler counts come from pattern matching, and Phase 1's figures of 12 stock paragraphs and 46 cards were not reproduced.
- Content of the answer-key files beyond their structure and card counts.
- Viewer behaviour (flip, grading, shuffle, export) and dark mode.
