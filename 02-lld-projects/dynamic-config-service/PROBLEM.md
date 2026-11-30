# Problem: Dynamic Feature Flag Engine

> **See also:** [Dynamic Config Feature Flag](../dynamic-config-feature-flag/PROBLEM.md) - this project emphasizes the flag engine angle (multi-variant values, segment targeting, percentage rollouts, change listeners); the sibling frames the same domain as an in-memory service evaluated against a user context.

## Description
Design and implement a dynamic configuration and feature flag engine that can evaluate feature flags based on user attributes, apply percentage-based rollouts, handle change listeners, and provide sensible fallbacks. The system must support multi-variant flags (not just booleans).

## Requirements

1. **Multi-variant Flags**: A flag can evaluate to a boolean, string, or integer value.
2. **Segment Evaluation**: Flags can define targeting rules based on user attributes (e.g., `country == "US"`, `is_beta_user == true`).
3. **Percentage Rollouts**: Flags can have rollout percentages (e.g., 20% of users get variant A, 80% get variant B) which must be consistent per user.
4. **Change Listeners**: Components can register to be notified when a flag configuration changes.
5. **Fallback Defaults**: If evaluation fails or no rule matches, a default value must be returned.

## Use Cases
- A backend service dynamically enabling a new feature for only 10% of users in the "EU" segment.
- A mobile app receiving configuration for theme colors based on subscription tier.
- A server subscribing to configuration updates to re-initialize an internal component without restarting.

## Versioned Implementation Scope

- **v1-basic**: Basic single-variant feature flags with a deterministic explicit hashing algorithm (e.g., MD5 with UTF-8 byte encoding) for basic user percentage rollouts. Atomic immutable config snapshots.
- **v2-extended**: Adds multi-variant flags, attribute-based segment targeting rules, change listeners, and robust fallback handling for missing flags or invalid percentages. Handles stale updates properly.
- **v3-optimized**: Optimizes evaluation performance with compiled rule engines, adds support for version rollback, and explicit tenant override precedence handling.

## Why This Is Hard
- Evaluation is the hottest read path in the company: every feature check, on every request. Any locking or allocation in that path is a production incident waiting to happen.
- Rollouts must be deterministic per user, or users bounce between variants and the experiment data is garbage. Determinism must survive across languages, which rules out language built-in hashes.
- Updates are rare but dangerous: a stale or half-applied config can turn a feature on for the wrong cohort, so concurrency and versioning matter more than update speed.

## Clarifications to Ask First
- Boolean flags only, or multi-variant? (Multi-variant: boolean, string, integer.)
- Must the same user see the same variant on every request, and across Java and Python? (Yes; this forces an explicit digest over UTF-8 bytes.)
- Do overrides beat percentage rules? (Yes: tenant override precedence is explicit in v3.)
- What consistency do listeners need: synchronous notification or eventual? (Eventual is acceptable; do not block the update thread.)

## End-to-End Scenario
1. An operator publishes a flag `new_checkout` with two variants: `on` at 20%, `off` at 80%, plus a targeting rule for `country == "US"`.
2. The engine validates the version, builds an immutable snapshot, and swaps it into the concurrent map atomically; listeners are notified off-thread.
3. A request arrives for user 42 with `country=US`. The rule matches, so the rollout applies: MD5 of the UTF-8 bytes of `42:new_checkout`, masked and taken modulo 100, lands in bucket 17.
4. Bucket 17 falls inside the 20% `on` range, so the engine returns `on`. The same user, in any process or language, always lands in bucket 17.
5. A request arrives with a missing attribute; rule evaluation fails safely and the engine returns the flag's default variant instead of throwing.

## Design Constraints
- No external libraries: the digest comes from the standard library (`MessageDigest` in Java).
- Lock-free reads: evaluation never blocks on an update; immutable snapshots make that structural.
- Deterministic fixtures: rollout tests pin user IDs to expected buckets so hash drift fails loudly.

## Out of Scope
- A management UI or audit workflow for flag authors.
- Reverse indexing ("which flags affect this user?"); evaluation is forward-only by design.
- Cross-node distribution; that is a follow-up extension over Pub/Sub invalidation.

## How to Frame the Answer
Lead with the two invariants, deterministic bucketing and version-checked atomic updates, then show how rules, rollouts, and fallbacks hang off them. The entities are ordinary; the invariants are the design.
