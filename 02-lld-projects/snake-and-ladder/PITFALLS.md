# Snake and Ladder - Common Pitfalls

## Common pitfalls
1. Hard-coding a 100-square board and single die after the requirements call out configurability.
2. Applying snakes and ladders before handling the exact-roll or overflow rule.
3. Allowing invalid board links such as snake tails above heads, ladder tops below bottoms, or overlapping starts.
4. Advancing the turn before recording the full move result for replay or undo.
5. Mixing random dice generation with game logic so tests cannot control rolls.

6. **Describing roadmap features as shipped.** The roadmap lists move history and restart for v2 and undo for v3, but no `Move` or history class exists in any version of either language. How to notice: grep for the class before citing it. Fix: present history and undo as design answers, not existing code.
7. **Applying effects before the overflow check.** Both languages check `newPosition > size` first and stay in place; looking up a snake or ladder for an off-board square first would teleport the player. Notice the ordering inside `get_next_position`. Fix: overflow first, then the effect lookup.
8. **Assuming all versions share one rule set.** Java v2 adds Trampoline, ElevatorLadder, and CrookedSnake effects (Java v3 drops them - its only addition is `MonteCarloSimulation.java`); Python's `Board.add_effect` accepts a `TileEffectStrategy` from v2 onward (v3's board.py is identical to v2's); Python v3's `Game` adds a 5-second turn timeout (`TurnTimeoutError`) that Java's `GameV3` does not have. Fix: name the version and language for every rule claim.
9. **Hard-coding a 1-6 die.** v2's `Dice` constructor takes min/max in both languages, so code that assumes 6 breaks overflow and extra-turn math for a 1-4 die. Why it happens: v1's demos roll a single six-sided die. Fix: read the range from the injected dice object.
10. **Silent map collisions on custom boards.** In Java v2's `BoardV2` and in Python (separate dicts in v1, one shared `_effects` dict in v2/v3) a snake and a ladder registered at the same square keep only the second write. Java v1 and v3 do validate: `addSnake` throws when a ladder starts or ends at the head, and `addLadder` mirrors it. Fix: where validation is missing, check for disjoint start squares at setup time.

## Why these fail interviews
- They make common rule variations expensive to add.
- They create off-by-one and final-square bugs that are easy for interviewers to probe.
- They prevent deterministic tests for a game whose core behavior depends on random rolls.

## Mitigations
- Validate board configuration at setup and store jumps in O(1) maps by start position.
- Define the overflow rule before coding movement.
- Record each move with player, roll, start, intermediate, final, and snake/ladder effect.
- Inject dice behavior so tests can use fixed rolls.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
