# Connect Four

## Problem Statement
Design and implement the backend object model for a two-player Connect Four game.

### Example scenarios
- **Vertical win:** red drops in column 3 four times while yellow plays elsewhere. On red's fourth disc the four connected cells in that column end the game as a red win.
- **Rejected moves:** on the 6 x 7 board, column `7` is out of range (valid columns are `0` to `6`), a seventh disc in a full column is refused, and a player moving twice in a row is refused. None of these change the board or the turn.
- **Draw:** all 42 cells are filled and no player has four connected, so the state becomes a draw and no further move is accepted.
- **Undo (v2+):** after any accepted move, `undoLastMove` removes the last disc and returns the turn to the player who made it, so the same player can try a different column.

## Requirements and constraints

### Functional requirements
1. Two players take turns dropping discs into columns of a board.
2. Standard board is 6 rows x 7 columns for v1.
3. A disc occupies the lowest empty row in the selected column.
4. Reject invalid moves:
- column out of range
- full column
- wrong player turn
- move after game has ended
5. Detect terminal states:
- win: four connected discs horizontally, vertically, or diagonally
- draw: board full with no winner

### Non-functional requirements
- Deterministic game behavior for tests.
- Clear separation between orchestration (`Game`) and grid logic (`Board`).
- Java and Python parity across all versions.
- Standard-library-only implementation.

### Clarifications to ask first
- Which player moves first, and does the rejected-move rule apply to a `null` player? In the `v3-optimized` Python code `player1` starts and a `None` player is rejected.
- Is the board size fixed? In v1 it is 6 x 7; v2 makes it configurable.
- Does a rejected move return `false` or raise an error? The `makeMove` API in `DESIGN.md` returns a `bool`.
- Is undo allowed after the game ends? The v2+ `undoLastMove` in the Python code restores an in-progress state even after a win.

## Out of scope
- UI rendering
- network multiplayer
- matchmaking and persistence

## Version roadmap
- **v1-basic:** fixed board size, two human players, core rules.
- **v2-extended:** configurable board size and undo/move history.
- **v3-optimized:** pluggable bot strategy and session wrapper.

## Related content
- [Tic-Tac-Toe](../tic-tac-toe/)
- [State Pattern](../../01-design-patterns/behavioral/state/)
- [Command Pattern](../../01-design-patterns/behavioral/command/)
