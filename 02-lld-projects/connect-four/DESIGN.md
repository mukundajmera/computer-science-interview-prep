# Connect Four Design

## Core entities

| Entity | Responsibility |
|---|---|
| `Game` | Turn enforcement, terminal-state transitions, winner tracking |
| `Board` | Disc placement, bounds/full checks, win detection |
| `Player` | Identity and disc color |
| `Move` (v2+) | Immutable move record for undo/history |
| `BotMoveStrategy` (v3+) | Bot column selection policy |

## Key APIs

### `Game`
- `makeMove(player, column) -> bool`
- `getCurrentPlayer() -> Player`
- `getGameState() -> GameState`
- `getWinner() -> Player?`
- `undoLastMove() -> bool` (v2+)
- `suggestBotMove() -> int` (v3+)

### `Board`
- `canPlace(column) -> bool`
- `placeDisc(column, color) -> int`
- `checkWin(row, column, color) -> bool`
- `isFull() -> bool`
- `clearCell(row, column)` (v2+)

### Data flow for one move

`makeMove(player, column)` is the one transaction for a turn. In the `v3-optimized` Python code (`connect_four_game.py`) it runs these checks in order and returns `false` with no change if any fails:
1. The game is already terminal (`WON` or `DRAW`).
2. The player is empty or is not the current player.
3. `Board.canPlace(column)` is false, meaning the column is out of range or its top cell is taken.
4. `placeDisc` returns a negative row.

Then it appends a `Move` to the history, calls `checkWin(row, column, color)`, and if that is true sets the winner and the won state. If not, it checks `isFull()` for a draw, and otherwise hands the turn to the other player. Because every rejection happens before any mutation, a rejected move never consumes the turn.

### Worked numbers

A 6 x 7 board has 42 cells, so a draw needs 42 accepted moves with no four in a row. `placeDisc` scans a column from the bottom row up, at most 6 cells, which is the O(rows) in "Complexity". `checkWin` counts connected discs in 4 directions (horizontal, vertical and the two diagonals) both ways from the new disc, and a line of 4 or more wins. A disc dropped into an empty column lands in row 5, the bottom row of a 6-row board.

### Failure handling and trade-offs

`undoLastMove()` pops the history, clears that cell, gives the turn back to the player who made the move, clears the winner and returns the game to in progress. The v3 bot checks columns left to right for its own winning move, then for a move that blocks the opponent, then takes the first column that can be placed. It looks one move ahead only, which keeps it simple and predictable for tests but, as an inference from that order, it cannot plan a two-move trap.

## Invariants
1. Only current player can move.
2. No state mutation after `WON` or `DRAW`.
3. `placeDisc` never overwrites occupied cells.
4. Undo restores both board and turn order.

## Complexity
- `placeDisc`: O(rows)
- `checkWin`: O(1) for fixed 4 directions from last move
- `undoLastMove`: O(1)

## Class Diagram

This diagram restates "Core entities" and "Key APIs" above. The `(v2+)` and `(v3+)` members are marked as in those sections.

```mermaid
classDiagram
    class Game {
        +makeMove(player, column) bool
        +getCurrentPlayer() Player
        +getGameState() GameState
        +getWinner() Player  nullable
        +undoLastMove() bool  v2+
        +suggestBotMove() int  v3+
    }
    class Board {
        +canPlace(column) bool
        +placeDisc(column, color) int
        +checkWin(row, column, color) bool
        +isFull() bool
        +clearCell(row, column)  v2+
    }
    class Player {
        identity
        disc color
    }
    class Move {
        immutable record  v2+
    }
    class BotMoveStrategy {
        column selection policy  v3+
    }

    Game --> Board
    Game --> Player
    Game --> Move : history for undo
    Game --> BotMoveStrategy : bot column choice
```

`getWinner()` returns `Player?` in "Key APIs", so the result can be empty. The diagram shows ownership only as far as the "Core entities" table implies. The design text does not say whether `Game` creates or receives its `Board`.
