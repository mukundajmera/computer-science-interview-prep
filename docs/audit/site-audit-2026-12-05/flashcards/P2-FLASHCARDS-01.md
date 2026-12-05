# P2-FLASHCARDS-01 Findings

- Task ID: P2-FLASHCARDS-01
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-01.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit 4f7fb268). No external links were flagged in this task, so none were fetched. No interactive browser, dark-mode or viewport measurement was used. To check the card parser, I re-ran its three regular expressions from `flashcards.ts` over the deck files in a script; that is not the same as the live render.

## Finding check

Verdict tally: 14 CONFIRMED, 1 CONFIRMED on cause only (F13), 0 NOT SUPPORTED, 0 CANNOT TELL. 15 findings in all. F06 and F07 are confirmed as facts; part of their fix options pull against a repo rule, see the note after the table. Counts from the Phase 1 crawl (`level_badge_count`, `prev_next_links`, `title_tag`) are not re-measured.

| ID | Verdict | Evidence |
|---|---|---|
| P1-FLASHCARDS-01-F01 | CONFIRMED | `apps/portal/src/content/flashcards.ts` sets `difficulty: "intermediate"` in `getAllDecks()` for every deck. `FlashcardCatalog.tsx` renders `DifficultyBadge` per deck from that value. |
| P1-FLASHCARDS-01-F02 | CONFIRMED | `getAllDecks()` uses `fs.readdirSync(FLASHCARDS_DIR)` with no sort call, so order follows file names. The `flashcards/` folder has 28 deck files plus `README.md` and `AGENTS.md`. |
| P1-FLASHCARDS-01-F03 | CONFIRMED | `getFlashcardsCategory` tests `applied-ml` in the first line (returns HLD) before the GenAI test. `database-internals` contains none of the tested substrings and returns the `Coding` default. `networking-and-protocols` also falls through to `Coding`. Replaying the function over the 28 ids gives Coding 12, HLD 6, GenAI 5, LLD 3, Behavioral 2. Ten of the 12 Coding decks are coding-pattern decks. |
| P1-FLASHCARDS-01-F04 | CONFIRMED | `app/flashcards/[deck]/page.tsx` has no `generateMetadata` or `metadata` export. `app/flashcards/page.tsx` has `export const metadata`, and `app/layout.tsx` falls back to `SITE_TITLE`. |
| P1-FLASHCARDS-01-F05 | CONFIRMED | In all four decks every card has exactly two `Back:` lines (card counts 24, 36, 40, 60; `Back:` lines 48, 72, 80, 120). The `backMatch` expression in `flashcards.ts` starts at the first `Back:` and runs to the end of the section, so the second literal `Back:` stays in the back text. |
| P1-FLASHCARDS-01-F06 | CONFIRMED | `backtracking`, `bfs-dfs`, `binary-search`, `database-internals` and `design-patterns` have 0 `Back:` lines in 40, 40, 40, 40 and 100 cards. `flashcards.ts` substitutes the "Question-only flashcard" placeholder. `resources/flashcard-answer-keys/README.md` lists keys for HLD Projects, LLD Projects and Networking and Protocols only, and a search of `apps/portal/src` finds no reference to `flashcard-answer-keys`. |
| P1-FLASHCARDS-01-F07 | CONFIRMED | The sampled phrases exist at the cited lines: `ai-coding-interview.md` line 41 ("Specifically, regarding 'about'"), `ai-coding-interviews.md` line 58 ("operational is crucial"), `applied-ml-system-design.md` lines 12 and 28, `behavioral-interviews.md` lines 26 and 292. Lines containing a filler pattern ("Specifically, regarding", "is crucial", "is essential", "refers to"): 17, 31, 41 and 59 in the four decks. I read the cited lines only, not all 160 backs, so "all 160 cards" is not individually verified. |
| P1-FLASHCARDS-01-F08 | CONFIRMED | `FlashcardCatalog.tsx` card shows title, category, card count, difficulty badge and due count only. `flashcards/README.md` lines 18-19 describe the two AI decks differently, and the catalog does not show either description. |
| P1-FLASHCARDS-01-F09 | CONFIRMED | `app/flashcards/[deck]/page.tsx` and `FlashcardViewer.tsx` contain no `DifficultyBadge`. |
| P1-FLASHCARDS-01-F10 | CONFIRMED | The deck page has only a "Back to Decks" link (`FlashcardViewer.tsx` line 191) and the breadcrumb; no previous or next deck link. |
| P1-FLASHCARDS-01-F11 | CONFIRMED | Replaying the parser over the 9 decks: a `## ` heading ends up inside a card in every deck (3 to 5 cards per deck). A `---` divider ends up inside a card in 6 decks (`ai-coding-interview`, `ai-coding-interviews`, `applied-ml-system-design`, `behavioral-interviews`, `binary-search`, `design-patterns`). A `<p align>` block ends up inside a card only in `design-patterns`. Phase 1 says "all 9 decks" for the dividers and footer HTML; that is slightly wider than what the replay shows. |
| P1-FLASHCARDS-01-F12 | CONFIRMED | `handleNext` (`FlashcardViewer.tsx` line 111) does `prev + 1` with no clamp, and the grading buttons and `ArrowRight` call it. `currentCard` is clamped (line 183, `Math.min(currentIndex, displayedCards.length - 1)`), so the last card stays on screen, but the counter prints `{currentIndex + 1} / {displayedCards.length}` and can read `41 / 40`. |
| P1-FLASHCARDS-01-F13 | CONFIRMED on cause | The front face has `bg-white` and the back face `bg-gray-50` with no `dark:` variant. `MarkdownRenderer` wraps content in `prose prose-slate`. `globals.css` sets `.dark` `--foreground: #f3f4f6`. Rendered contrast was not measured. |
| P1-FLASHCARDS-01-F14 | CONFIRMED | `app/flashcards/page.tsx` subtitle reads "Review core concepts across High-Level Design, Low-Level Design, and GenAI." Deck H1s with emoji: `🤖 AI Coding Interview`, `🤖 AI Coding Interviews`, `🧠 Behavioral Interviews`, `🔎 Binary Search`, `🎨 Design Patterns`; without: Applied ML System Design, Backtracking, BFS / DFS, Database Internals. |
| P1-FLASHCARDS-01-F15 | CONFIRMED | `createRouteManifest` takes registry, resources, quizzes and interview problems, and no flashcard decks. `search-index.ts` and `sitemap.ts` both build from the manifest. `flashcards` appears in the manifest file only as an allowed root segment (line 72). |

Open policy question for F06 and F07. `flashcards/AGENTS.md` line 7 says: "Maintain question-only Markdown decks; do not add answers to primary files." The 5 decks in F06 follow that rule; the 4 decks in F05 and F07 carry answers on every card. Phase 1 F06's first option (add answers to the deck) and the answers kept in F05 and F07 go against AGENTS.md line 7. F06's second option (link or embed answer keys from `resources/flashcard-answer-keys/`, which exists for 3 other decks and is not referenced by the portal) and F07's question-only option do not. Mukund decides whether answers may live on the site. This pass does not decide it.

## New findings

None beyond the Phase 1 list for these 9 decks, apart from the policy conflict above. The category function also tests `id.includes("ai")`, a loose substring match; it classifies the current 28 ids as intended, so it is not a defect today.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-FLASHCARDS-01-F01, F09 | `/flashcards/`, 9 deck pages | P1 | `apps/portal/src/content/flashcards.ts`, `app/flashcards/[deck]/page.tsx` |
| P1-FLASHCARDS-01-F02 | `/flashcards/` | P1 | `flashcards.ts` (`getAllDecks` sort) |
| P1-FLASHCARDS-01-F03 | `/flashcards/` and 2 decks | P2 | `flashcards.ts` (`getFlashcardsCategory`) |
| P1-FLASHCARDS-01-F04 | 9 deck pages | P2 | `app/flashcards/[deck]/page.tsx` |
| P1-FLASHCARDS-01-F05 | 4 decks | P1 | `flashcards.ts`, the 4 deck files |
| P1-FLASHCARDS-01-F06, F07 | 9 decks | P1 | deck files or viewer; partly blocked: the answer-key (F06) and question-only (F07) paths can go ahead, adding answers to decks waits on the policy question above |
| P1-FLASHCARDS-01-F08, F14 | catalog | P2 | `FlashcardCatalog.tsx`, `app/flashcards/page.tsx` |
| P1-FLASHCARDS-01-F10 | 9 deck pages | P1 | `app/flashcards/[deck]/page.tsx` |
| P1-FLASHCARDS-01-F11 | 9 decks | P1 | `flashcards.ts` (parser) |
| P1-FLASHCARDS-01-F12 | 9 deck pages | P1 | `FlashcardViewer.tsx` |
| P1-FLASHCARDS-01-F13 | catalog and 9 decks | P1 | `FlashcardViewer.tsx`, `FlashcardCatalog.tsx` |
| P1-FLASHCARDS-01-F15 | `/flashcards/` | P2 | `apps/portal/src/content/route-manifest.ts` |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/flashcards/` | intermediate (every deck) | mixed, no single badge | mixed | Yes |
| `/flashcards/ai-coding-interview/` | none | intermediate | intermediate | Yes |
| `/flashcards/ai-coding-interviews/` | none | intermediate | intermediate | Yes |
| `/flashcards/applied-ml-system-design/` | none | advanced | advanced | Yes |
| `/flashcards/backtracking/` | none | intermediate | intermediate | Yes |
| `/flashcards/behavioral-interviews/` | none | intermediate | intermediate | Yes |
| `/flashcards/bfs-dfs/` | none | intermediate | intermediate | Yes |
| `/flashcards/binary-search/` | none | intermediate | intermediate | Yes |
| `/flashcards/database-internals/` | none | advanced | advanced | Yes |
| `/flashcards/design-patterns/` | none | intermediate | intermediate | Yes |

The level column for decks reads "none" on the deck pages (F09) and `intermediate` in the catalog (F01).

## Not checked

- Live site rendering (no browser crawl in this pass): badges, titles and link counts come from the Phase 1 crawl, not re-measured.
- Dark-mode contrast for F13, and viewer behaviour (flip, grading, shuffle, export).
- The content of every card back in F07; only the cited lines were read.
- The other 19 deck pages, which belong to P1-FLASHCARDS-02 and P1-FLASHCARDS-03.
