# 🏆 Coach Answer: Snake and Ladder Game — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Intermediate  
> **Time Target:** 45 minutes

---

## The problem in one minute

Design an extensible, turn-based Snake and Ladder engine supporting configurable boards (such as size 100), multiple players (minimum 2), dice rolls, snakes, ladders, and win detection. Position lookups run in `O(1)` time and `O(s + l + p)` space for `s` snakes, `l` ladders, and `p` players, while `v3-optimized` adds turn timeouts and concurrent game execution capped at `maxTurns = 1000`.

## Requirements to confirm

- **Functional:** `Game.addPlayer(name)` to register players, `Game.playTurn()` to roll dice and advance turns, `Board.addSnake(head, tail)`, `Board.addLadder(bottom, top)`, and `Board.getNextPosition(currentPosition, diceRoll)`.
- **Non-functional:** Reject empty player names, invalid element bounds (`head <= tail` or `bottom >= top`), and overlapping snakes/ladders; keep players in place when a dice roll exceeds board capacity; handle unresponsive players via turn timeouts without stalling the game loop.

## Core design

Six classes model the game: `Game`, `Board`, `Player`, `Dice`, `Snake`, and `Ladder`. `Game` owns the turn order, enforces the minimum two-player rule before `startGame()`, and delegates movement to `Board.getNextPosition`. `Board` stores snakes and ladders in hash maps keyed by start square for `O(1)` effect lookup and validates that no snake head shares a square with a ladder or out-of-bounds index.

In `v2-extended`, the **Strategy Pattern** (`SnakeEffectStrategy`, `LadderEffectStrategy`) decouples special square effects from `Board` so custom elements can be added without altering the movement loop. In `v3-optimized`, `Game` supports concurrent game threads (Java) and per-turn timeout enforcement (Python).

## Key trade-offs

- **Separate `Snake` and `Ladder` classes vs. a single `BoardElement` vector:** Separate classes give stronger type safety and distinct validation (`head > tail` vs. `bottom < top`), whereas a single class reduces boilerplate.
- **Effect resolution inside `Board.getNextPosition` vs. inside `Game.playTurn`:** Keeping board effects in `Board` improves cohesion and keeps `Game` focused on turn orchestration.
- **Hash maps for elements vs. scanning a list of obstacles:** Hash maps give `O(1)` lookup per move at `O(s + l)` memory cost instead of `O(s + l)` per turn.

## Failure modes and follow-ups

- **Turn timeout rollback:** In `v3-optimized` Python, if a player's turn exceeds `turn_timeout_seconds`, `play_turn` raises `TurnTimeoutError` (or logs and skips), advancing to the next player without mutating the timed-out player's position.
- **Infinite simulation loops:** Automated Monte Carlo runs can stall on unlucky dice sequences; Java caps simulations at `maxTurns = 1000` as a safety fallback.
- **Boundary overshoots and overlaps:** Rolling past square 100 leaves the player at their current position, and placing a snake on an existing ladder throws an immediate validation exception.

## Go deeper

Please see the canonical coach answer and complete reference implementations:
- **[Canonical Strong Answer](../02-lld-projects/snake-and-ladder/STRONG-ANSWER.md)**
- `02-lld-projects/snake-and-ladder/` for the complete Java and Python source code.
