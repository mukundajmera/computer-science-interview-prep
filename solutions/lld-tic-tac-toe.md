# 🏆 Coach Answer: Tic-Tac-Toe — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Beginner  
> **Time Target:** 45 minutes

---

## The problem in one minute

Design an extensible `N×N` Tic-Tac-Toe engine that separates board mechanics from player types and game orchestration. The design supports human and AI players, `O(N)` win detection bounded to the last move instead of `O(N²)` full-board scans, undoable moves, and concurrent multi-game hosting via `GameSession` in `v3-optimized`.

## Requirements to confirm

- **Functional:** Expose `Game.makeMove(Position)` to validate and apply moves, `Game.play()` to drive the turn loop, support `HumanPlayer` and `AIPlayer`, and provide `GameSession.createGame()` for hosting multiple concurrent games.
- **Non-functional:** Reject out-of-bounds positions, occupied cells, and moves after terminal states (`X_WON`, `O_WON`, `DRAW`); keep win detection `O(N)` per move; bound AI search time on `4×4` or larger boards; protect multi-game session creation under concurrency.

## Core design

Five classes structure the system: `Board`, `Player`, `WinChecker`, `Game`, and `GameSession`. `Board` encapsulates the `N×N` grid (`X`, `O`, `EMPTY`) and tracks the empty-cell count for fast draw detection. `Player` is an abstract base class (`HumanPlayer`, `AIPlayer`) exposing `makeMove(Board)`. `WinChecker` evaluates only the row, column, and diagonals of `lastMove` in `O(N)` time. `Game` orchestrates turns and transitions `GameState` (`IN_PROGRESS`, `X_WON`, `O_WON`, `DRAW`).

Across versions, `v1-basic` implements the core loop and naive scan, `v2-extended` adds `Move` history (Command Pattern) for undo and a basic Minimax `AIPlayer`, and `v3-optimized` adds `GameSession` (`ConcurrentHashMap<String, Game>`), `GameFlowCoordinator`, and Alpha-Beta pruning with depth-cutoff heuristics.

## Key trade-offs

- **Last-move `O(N)` `WinChecker` vs. naive `O(N²)` full-board scan:** Checking only the affected row, column, and diagonals scales cleanly to larger `N×N` boards without maintaining extra row/column counter arrays.
- **Alpha-Beta pruning with heuristic cutoff vs. full Minimax:** Full Minimax hits an exponential `O(b^d)` state-space explosion on `4×4` or larger boards; Alpha-Beta pruning culls unpromising branches to keep AI moves responsive.
- **Explicit `GameState` enum vs. boolean win flags:** Enumerated terminal states rigidly prevent post-game moves and simplify turn validation.

## Failure modes and follow-ups

- **Concurrent moves on the same `Game`:** While `GameSession.createGame()` is `synchronized` to protect `gameCounter` and map insertion, `Game` itself is not inherently thread-safe; multi-client play requires a per-`Game` `ReentrantLock` around `makeMove()`.
- **Distributed persistence rollback:** If saving a move to a database fails mid-operation, the engine must call `Board.removeMark(lastMove)` and revert `currentPlayerIndex` to restore the pre-move snapshot.
- **Terminal-state and invalid-move guards:** Out-of-bounds coordinates, occupied cells, or moves submitted after `X_WON`, `O_WON`, or `DRAW` return `false` without mutating the board.

## Go deeper

Please see the canonical coach answer and complete reference implementations:
- **[Canonical Strong Answer](../02-lld-projects/tic-tac-toe/STRONG-ANSWER.md)**
- `02-lld-projects/tic-tac-toe/` for the complete Java and Python source code across versions `v1-basic`, `v2-extended`, and `v3-optimized`.

