# Strong Answer: Dynamic Feature Flag Engine

This guide provides a structured 45-minute verbal pacing target for presenting a comprehensive design of a Dynamic Feature Flag Engine.

## 1. Requirements & Problem Scoping (5 mins)
**Say:** "To build an effective dynamic config service, the core requirement is to evaluate flags deterministically for users without impacting latency. We need multi-variant support, segment targeting via user attributes, percentage rollouts, and change listeners for real-time updates. The engine must be robust and provide sensible fallbacks when evaluation fails."

## 2. Entity Modeling & Data Structure Rationale (10 mins)
**Say:** "The core entities include `ConfigEngine`, `FeatureFlag`, `Rule`, `Rollout`, and `UserContext`. I will use a `ConcurrentHashMap` for storing `FeatureFlag` objects to support high-throughput lock-free reads while allowing thread-safe updates. `FeatureFlag` and `Rule` objects will be immutable. When an update occurs, the engine replaces the entire `FeatureFlag` instance atomically."

## 3. Concurrency Defense & State Synchronization (10 mins)
**Say:** "Concurrency defense is critical here. Reads happen constantly and must not be blocked by updates. By using a `ConcurrentHashMap` and immutable configuration objects, we prevent read-write contention. For state synchronization, particularly when listeners are involved, we use a thread-safe observer pattern. When a flag updates, listeners are notified asynchronously or in a separate thread pool to prevent blocking the update thread. This avoids scenarios where a slow listener halts configuration propagation."

## 4. Rollout Logic & Hashing (10 mins)
**Say:** "For percentage rollouts, we must guarantee determinism. If we use a random number generator, users will bounce between variants across requests, causing a poor experience. Instead, I will hash a combination of the `userId` and `flagKey` using an explicit digest with fixed byte encoding: MD5 over the UTF-8 bytes of `userId:flagKey`, masked to a non-negative integer and taken modulo 100 to get a consistent bucket from 0 to 99. This bucket determines which variant the user receives according to the configured rollout percentages. I avoid language built-in hashes like `String.hashCode` because the cohort must be identical in Java and Python."

*(Correction applied while deepening this file: it previously said MurmurHash3 here. The project's APPROACH.md, PROBLEM.md version scope, and the v3 code all specify an explicit digest with fixed byte encoding, implemented as MD5 over UTF-8 bytes of `userId:flagKey`; this section now matches them.)*

## 5. Scaling Limits & Indexing Trade-offs (5 mins)
**Say:** "At scale, storing configurations in memory is highly efficient, but the memory footprint could grow if there are tens of thousands of complex rules. The primary limit is RAM. Indexing trade-offs come into play if we want to reverse-query 'which flags affect this user?'. Typically, flag evaluation is forward-only (give me the value for this flag given this user context). If we needed reverse lookups, we'd need inverted indices mapping attributes to flags, which significantly increases memory and update complexity. In a distributed environment, synchronizing this state across nodes typically involves a system like etcd or Redis Pub/Sub to invalidate local caches."

## 6. Failure Handling & Production Trade-offs (5 mins)
**Say:** "Failure handling relies heavily on defaults. If a user context is missing an attribute required by a rule, the rule evaluation safely fails, and the engine falls back to the flag's default variant. A key production trade-off is eventual consistency versus strict consistency across nodes. For feature flags, eventual consistency (milliseconds to seconds delay) is almost always acceptable and allows us to prioritize low latency and high availability over strong consensus for every read."

## Facts to Have on Call
- Evaluation precedence: tenant override first, then targeting rules top-to-bottom, then rollout buckets, then the default variant.
- The bucket formula: MD5 of the UTF-8 bytes of `userId:flagKey`, masked non-negative, modulo 100; stable per user and flag in every language.
- Updates compare versions and swap immutable snapshots atomically; a stale writer loses.
- Listeners are notified off the update thread so a slow listener cannot block propagation.
- The v3 scope adds compiled rule evaluation, version rollback, and explicit tenant override precedence.

## Failure Mode to Volunteer
A stale config writer clobbering a newer one: two admins edit the same flag, the slower write lands last, and the newer rollout silently reverts. The fix is the version check on update; the stale write is rejected, not applied.

## Trade-Offs to Defend
| Choice | Cost accepted | Defense |
| --- | --- | --- |
| Forward-only evaluation | No "which flags affect this user" query | The inverted index's write and memory cost buys a query the hot path never needs. |
| Eventual consistency across nodes | A flag can be stale for seconds | Flags tolerate it; strong consensus would tax every read for a rare write. |
| Default variant on any failure | A misconfigured flag degrades silently | Failing closed to the default beats throwing into a caller's request path. |

## What Not to Claim
- No strong cross-node consistency; the design is local snapshots plus invalidation.
- No reverse indexing; it is a named extension with a real cost.
- No language built-in hashing; the cohort contract requires the explicit digest.

## Questions to Expect and One-Line Answers
- *Why not `String.hashCode`?* "It differs across runtimes and versions; the cohort must be identical in Java and Python, so the digest is explicit."
- *Why immutable snapshots?* "Reads never lock and never see a half-updated flag; the swap is one atomic reference write."
- *Why notify listeners off-thread?* "A listener's slowness is its own problem; it must never become the update path's problem."
- *What breaks first at scale?* "RAM, from rule count; the answer is sharding configs by tenant, not cleverer evaluation."

## Diagram to Sketch
A request enters `ConfigEngine.evaluate(context, flagKey)`. Inside: a precedence ladder, tenant override, rules, rollout, default. Beside it, the update path: validate version, build snapshot, atomic swap, async listener fan-out. The two paths meet only at the immutable reference.

## Closing Line
"A flag engine lives or dies on two invariants: the same user always gets the same bucket, and a stale write never wins. Everything else is ergonomics."
