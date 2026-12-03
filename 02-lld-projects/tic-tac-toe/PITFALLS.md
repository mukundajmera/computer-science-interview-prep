# Tic-Tac-Toe - Common Pitfalls

## Common pitfalls
1. Checking the whole board after every move instead of using the last move's row, column, and diagonals.
2. Letting the board place marks without the game enforcing turn order and game state.
3. Treating `EMPTY` as a player mark and accidentally allowing it to win.
4. Implementing undo by clearing a cell but not restoring current player, move history, or game state.
5. Adding minimax before the basic game contract is stable and well tested.
6. Wiring undo as half a feature: `Board.removeMark` clears the cell, but if you forget to switch the current player back and to move the state out of `X_WON` or `DRAW`, the game still announces the old result after the undo. Notice it by undoing a winning move and checking the printed state.
7. Assuming the v2 `Move` class implements undo. It is a timestamped data record (position, player, mark); no `Game` method consumes it in any version, in either language. The interviewer says "show me undo" and there is nothing to call.
8. Claiming alpha-beta pruning for Python. Only Java v3 has `alphaBeta` with move ordering and a depth cap; Python's `AIPlayer` is plain minimax and exists only in v2-extended. Saying "v3 adds alpha-beta" without naming the language is wrong for half the repo.
9. Scoring minimax without a depth preference. Java v2 returns `10 - depth` for an AI win and `depth - 10` for a loss, so quicker wins rank higher; drop the depth term and the AI cannot tell winning now from winning in five moves.
10. Expecting `GameFlowCoordinator` to drive the game. v3 ships the coordinator and its policy interfaces in both languages, but `Game.makeMove` never calls them; the coordinator is a standalone extension point, not wired-in machinery.

## Why these fail interviews
- They blur the boundary between board storage and game orchestration.
- They produce subtle state bugs after win, draw, reset, or undo.
- They make N x N support and AI search harder than necessary.

## Mitigations
- Keep `Board` focused on cell storage and validation; keep turn/state transitions in `Game`.
- Store every accepted move and derive undo from that history.
- Pass the last move into `WinChecker` so it only checks relevant lines.
- Add AI as a player strategy after the human game loop is correct.
- Restore the current player and game state together with the board cell when undoing.
- Name the language and version before claiming an AI or session feature.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
