# Market Alert Engine - Interview Scoring Rubric

## Scoring rubric

| Dimension | Weight | Strong signal |
|---|---|---|
| **Composite Pattern Application** | 30% | Correctly models conditions as a tree using the Composite pattern, supporting arbitrary nesting of AND/OR/NOT expressions. |
| **Stateful Cooldown Handling** | 25% | Implements thread-safe throttling using compound keys (Rule ID + Symbol) and checks timestamps effectively to prevent alert storms. |
| **Thread Safety & Concurrency** | 25% | Safe against concurrent tick ingestion and rule evaluation. Uses appropriate locks or concurrent collections. |
| **Extensibility (Sinks/Conditions)** | 20% | Easy to add new condition types (e.g., Moving Average) and new notification sinks (e.g., Email, Webhook) without modifying core logic. |

## Performance bands

- **Hire:** Implements the composite rules engine elegantly, handles concurrency gracefully, and correctly implements the cooldown mechanism. Tests pass under concurrent load.
- **Leaning Hire:** Working implementation but may have minor race conditions in cooldown handling or less elegant composite condition structures.
- **Leaning No Hire:** Fails to implement the Composite pattern correctly, hardcodes conditions, or ignores cooldowns leading to alert spam.
- **No Hire:** Cannot design the condition evaluation engine, struggles with basic concurrency concepts, or code is tightly coupled and untestable.

## Weak vs Strong per Dimension
- **Composite pattern:** weak answers use nested if/else over condition types; strong answers show one `evaluate` interface and recursion.
- **Cooldown:** weak answers key cooldowns by rule alone or by symbol alone; strong answers use the compound key and make the check-and-update atomic.
- **Concurrency:** weak answers synchronize every method and cannot say what that costs; strong answers protect only the mutable state (rule lists, cooldown map).
- **Extensibility:** weak answers add a `MovingAverageCondition` by editing the engine; strong answers show it dropping in as a new leaf with zero engine changes.

## Red Flags
- Cooldown timestamps read from the system clock when ticks carry their own timestamps (breaks replay).
- Rules stored in one global list scanned on every tick.
- Conditions that mutate shared state without any discussion of what that means for concurrent evaluation.
- No throttling at all: a volatile symbol produces an alert flood and the candidate does not notice.

## Mid-Interview Probes
- Two ticks cross the threshold in the same millisecond: how many alerts fire, and which line of code guarantees it?
- A user edits a rule's cooldown while ticks are flowing: what do in-flight ticks see?
- What breaks first as rule count grows: evaluation CPU, index memory, or sink throughput?

## Anchoring a Score
Score the cooldown and concurrency dimensions on code, not vocabulary; every candidate says "thread-safe", few make the check-and-set atomic.

Rubric band thresholds are rubric artifacts that steer scoring conversations, not factual claims about the code.

## Beginner vs Staff
A beginner hardcodes one comparison and bolts on a boolean "recently alerted" flag. A Staff candidate keeps conditions pure and stateless, confines all mutability to the cooldown map and rule registry, and defends that boundary when pushed.

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Design](./DESIGN.md)

## What Separates Levels in Practice
The jump from Leaning Hire to Hire is almost always the cooldown race: candidates who make the check-and-set atomic unprompted land in Hire.

The jump to the top band adds the replay insight: reading time from the tick, not the wall clock, so backtesting works.
Use the probes to distinguish rehearsal from understanding; rehearsed answers break on the timestamp question.
Score what compiles and runs under concurrent load, not what is described on the whiteboard.
