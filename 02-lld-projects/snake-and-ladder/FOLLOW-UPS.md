# Snake and Ladder - Follow-Up Questions

## Follow-up questions
1. How would you support exact-roll-to-win and bounce-back rules using the same movement flow?
2. How would you add extra turns on rolling six, including a three-sixes penalty?
3. What validation would you run before accepting a custom board configuration?
4. How would you make dice rolls deterministic in tests but random in production play?
5. What data would a `Move` store to support replay, undo, and audit logs?

### Strong-answer outlines

**1. Exact-roll-to-win and bounce-back in one movement flow.** Outline: today's rule is overflow-stays - both languages return the current position when the roll passes the last square, checked before any snake or ladder lookup. Make the overflow decision a strategy on the movement step so stay, exact-roll, and bounce-back swap without touching turn rotation. Trade-off: a boolean flag is one line but multiplies with every later rule; a strategy interface costs a class per rule.

**2. Extra turns on six with a three-sixes penalty.** Outline: count consecutive sixes in the turn loop, roll again below three, forfeit the move on the third. No version of either language implements this today - v2 changes the dice and v3 changes effects and (Python only) turn timeouts, not turn rules. Trade-off: extra turns shorten games but make the turn loop stateful and harder to test.

**3. Validating a custom board.** Outline: start from what the code enforces. Java v1's `Board` rejects a size under 10, snake heads below 2 or past the board, and ladders with bottom >= top; Python raises ValueError when a snake's head <= tail or positions fall outside 1..size. Neither language rejects a snake and ladder sharing a start square - the second write silently wins in the map. Trade-off: constructor-time validation fails fast, while a builder can collect every error before failing.

**4. Deterministic dice in tests.** Outline: v2's `Dice` takes min/max in both languages, so tests inject a fixed die (min = max = 3) or a scripted stub; this works only because dice is its own injectable class. Trade-off: a seeded Random reproduces sequences but couples tests to RNG internals; a scripted queue of rolls is explicit but must be refilled per test.

**5. What a `Move` must store.** Outline: player id, roll, from-square, post-dice square, final square, the effect applied, and the turn index - enough to replay forward and invert for undo. Flag the gap honestly: the roadmap lists move history and undo, but no `Move` or history class exists in any version of either language today, so this is a design answer, not a code tour.

## Variants and extensions
1. Multiple dice with different ranges or weighted probabilities.
2. Tournament mode across many game instances.
3. Save/load support for unfinished games.
4. Custom square effects beyond snakes and ladders.

## Interviewer probes to prepare
- "When exactly is the winner set?"
- "Where do snakes and ladders apply in the movement pipeline?"
- "Why should dice be separate from `Game.playTurn`?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
