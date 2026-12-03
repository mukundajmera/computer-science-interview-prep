# Snake and Ladder - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies player count, board size, dice rules, exact-roll behavior, extra turns, and undo/replay scope |
| Board modeling | 20% | Represents snakes and ladders as validated position mappings with configurable board size |
| Turn and movement correctness | 30% | Applies dice movement, overflow rule, snake/ladder effects, win detection, and next-player rotation consistently |
| Rule extensibility | 20% | Isolates dice strategy, board setup, move history, and configurable rules without making v1 complex |
| Testing and communication | 15% | Explains v1 to v3 progression and covers edge cases such as no players, invalid board links, and final-square rolls |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: "100 squares, 2 players, one die." Solid: asks exact-roll versus bounce-back, extra turns, and player count. Strong: also asks which rules are configurable per version and notices the roadmap lists history and undo that no version ships.
- **Board modeling.** Weak: arrays with magic numbers. Solid: start-keyed maps plus the standard factory (the same 10 snakes and 9 ladders in both languages). Strong: names the validation each version enforces - Java v1/v3 reject a size under 10, out-of-range links, and snake/ladder overlaps, Java v2's `BoardV2` checks nothing, and Python raises ValueError on bad ranges (v1) or via the effect-strategy constructor (v2/v3) - and where overlapping starts silently overwrite (Java v2, Python).
- **Turn and movement correctness.** Weak: `position += roll` with no effects. Solid: overflow-then-effect ordering, stay-in-place past 100, win check, and rotation. Strong: states the rule per language and version, including Python v3's 5-second turn timeout that Java's `GameV3` does not have.
- **Rule extensibility.** Weak: switch statements per rule. Solid: dice and effects isolated (Java v2's Trampoline/ElevatorLadder/CrookedSnake, Python v2's `TileEffectStrategy`; Java v3 swaps the effects for a Monte Carlo simulation). Strong: adds a new effect without editing the game loop, and explains why the hook belongs on the board's movement step.
- **Testing and communication.** Weak: "test by playing." Solid: injected dice for deterministic rolls (v2's min/max constructor in both languages). Strong: covers overflow at the last square, board-collision validation, and starting with no players, naming the file each behavior lives in.

## Performance bands
- `1/5`: hard-coded script that moves players but cannot validate board rules or turn order.
- `3/5`: working multi-player game with snakes, ladders, and win detection, but limited configurability or replay support.
- `5/5`: compact game engine with validated board setup, deterministic move records, rule strategies, and clear undo/replay tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
