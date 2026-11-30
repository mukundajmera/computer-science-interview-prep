# Connect Four — Follow-Up Questions

## 1. How to support custom board sizes?
Inject `rows`/`cols` in constructors and keep directional win logic generic.
- *Expected direction:* the win length (4) should also be a parameter; a generic direction scan over an arbitrary grid is the real deliverable, not two new constants.

## 2. How to add undo/redo?
Store immutable `Move` records and reverse only the latest mutation.
- *Expected direction:* undo pops the move stack and clears exactly that cell, restoring the previous player to act; the `Move` record in the v3 code is the seam that makes this cheap.

## 3. How to add AI difficulty levels?
Expose `BotMoveStrategy` interface with easy/medium/hard implementations.
- *Expected direction:* the v3 code already shows the shape with `HeuristicBotMoveStrategy implements BotMoveStrategy`; difficulty is a strategy choice, and deterministic tie-breakers keep every level testable.

## 4. How to support concurrent game sessions?
Add `GameSession` wrapper keyed by session id and keep each game isolated.
- *Expected direction:* isolation is the whole answer: no shared mutable board state across sessions, so thread safety reduces to confining each `Game` to its session.

## 5. How to persist and replay games?
Persist move history and rebuild board by replaying events.
- *Expected direction:* store moves, not boards; replaying the column choices in order reconstructs any position deterministically, which also gives you audit and undo for free.

## 6. How would you detect a draw efficiently?
Track the number of filled cells; when it equals `rows * cols` with no win, the game is a draw. Alternatively, a board is full exactly when every column's top cell is occupied.
- *Expected direction:* a counter beats a full-board scan; the move count is already known, so the draw check is O(1).

## 7. How would you support more than two players or larger connect lengths?
Generalize the player rotation to a list and parameterize the win length. The win scan stays the same; only the turn-advance logic and the target length change.
- *Expected direction:* name what does not change: gravity, the direction scan, and the terminal-state discipline all survive; that is the sign the model was right.

## 8. How would you make the game observable (spectators, live updates)?
Register listeners on the `Game` for move-made and game-over events. Spectators receive the move stream; they never touch the board directly, and replaying the stream reconstructs their view.
- *Expected direction:* observation rides the same move history that persistence and undo use; one event log, three consumers.

## Mid vs Senior vs Staff
- **Mid** probes features: board sizes, undo, draw detection.
- **Senior** probes seams: the `BotMoveStrategy` interface, move-history persistence, session isolation.
- **Staff** probes invariants under change: which rules (gravity, terminal immutability, turn alternation) hold across every variant, and which tests prove it.

## Probes Worth Volunteering
- Win checks radiate from the last placed disc in four directions; anything more is wasted work.
- Deterministic bots are a testing requirement, not a gameplay choice: tie-breakers must be fixed.

## Questions to Ask Back
- "Is the bot in scope?" If yes, the strategy seam belongs in the first design, not a refactor.
- "Single game or many concurrent sessions?" The `GameSession` wrapper answers the second; knowing early avoids a retrofit.

## Extension Interactions Worth Naming
- Undo plus bot: after an undo, the bot must recompute from the restored position; cached evaluations keyed by board state must not survive the rollback.
- Persistence plus sessions: the move log needs the session id, or replays cross games.
- Custom sizes plus draw detection: the `rows * cols` counter must come from the injected dimensions, not a constant.

## Beginner vs Staff
A beginner answers each question with new code. A Staff candidate answers each by pointing at an existing seam (constructor parameters, the move stack, the strategy interface) and showing the feature pass through it.
