# Tic-Tac-Toe - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies 3x3 versus N x N, two-player scope, mark assignment, undo, AI, and reset behavior |
| Core modeling | 20% | Separates `Game`, `Board`, `Player`, `Position`, `Move`, `Mark`, and `WinChecker` responsibilities |
| Move and state correctness | 25% | Rejects out-of-bounds, occupied-cell, wrong-state, and post-game moves while alternating turns correctly |
| Win/draw detection | 25% | Checks only the affected row, column, and diagonals for O(N) detection and handles full-board draw |
| Extensibility and communication | 15% | Explains v1 to v3 progression, command-style undo, AI strategy, and multi-session thread-safety scope |

### What weak, solid and strong look like per criterion
- **Requirements clarity.** Weak: assumes 3x3, two humans, no undo or AI. Solid: asks about board size, undo, AI and reset before designing. Strong: also pins mark assignment (X first), the four rejection cases (out of bounds, occupied, not in progress, game over) and what an undo must restore.
- **Core modeling.** Weak: one class holding the array and the loop. Solid: `Board` for cells, `Game` for turn and state, `Player` for move choice. Strong: also splits out `WinChecker`, a `Position` value type and the v2 `Move` record, and can say why `Game` owns turn switching (`currentPlayerIndex = 1 - currentPlayerIndex`).
- **Move and state correctness.** Weak: `placeMark` without state checks. Solid: `Game.makeMove` rejects moves unless the game is `IN_PROGRESS` and delegates bounds and occupancy to `Board.placeMark`. Strong: traces the terminal transitions - a win sets `X_WON` or `O_WON`, a full board with no win sets `DRAW`, otherwise the turn flips - and notes the enum carries `X_WON`/`O_WON`, not a single `WON`.
- **Win/draw detection.** Weak: rescans every line after every move, O(N^2). Solid: checks only the last move's row, column and diagonals, O(N), as `WinChecker` does from v1. Strong: adds the diagonal membership guards (`row == col`, `row + col == size - 1`) and explains draw as `board.isFull()` after a non-winning move.
- **Extensibility and communication.** Weak: "we could add AI later". Solid: describes v2's `AIPlayer` behind the `Player` contract and v3's session and coordinator split. Strong: is precise about scope - Java v3 has alpha-beta and `GameSession`, Python v3 adds only the flow coordinator - and admits the coordinator is not wired into `Game`.

## Performance bands
- `1/5`: procedural 3x3 board with weak validation and duplicated win checks.
- `3/5`: clean two-player game with state transitions, win/draw detection, and basic reset.
- `5/5`: extensible N x N design with move history, AI strategy hooks, optimized win checks, and tested edge cases.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
