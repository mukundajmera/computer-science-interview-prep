# P2-FLASHCARDS-03 Findings

- Task ID: P2-FLASHCARDS-03
- Round: Phase 2 (Instinct AI)
- Date: 2026-12-06
- Phase 1 report: `docs/audit/site-audit-2026-12-05/flashcards/P1-FLASHCARDS-03.md`
- Live site reachable: not checked. Phase 2 is a repo-only pass; all evidence below is from `main` source (commit 028031ba). No external links were flagged in this task, so none were fetched. No interactive browser, dark-mode or viewport measurement was used. To check the card parser I re-ran its regular expressions from `apps/portal/src/content/flashcards.ts` over the 9 deck files in a script; that is not the same as the live render.

## Finding check

Verdict tally: 12 CONFIRMED, 1 CONFIRMED on cause only (F04), 0 NOT SUPPORTED, 0 CANNOT TELL. 13 findings in all. F10 is confirmed with a corrected source citation. Counts from the Phase 1 crawl (`title_tag`, `words_in_main`, `level_badge_count`, `prev_next_links`) are not re-measured.

| ID | Verdict | Evidence |
|---|---|---|
| P1-FLASHCARDS-03-F01 | CONFIRMED | `app/flashcards/[deck]/page.tsx` exports no `generateMetadata` or `metadata`; `app/layout.tsx` sets `title: SITE_TITLE`. |
| P1-FLASHCARDS-03-F02 | CONFIRMED | `infra-technologies.md` has 56 cards and `salary-negotiation.md` 60, and every card in both has exactly two `Back:` lines. The `backMatch` expression starts at the first `Back:` and runs to the end of the section, so the second literal `Back:` stays in the answer text. |
| P1-FLASHCARDS-03-F03 | CONFIRMED | Replaying the parser, a `## ` heading, `---` divider or `<p align>` block lands in these cards, matching Phase 1 exactly. Front: `lld-concepts` 15, 35, 45, 55, 70, 80, 92, 100; `lld-projects` 40; `networking-and-protocols` 10, 20, 30; `sliding-window`, `trie`, `two-pointers` and `union-find` 10, 20, 30. Back: `infra-technologies` 8, 16, 24, 32, 44; `salary-negotiation` 10, 20, 30, 40, 50. |
| P1-FLASHCARDS-03-F04 | CONFIRMED on cause | `FlashcardViewer.tsx` gives the front face `bg-white` and the back face `bg-gray-50` with no `dark:` variant; `globals.css` sets `.dark` `--foreground: #f3f4f6`. Rendered contrast was not measured. |
| P1-FLASHCARDS-03-F05 | CONFIRMED | `lld-concepts` 100, `lld-projects` 40, `networking-and-protocols` 40, `sliding-window` 40, `trie` 40, `two-pointers` 40 and `union-find` 40 cards (340 in all) have no `Back:` line, so the placeholder shows. `resources/flashcard-answer-keys/` has folders for `lld-projects` and `networking-and-protocols`. `resource-policy.ts` lines 3-8 list the public resource categories as `study-plans`, `cheatsheets`, `interview-tips` and `templates` only, so `flashcard-answer-keys` is not a public category; a search of `apps/portal/src` finds no reference to it. |
| P1-FLASHCARDS-03-F06 | CONFIRMED | The cited fragments exist: `infra-technologies.md` line 12 ("typically optimizing for first or consistency"), line 35 ("Specifically, regarding 'differ'"), line 155 ("regarding 'under'"); `salary-negotiation.md` line 12 ("Core is a critical component"), line 40 ("Safest is a critical component"), line 77 ("regarding 'should'"), line 271 ("regarding 'final\"'"). Card 29 of `infra-technologies` ("How do you avoid watch-related herd effects?", line 218) gets a back about partition keys and hot spots, which does not answer it (the card sits at lines 218-221, not 219-220). Lines matching a filler pattern: 55 in `infra-technologies` and 61 in `salary-negotiation`. I read the cited lines only, so "all 116 cards" is not individually verified. |
| P1-FLASHCARDS-03-F07 | CONFIRMED | `app/flashcards/[deck]/page.tsx` has no `DifficultyBadge`, and `flashcards.ts` hardcodes `difficulty: "intermediate"` for every deck. |
| P1-FLASHCARDS-03-F08 | CONFIRMED | Counting the 28 decks by file name, `infra-technologies` is 20th and `lld-concepts` 21st, and `sliding-window` (25), `trie` (26), `two-pointers` (27) and `union-find` (28) are last, with `sliding-window` ahead of `two-pointers`. `salary-negotiation` is 24th, after `behavioral-interviews` (5th); it comes before only those four coding decks, not before all coding decks, so Phase 1's "before coding patterns" overstates it slightly. |
| P1-FLASHCARDS-03-F09 | CONFIRMED | `getFlashcardsCategory` has no test that matches `networking-and-protocols`, so it returns the `Coding` default, and the deck page prints "40 cards • Coding". |
| P1-FLASHCARDS-03-F10 | CONFIRMED | The deck page has only a "Back to Decks" link and breadcrumb, with no previous or next link. Citation correction: `apps/portal/src/lib/navigation.ts` is 3 lines (one `isActiveSectionRoute` helper), so lines 28-48 do not exist. The mechanism is `components/content/PrevNext.tsx`, which builds its lists from `buildRegistry()` sections and has no flashcard list. |
| P1-FLASHCARDS-03-F11 | CONFIRMED | `handleNext` in `FlashcardViewer.tsx` does `prev + 1` with no clamp, and the grading buttons and `ArrowRight` call it. `currentCard` is clamped (`Math.min(currentIndex, displayedCards.length - 1)`), so the last card stays on screen, but the counter prints `{currentIndex + 1} / {displayedCards.length}` and can read `41 / 40`. |
| P1-FLASHCARDS-03-F12 | CONFIRMED | `createRouteManifest` takes no flashcard decks; `search-index.ts` and `sitemap.ts` both build from the manifest. |
| P1-FLASHCARDS-03-F13 | CONFIRMED | Deck H1s with emoji: `🏗️ LLD Concepts`, `🏗️ LLD Projects`, `💬 Salary Negotiation`, `🪟 Sliding Window`, `🔁 Two Pointers`; without: Infrastructure Technologies, Networking and Protocols, Trie, Union-Find. The deck page header prints only title, card count and category. |

Open policy question for F05 and F06. `flashcards/AGENTS.md` line 7 says: "Maintain question-only Markdown decks; do not add answers to primary files." The 7 decks in F05 follow it; `infra-technologies.md` and `salary-negotiation.md` (F06) carry answers on every card and do not. Phase 1's F05 first option (author answers for all 340 cards) and the answers kept in F06 go against line 7. F05's second option (wire the existing answer keys) and F06's question-only option do not, but wiring the keys also needs a decision on `resource-policy.ts`, which does not list `flashcard-answer-keys` as public. Mukund decides whether answers may live on the site; the same question is open in P2-FLASHCARDS-01 and P2-FLASHCARDS-02.

## New findings

None beyond the Phase 1 list for these 9 decks.

## Still failing

| ID | Page | Severity | File to change |
|---|---|---|---|
| P1-FLASHCARDS-03-F01 | 9 deck pages | P2 | `app/flashcards/[deck]/page.tsx` |
| P1-FLASHCARDS-03-F02 | 2 decks | P1 | `flashcards.ts` (parser), `infra-technologies.md`, `salary-negotiation.md` |
| P1-FLASHCARDS-03-F03 | 9 decks | P1 | `flashcards.ts` (parser) |
| P1-FLASHCARDS-03-F04 | 9 deck pages | P1 | `FlashcardViewer.tsx` |
| P1-FLASHCARDS-03-F05 | 7 decks | P1 | `flashcards.ts`, `resource-policy.ts`, answer keys; partly blocked: wiring keys can go ahead after the `resource-policy.ts` decision, adding answers to deck files waits on the policy question |
| P1-FLASHCARDS-03-F06 | 2 decks | P1 | `infra-technologies.md`, `salary-negotiation.md`; partly blocked: question-only can go ahead, rewriting answers in place waits on the policy question |
| P1-FLASHCARDS-03-F07 | 9 deck pages | P1 | `app/flashcards/[deck]/page.tsx`, `flashcards.ts` |
| P1-FLASHCARDS-03-F08 | catalog | P1 | `flashcards.ts` (sort) |
| P1-FLASHCARDS-03-F09 | `/flashcards/networking-and-protocols/` | P2 | `flashcards.ts` (`getFlashcardsCategory`) |
| P1-FLASHCARDS-03-F10 | 9 deck pages | P1 | `app/flashcards/[deck]/page.tsx`, `PrevNext.tsx` |
| P1-FLASHCARDS-03-F11 | 9 deck pages | P1 | `FlashcardViewer.tsx` |
| P1-FLASHCARDS-03-F12 | 9 deck pages | P2 | `apps/portal/src/content/route-manifest.ts` |
| P1-FLASHCARDS-03-F13 | 9 deck pages | P2 | `app/flashcards/[deck]/page.tsx`, deck headings |

## Level comparison

| Page | Level now | Phase 1 proposal | Phase 2 proposal | Agree? |
|---|---|---|---|---|
| `/flashcards/infra-technologies/` | none (catalog: intermediate) | advanced | advanced | Yes |
| `/flashcards/lld-concepts/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/lld-projects/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/networking-and-protocols/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/salary-negotiation/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/sliding-window/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/trie/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/two-pointers/` | none (catalog: intermediate) | intermediate | intermediate | Yes |
| `/flashcards/union-find/` | none (catalog: intermediate) | intermediate | intermediate | Yes |

Phase 2 did not re-read every card; the level column rests on Phase 1's reading of the question topics.

## Not checked

- Live site rendering (no browser crawl in this pass): badges, titles, word counts and link counts come from the Phase 1 crawl, not re-measured.
- Every card back in `infra-technologies.md` and `salary-negotiation.md`; filler counts come from pattern matching and cited lines.
- Dark-mode contrast for F04, and viewer behaviour (flip, grading, shuffle, export).
- Content of the answer-key files.
