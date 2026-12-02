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
