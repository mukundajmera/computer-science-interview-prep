# Market Alert Engine - Comparison

## Architectural Approaches

| Concern | Synchronous Evaluation | Asynchronous Stream Processing |
|---|---|---|
| **Latency** | Lowest latency. Ticks evaluated inline. | Higher latency due to queueing and batching. |
| **Throughput** | Limited by single-thread CPU or blocking locks. | High throughput. Can fan out workers. |
| **State Management** | In-memory locks. Simple but unscalable. | Distributed caches (Redis) or local state with partitioning. |
| **Fault Tolerance** | Rules and state lost on crash. | State recovery via event sourcing or snapshotting. |

## Reading the Table
- The synchronous column is what the v1-v3 code implements; it is the right answer inside a single process and the wrong answer across a fleet.
- The asynchronous column is the growth path: the same `Condition` trees survive, but ingestion becomes a partitioned stream and cooldown state needs a shared home.
- Neither column changes the rule model. The Composite tree and the cooldown key are identical in both worlds; only where state lives and who evaluates changes.

## Where the Code Sits
- `AlertEngine.processTick` is synchronous evaluation: the caller's thread runs the whole evaluate-throttle-dispatch chain.
- The symbol index (`rulesBySymbol`) is exactly the partitioning key the asynchronous column would hand to stream workers, so the design already aligns with its scale-out path.

## What Not to Borrow
- Do not import a stream-processing framework into the exercise; the deterministic fixtures assume in-process evaluation.
- Do not distribute the cooldown map prematurely: a shared cache adds failure modes (clock skew, split-brain throttle state) the problem never asks to solve.

## Trade-off Rule of Thumb
Pick synchronous while one process keeps up with the tick rate and rules fit in memory; reach for the stream architecture when either assumption breaks, and say which one broke.

## Beginner vs Staff
A beginner sees the two columns as competing answers. A Staff candidate reads them as one design at two scales, names the exact components that move (ingestion, state store), and keeps the rule model constant.

## Cross-links
- [Problem Statement](./PROBLEM.md)
- [Design](./DESIGN.md)

## Interview Usage
When asked "how does this scale", walk one row at a time: latency first, then throughput, then state, then fault tolerance. Each row is one design decision, not a hand-wave at "add Kafka".

## Design Options the Design Weighs
| Option | Benefit | Cost |
| --- | --- | --- |
| Index rules by symbol | Per-tick work scales with rules on that symbol only | Cross-symbol rules break the index assumption. |
| In-memory cooldown map | Atomic, lock-free-ish throttling in one process | State vanishes on restart; alerts can re-fire after a crash. |
| Stateless condition trees | Thread-sharing is free; no locking inside evaluation | Windowed conditions (10% drop in 5 minutes) cannot be expressed. |
| Synchronous sink dispatch | Deterministic ordering, trivial fixtures | A slow sink stalls the ingestion thread. |

## Sizing Insight
Per-tick cost is the number of rules registered on the tick's symbol, not the total rule count. That is why the symbol index matters more than any micro-optimization inside `evaluate`, and why cross-symbol rules are the dangerous extension: they turn the O(rules-on-symbol) dispatch back into an O(all-rules) scan.

## When Each Column Wins
- Synchronous wins for a trading desk tool with thousands of rules and one market feed per process.
- Asynchronous wins for a consumer alerting product with millions of users, where ingestion must never block on evaluation.
The honest comparison keeps both paths visible and picks on evidence, not fashion.
