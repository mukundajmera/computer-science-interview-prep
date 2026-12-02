# Connect Four — Interview Scoring Rubric

## Scoring overview

| # | Dimension | Weight | Key signal |
|---|---|---|---|
| 1 | Requirements clarity | 15% | Correct scope, error handling, and out-of-scope boundaries |
| 2 | Entity modeling | 25% | Clean `Game` vs `Board` separation |
| 3 | Rule correctness | 25% | Gravity + win/draw detection correctness |
| 4 | Extensibility | 20% | Undo/bot evolution without rewrites |
| 5 | Communication and code quality | 15% | Deterministic APIs, readable flow |

## Scale descriptors

| Score | Descriptor |
|---|---|
| **1 — Poor** | Blends all logic into one class, misses core invalid-move cases, no clear terminal-state handling. |
| **3 — Acceptable** | Correctly models board/game/player, detects wins, handles major validation paths. |
| **5 — Strong** | Explains trade-offs, supports undo cleanly, introduces pluggable bot strategy, and defends invariants. |

## Weak vs Strong by Dimension
- **Requirements:** weak answers start with the grid; strong answers pin the error cases (full column, out of turn, post-terminal) and what is out of scope.
- **Entity modeling:** weak answers put turns on the board or gravity in the game; strong answers give `Game` the orchestration and `Board` the mechanics, as the v3 code does.
- **Rule correctness:** weak answers rescan the board and special-case diagonals; strong answers scan four directions from the last disc and count `left + right + 1`.
- **Extensibility:** weak answers bolt undo on later; strong answers point at the immutable `Move` record and the `BotMoveStrategy` interface (with `HeuristicBotMoveStrategy` as proof) as seams that already exist.
- **Communication:** weak answers narrate code; strong answers narrate invariants: gravity, turn order, terminal immutability, deterministic bot.

## Red Flags
- A board that allows floating discs (no gravity).
- Win detection by full-board rescan, or diagonals that miss the `+1`.
- Moves accepted after `WON` or `DRAW`.
- A bot whose ties break randomly, making tests unreproducible.
- One class holding both turn state and grid state.

## Mid-Interview Probes
- "Add undo." Strong answer: pop the immutable `Move` stack, clear one cell, restore the turn; the seam was there from the start.
- "Why check wins only from the last disc?" Because no other line's value changed; the strong answer states this as an invariant, not an optimization.
- "How do you test the bot?" Deterministic tie-breakers and pinned fixture positions; flakiness is a design bug.

## Anchoring a Score
Entity modeling and rule correctness carry half the weight between them, and they compound: a clean `Game`/`Board` split is what makes the validation paths (invalid turn, full column, post-terminal) land in exactly one place each. Score the split first; correctness bugs in a clean model are local, correctness bugs in a merged one are structural.

## Evidence to Ask For
- The win-check code: four directions from the last coordinate, not a grid traversal.
- The guard that rejects out-of-turn and post-terminal moves, in one place.
- The bot's tie-breaking rule, stated in one sentence.

## Common Borderline Calls
- Correct win detection by full rescan: correct but uninsightful; seat at 3 and probe whether the candidate can derive the last-disc optimization when asked.
- Undo implemented by copying whole boards: works, but the `Move`-stack answer is what distinguishes 5; ask why they chose snapshots.

Rubric weights and descriptors are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner ships a board that detects wins. A Staff candidate ships a game whose invariants are untestable-violable, then shows undo, bots, and sessions arriving through seams the first design already had.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
