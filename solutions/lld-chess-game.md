# 🏆 Coach Answer: Chess Game — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

## The problem in one minute

Design an object-oriented two-player Chess game on a bounded 8x8 grid where White always moves first. The baseline (`v1-basic`) covers standard piece movement, captures, alternating turns, and boundary validation, while `v2-extended` adds `Move` history and `v3-optimized` adds check/checkmate detection and board simulation. Network sync, game clocks, persistence, and draw-by-repetition or 50-move rules are out of scope for a 45-minute sprint, with *en passant*, castling, and pawn promotion stubbed or deferred.

## Requirements to confirm

- **Core gameplay API:** Execute moves via `makeMove(from, to)` returning `true`/`false`, query legal moves via `getValidMoves(position)`, and access squares via `getPiece(position)` and `setPiece(position, piece)`.
- **Validation and turn rules:** Reject moves from empty squares, out-of-bounds coordinates (`0 <= row, col < 8`), or pieces not matching `currentTurn` before mutating board state.
- **Check and checkmate (`v3-optimized`):** Prevent moves that leave the active player's King in check and detect checkmate states.
- **Complexity and safety:** Keep square lookups `O(1)`, sliding-piece path scans `O(N)` (`N <= 7`), and check scans `O(M)` (`M <= 16` opposing pieces).

## Core design

`Game` coordinates the `Board`, tracks `currentTurn`, and manages `GameState` (`Active`, `Checkmate`). `Board` wraps an 8x8 `Piece[][]` grid (maximum 32 pieces) and provides `copy()` in `v3-optimized` for speculative move simulation. `Piece` is an abstract base class holding `Color`, `Position`, and `hasMoved`, while each piece subclass encapsulates its own movement logic in `getValidMoves(Board)`. `Position` enforces grid bounds via `isValid()`. Key patterns include **Factory** for piece instantiation, **Strategy** (via piece subclasses) for movement rules, and **State** for `GameState`.

## Key trade-offs

- **2D `Piece[][]` array vs. 64-bit Bitboards:** Bitboards offer extreme memory density and fast bitwise move generation, but add heavy bit-manipulation complexity; a 2D array gives `O(1)` access and is far clearer in an OOP interview.
- **Polymorphic `Piece` subclasses vs. an external rules engine:** Keeping movement rules on `Piece` subclasses is intuitive for standard moves, though multi-piece rules like castling or *en passant* require coordination at the `Board` or `Game` level.
- **Board `copy()` simulation vs. incremental undo logs for check detection:** Cloning the 8x8 grid before committing a move makes rollback trivial when verifying the King is not left in check, at a tiny fixed memory cost.

## Failure modes and follow-ups

- **Self-check and speculative rollback:** A piece-legal move is still illegal if it exposes the King; simulate on `board.copy()`, check `isCheck(currentTurn)`, and discard the copy to reject the move cleanly.
- **Concurrent `makeMove` calls in a web service:** Two simultaneous API requests could interleave board updates; synchronize on the `Game` instance so each validate-move-flip-turn cycle is atomic.
- **Special rules (*en passant*, castling, promotion):** Interviewers often ask how to extend `v1-basic` without breaking `Piece.getValidMoves`; use `Move` history (`v2-extended`) for *en passant* and `hasMoved` flags for castling.

## Go deeper

Please see the canonical coach answer and complete reference implementations:
- **[Canonical Strong Answer](../02-lld-projects/chess-game/STRONG-ANSWER.md)**
- `02-lld-projects/chess-game/` for the complete Java and Python source code.
