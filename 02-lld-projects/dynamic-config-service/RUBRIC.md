# Evaluation Rubric

## 1. Multi-variant Flags
- **[L4] Intuitive Minimum Example**: A flag can return strings or ints, and falls back to a default if rules fail to match.
- **[L5] Trade-offs**: Discusses how complex evaluation types (e.g., JSON) affect memory.

## 2. Segment Evaluation
- **[L4] Intuitive Minimum Example**: Supports basic matching operators (`EQUALS`) against a simple map of context attributes.
- **[L5] Trade-offs**: Analyzes latency constraints if we support deeply nested conditions or regex attributes.

## 3. Percentage Rollouts
- **[L4] Intuitive Minimum Example**: The same user deterministically hashes to the same variant based on percentage thresholds.
- **[L5] Trade-offs**: Compares different non-cryptographic hashes for speed versus distribution uniformity.

## 4. Change Listeners
- **[L4] Intuitive Minimum Example**: Observers are notified upon an update event.
- **[L5] Trade-offs**: Discusses asynchronous/non-blocking callbacks instead of running listener code on the same update thread.

## 5. Correctness Invariants & Concurrency
- **[L4] Intuitive Minimum Example**: Lock-free evaluation via replacing the entire `FeatureFlag` instance during updates instead of in-place mutation.
- **[L5] Trade-offs**: Highlights read/write separation via `ConcurrentHashMap` or explicit read/write locks, preventing contention during frequent access.

## Beyond L5: What a Strong Answer Adds
- **Percentage Rollouts**: states the bucket rule exactly (MD5 over the UTF-8 bytes of `userId:flagKey`, non-negative, modulo 100) and shows that bucket 17 falls inside a 20% range, so the answer is reproducible in any language.
- **Change Listeners**: says who owns the stale-update check. In both languages `DynamicConfigService` (`applySnapshot` / `apply_snapshot`) rejects a version that is not greater than the current one, while `ConfigEngine.update_flag` does not compare versions. A strong answer keeps the two layers apart.
- **Correctness Invariants**: names the three evaluation invariants in `APPROACH.md` (override first, stable bucket, failure ends at the default) and has a test for each.
- **Weak signal**: the answer calls a random draw per request a "rollout".

## Quick Probes for the Interviewer
1. A user has no `country` attribute and a rule checks `country == "US"`. A good answer returns the default variant and does not throw (see `PITFALLS.md`, pitfall 4).
2. Two updates arrive out of order. Ask which layer rejects the older one, and how the candidate would test it.
3. A listener blocks for 5 seconds. Ask what that does to the next update (see `PITFALLS.md`, pitfall 2), and where notification should run instead.

## Reading Path
**Beginner**: Start at [CODE-WALKTHROUGH.md](CODE-WALKTHROUGH.md) (v1-basic/v2-extended).  
**Senior**: See [STRONG-ANSWER.md](STRONG-ANSWER.md) for 45-minute pacing and scale.  
**Staff**: Check [PITFALLS.md](PITFALLS.md) and [FOLLOW-UPS.md](FOLLOW-UPS.md) for failure traces and extensions.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
