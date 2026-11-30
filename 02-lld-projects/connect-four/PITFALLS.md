# Connect Four — Common Interview Pitfalls

## 1) Mixing orchestration and board logic
Keep turn/state transitions in `Game`; keep grid mechanics in `Board`.
- **Signal:** the `Board` knows whose turn it is, or the `Game` contains gravity arithmetic.
- **Validation:** the `Board` API speaks only in columns and cells; the `Game` API speaks in moves and turns.

## 2) Full-board rescans after every move
Win checks should evaluate lines from the last placed disc.
- **Signal:** a nested loop over every cell runs after each move.
- **Validation:** the win check touches only the four directions through the last move's coordinate; cost per move stays constant.

## 3) Missing invalid turn validation
Reject moves from non-current player explicitly.
- **Signal:** two moves in a row by the same player produce a legal-looking board.
- **Validation:** an out-of-turn move throws or is rejected, and the board is unchanged.

## 4) Silent mutations after game over
Reject moves after `WON`/`DRAW` to preserve deterministic behavior.
- **Signal:** a move lands on a finished board, changing history after the result.
- **Validation:** every post-terminal move is rejected and the terminal state is untouched.

## 5) Unstable bot behavior
Use deterministic tie-breakers to keep tests reproducible.
- **Signal:** the same position yields different bot moves across runs, and tests flake.
- **Validation:** a pinned fixture position produces the same bot move every run; ties resolve by a fixed rule, e.g. lowest column index.

## 6) Ignoring gravity
Letting a move land in any empty cell rather than the lowest free cell of the chosen column.
- **Signal:** floating discs with empty cells beneath them.
- **Root cause:** treating the board as a generic grid instead of a set of stacks.
- **Validation:** after any sequence of moves, no column has an empty cell below a filled one.

## 7) Off-by-one in diagonal win checks
Counting only three in a diagonal, or double-counting the placed disc when summing both directions.
- **Signal:** wins detected one move late or phantom wins on three-in-a-row.
- **Root cause:** summing direction counts as `left + right` instead of `left + right + 1` for the placed disc.
- **Validation:** fixtures for exactly-four, exactly-five, and three-with-gap diagonals in both orientations.

## Pattern Across the Seven
The rules that look trivial (gravity, turn order, terminal immutability) are where implementations actually break, because they feel too simple to test. The board's invariants deserve the first tests, not the win detection.

## Interview Recovery Moves
- Caught rescanning the board: restate the insight (only lines through the last disc can be new wins) and shrink the scan to four direction walks.
- Caught on gravity: reframe the column as a stack; "drop" becomes "push", and the invalid-cell question disappears.
- Caught on post-terminal moves: name the state guard (`WON`/`DRAW` reject all further moves) and where it lives in `Game`.

## Prevention Checklist While Designing
1. Write the four invariants first: gravity, alternating turns, terminal immutability, deterministic bot.
2. Decide the win-check scope (lines through the last disc) before writing any loop.
3. Put a fixture on each diagonal orientation; diagonals are where off-by-ones hide.

## Beginner vs Staff
A beginner tests that wins are detected. A Staff candidate tests that the game's invariants cannot be violated: no floating discs, no double turns, no moves after the end, no flaky bot, and then win detection is one fixture among many.
