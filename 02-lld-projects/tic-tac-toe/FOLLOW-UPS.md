# Tic-Tac-Toe - Follow-Up Questions

## Follow-up questions
1. How would you generalize from 3x3 to N x N with a configurable K-in-a-row win condition?
2. How would you implement undo while preserving game state after a prior win or draw?
3. Where should minimax live so human and AI players share the same move contract?
4. How would alpha-beta pruning and move ordering improve AI performance?
5. How would you run many game sessions concurrently without shared mutable board state?

### Strong-answer outlines
1. **N x N with K-in-a-row**: `Board` already takes a size (`DEFAULT_SIZE = 3`, both languages, all versions), and `WinChecker.checkWin` scans only the last move's row, column and any diagonal it sits on, O(N) per move. For K < N, slide a length-K window along those same lines instead of requiring the full line. Trade-off: keeping the checker line-based makes K a parameter; precomputing all winning lines at startup is faster per move but costs O(N^2) memory.
2. **Undo after a terminal state**: `Board.removeMark` (present from v1, both languages) clears the cell, but a correct undo must also flip `currentPlayerIndex` back and move the state out of `X_WON`/`O_WON`/`DRAW` into `IN_PROGRESS`. Note the v2 `Move` class is only a timestamped record - no `Game` method consumes it in any version, so the undo story is yours to complete. Trade-off: command objects with exact inverses versus full snapshots.
3. **Where minimax lives**: as a `Player`. `AIPlayer` (Java v2, Python v2) implements the same `makeMove(board) -> Position` contract as `HumanPlayer`, so `Game.play()` never branches on player type. Trade-off: search time sits inside the player, so a slow AI blocks the loop the way a slow human would.
4. **Alpha-beta and move ordering**: Java v3's `alphaBeta` carries alpha/beta bounds, orders moves center-corners-edges (`getOrderedMoves`) so strong moves prune early, counts `nodesEvaluated`, and caps depth at 9 on a 3x3 board and 6 on larger ones, falling back to an `evaluateBoard` heuristic at the cutoff. Trade-off: the depth cap makes larger boards tractable but gives up guaranteed-perfect play.
5. **Concurrent sessions**: Java v3's `GameSession` is a singleton holding a `ConcurrentHashMap` from game id to `Game`, with synchronized creation; each `Game` owns its own `Board`, so sessions never share mutable board state. Python v3 ships only the `GameFlowCoordinator` policy classes, no session manager - name that asymmetry if asked. Trade-off: per-game isolation is simple but duplicates every structure per session.

## Variants and extensions
1. Different AI difficulty levels through strategy selection.
2. Match series with player statistics.
3. Networked two-player game with optimistic UI updates.
4. Larger boards with transposition-table caching for AI search.

## Interviewer probes to prepare
- "What owns turn switching?"
- "What is the fastest win check after one move?"
- "How do you keep undo from creating impossible states?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
