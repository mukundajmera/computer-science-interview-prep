# Approach: Dynamic Feature Flag Engine

## Overview

The Dynamic Configuration Service evaluates feature flags efficiently and safely, using rules, segments, and deterministic hashing for rollouts.

### Core Entities

- **UserContext**: The attributes identifying the user (ID, attributes map).
- **FeatureFlag**: Contains the flag's rules, variants, rollout configurations, and fallback values.
- **Rule**: A condition that evaluates a UserContext (e.g., equality, in-list).
- **ConfigEngine**: The primary entry point for evaluating flags and managing configurations.
- **ConfigObserver/Listener**: Interface for clients to listen to updates to a flag.

### Evaluation Logic

1. **Rule Evaluation**: We evaluate targeting rules top-to-bottom. The first rule to match applies.
2. **Rollout Logic**: If a rule specifies a rollout, we hash the `UserId + FlagKey` using a deterministic cross-language hash with fixed byte encoding (e.g., MD5 of UTF-8 encoded string) to get a deterministic integer (0-100). We then map this integer to a variant based on configured percentages. No built-in randomized hash is allowed to ensure same tenant/user rollout cohort in both Java and Python languages.
3. **Fallback**: If no rules match or there is an error (e.g., missing flag, invalid percentage), the engine returns the default variant.

### Concurrency and Updates

- Updates to flags must be thread-safe.
- We use **atomic immutable config snapshots** to ensure safe concurrent evaluations without unnecessary blocking. Version rollbacks and stale updates must be explicitly handled by comparing versions on update.
- Tenant override precedence takes priority over normal percentage rules.

## Key Decisions and Why
| Decision | Alternative rejected | Why |
| --- | --- | --- |
| First-match-wins rule order | Priority scores per rule | Order is visible and editable; scores invite ties and hidden precedence bugs. |
| Deterministic MD5 bucket per user+flag | Random draw per request | A random draw bounces users between variants across requests; the bucket must be stable. |
| Immutable snapshots, atomic swap | In-place mutation with locks | Reads stay lock-free and never observe a half-updated flag. |
| Version comparison on update | Last-write-wins | A stale writer must not clobber a newer config; the version check rejects it. |
| Tenant overrides evaluated first | Overrides as just another rule | Overrides are an operational escape hatch; burying them in rule order hides their precedence. |

## Step-by-Step Plan
1. Model `UserContext`, `Variant`, `RolloutBucket`, and `Rollout` as immutable objects; the v3 code keeps them together in `Entities.java`.
2. Implement the deterministic hash: MD5 over the UTF-8 bytes of `userId:flagKey`, mask to non-negative, modulo 100 into a bucket.
3. Evaluate in precedence order: tenant override, then targeting rules top-to-bottom, then rollout buckets, then the default variant.
4. Store flags in a concurrent map of immutable snapshots; updates validate the version, build a new snapshot, and swap the reference.
5. Notify registered listeners after a swap, off the update thread so a slow listener cannot block propagation.
6. Cover the failure paths with fixtures: missing flag, invalid percentages, stale version, missing attribute.

## Risks and Mitigations
- **Hash skew**: an uneven hash concentrates users in some buckets; a cryptographic digest like MD5 distributes evenly enough for rollout purposes.
- **Stale writers**: two concurrent updates can interleave; the version check plus atomic swap makes exactly one of them win.
- **Listener failures**: a throwing listener must not break the update; wrap notifications and isolate them from the evaluation path.
- **Memory growth**: tens of thousands of complex rules grow RAM; that is the scaling limit to name, with sharding by tenant as the answer.

## Evaluation Order Invariants
- A tenant override always beats percentage rules, no matter the rollout configuration.
- A user in bucket N for a flag is in bucket N forever, in every language and process.
- Any evaluation failure ends at the default variant, never at an exception escaping to the caller.
