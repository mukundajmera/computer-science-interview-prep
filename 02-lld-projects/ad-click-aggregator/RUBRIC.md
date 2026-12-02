# Ad Click Aggregator — LLD Rubric

| Dimension | Strong signal |
|---|---|
| Event model | Event identity, timestamp, and attribution dimensions are explicit |
| Aggregation logic | Window semantics and query path are deterministic |
| Reliability | Dedup and late-event rules are modular and testable |
| Concurrency | Safe counter updates and bounded ingestion queue in `v3` |
| Test quality | Duplicate, out-of-order, and replay cases are covered |
| Parity | Equivalent Java/Python policy abstractions |

## Red flags
- Counter updates without dedup boundary.
- Mixing ingest schema directly with query DTOs.
- No replay or reset strategy.

## Weak vs Strong by Dimension
- **Event model:** weak answers pass loosely-typed maps around; strong answers define the event once (identity, event-time, attribution keys) and keep it separate from query DTOs, per the red flags.
- **Aggregation logic:** weak answers bucket by arrival time; strong answers state the event-time policy, define windows, and make the same stream always produce the same aggregates.
- **Reliability:** weak answers bolt dedup onto the counter; strong answers make dedup and late-event handling pluggable modules (the v3 code names `LateEventHandler`) with an exactly-once billing invariant.
- **Concurrency:** weak answers synchronize the whole aggregator; strong answers route by key (`PartitionRouter` in v3) so per-key updates serialize while partitions run in parallel, on a bounded ingestion queue.
- **Test quality:** weak answers test counting; strong answers test the three corruption vectors: duplicates, out-of-order arrival, and crash replay.
- **Parity:** weak answers let the two languages drift; strong answers keep the policy abstractions (dedup, windowing, watermark) structurally identical in Java and Python.

## Mid-Interview Probes
- "A click arrives twice." Strong answer: the bitset fast path, the exact-set confirmation, and the aggregate moves exactly once.
- "A click from yesterday arrives now." Strong answer: its window is closed; it goes to the dead-letter path for reconciliation, never into the committed aggregate.
- "The node crashes mid-window." Strong answer: reload the snapshot, replay from the recorded offset, and dedup absorbs the re-seen events.

## How to Run the Evaluation
Open with the duplicate-click probe; it reaches the dedup boundary in one question. Follow with the late click to expose the watermark policy. Close with the crash probe to test whether snapshot and replay were designed or improvised. The three probes map one-to-one onto the test-quality dimension, so a candidate who answers all three well has also described their own test plan.

## Anchoring a Score
Reliability is the identity of this problem: an aggregator that miscounts duplicates or loses late clicks is a billing bug factory, however fast it is. Anchor the score on the dedup boundary and the late-event rule; speed and structure are necessary but not differentiating.

## Common Borderline Calls
- Event-time policy stated but watermarks hand-waved: the policy is the easy half; probe for where late events actually go before crediting reliability.
- Bloom filter alone as the dedup story: probabilistic filters can only accelerate an exact check (per the approach); a filter-only answer fails the billing invariant.

## Evidence to Ask For
- The exact line where a duplicate is detected and what happens to the counter.
- The watermark advancement rule and the DLQ handoff.
- The recovery sequence: snapshot load, offset resume, replay through dedup.

Rubric dimensions and signals are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## What Not to Over-Credit
- Throughput numbers without a dedup story: speed is easy in memory; correctness is the interview.
- A watermark drawn on the whiteboard with no rule for advancing it: the rule is the design.

## Beginner vs Staff
A beginner counts clicks. A Staff candidate defends a billing invariant: exactly-once under duplicates, determinism under reordering, and recovery under crashes, with each defense pointing at a named module.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
