# Code Walkthrough

This walkthrough maps [`DESIGN.md`](./DESIGN.md) to the `v1-basic` implementations in [`java/v1-basic/`](./java/v1-basic/) and [`python/v1-basic/`](./python/v1-basic/), traces a flag evaluation end to end, and summarizes complexity, verification commands, and planned `v2` / `v3` extensions.

## How This Project Differs from `dynamic-config-service`

This repository contains two distinct configuration-oriented LLD exercises:

- **`dynamic-config-feature-flag` (this project):** Models a boolean feature-flag evaluation service structured around four explicit patterns from [`PROBLEM.md`](./PROBLEM.md) and [`DESIGN.md`](./DESIGN.md) — Singleton + Facade (`FeatureFlagManager`), Strategy (`EvaluationStrategy` with four concrete implementations), Composite Rule Engine (`RuleEngine` + `Condition` tree with `AND`, `OR`, `NOT`), and Observer (`FlagObserver`). Percentage rollouts use SHA-256 over `flagKey + ":" + userId` (first 4 bytes read as an unsigned big-endian 32-bit integer modulo 100), and flag timestamps come from an injectable clock.
- **[`dynamic-config-service`](../dynamic-config-service/PROBLEM.md):** Models a multi-variant configuration engine (`ConfigEngine`, `Variant`, `ConfigSnapshot`, `Rollout`) returning arbitrary typed values (boolean, string, integer), using MD5 hashing in `v1-basic` and emphasizing immutable configuration snapshots, version rollback, and tenant override precedence.

## Class-by-Class Mapping from `DESIGN.md`

| Design Component | Java (`java/v1-basic/`) | Python (`python/v1-basic/`) | Responsibility & Key Choices |
|---|---|---|---|
| `FeatureFlagManager` | `FeatureFlagManager.java` | `feature_flag_manager.py` | Thread-safe Singleton facade (`getInstance`/`get_instance`, `resetInstance`/`reset_instance` for test isolation). Exposes `evaluate`, `updateFlag`/`update_flag`, `subscribe`, `unsubscribe`, and injectable clock support. |
| `EvaluationContext` | `EvaluationContext.java` | `evaluation_context.py` | Immutable DTO holding `userId` and defensive copy of key-value attributes with typed accessors (`getString`, `getNumber`, `getBoolean`). Excludes booleans from numeric checks in Python. |
| `EvaluationStrategy` | `EvaluationStrategy.java`, `BooleanStrategy.java`, `AllowlistStrategy.java`, `PercentageRolloutStrategy.java`, `RuleBasedStrategy.java` | `evaluation_strategy.py` | Immutable strategies returning a boolean when evaluation succeeds or `null`/`None` when required context (such as `userId`) is absent so the manager falls back to the caller's `defaultValue`. |
| `RuleEngine` & `Condition` | `RuleEngine.java`, `Condition.java`, `StringCondition.java`, `NumericCondition.java`, `LogicalCondition.java` | `rule_engine.py` | Composite condition tree (`StringCondition`, `NumericCondition`, short-circuit `LogicalCondition` for `AND`/`OR`/`NOT`) evaluated by a stateless `RuleEngine`. Pre-compiles regexes and uses sets for `IN`/`NOT_IN`. |
| `ConfigurationStore` & `FeatureFlag` | `ConfigurationStore.java`, `FeatureFlag.java` | `configuration_store.py` | Immutable `FeatureFlag` records (`key`, `strategy`, monotonic `version`, `updatedAtMillis`) stored in `ConcurrentHashMap` (Java) or a lock-guarded write / lock-free read `dict` (Python). Swapping immutable references keeps reads lock-free. |
| `FlagObserver` | `FlagObserver.java` | `flag_observer.py` | Listener notified only when a flag is created or replaced with a different strategy. Uses `CopyOnWriteArrayList` (Java) and snapshot tuple iteration (Python) to avoid concurrent modification errors during dispatch. |
| Demo Entry Point | `FeatureFlagDemo.java` | `demo.py` | Exercises all four strategies, dynamic update + observer notification, and unknown-flag fallback using a fixed clock. |

## Worked Request Trace

Consider a caller evaluating `smart-feed` with default `false` for context `{userId: "alice@example.com", country: "UK", appVersion: 2.0, tier: "pro"}`, where `smart-feed` is configured with:

`((country == "US" OR country IN ["CA", "UK"]) AND appVersion >= 2.0) AND NOT(tier == "blocked")`

1. **Manager lookup:** `FeatureFlagManager.evaluate("smart-feed", context, false)` performs a lock-free `store.getFlag("smart-feed")` lookup in `ConfigurationStore` (`O(1)`).
2. **Strategy dispatch:** The immutable `FeatureFlag` holds a `RuleBasedStrategy`, so the manager invokes `strategy.evaluate(context)` without holding any lock.
3. **Composite rule evaluation:** `RuleEngine.evaluate(rootCondition, context)` traverses the top-level `AND` node:
   - Child 1 (`OR`): `country == "US"` evaluates to `false`; `country IN {"CA", "UK"}` evaluates to `true` via `O(1)` set lookup and short-circuits the `OR` to `true`.
   - Child 2 (`NumericCondition`): `appVersion` (`2.0`) `>= 2.0` evaluates to `true`.
   - Child 3 (`NOT`): inner `tier == "blocked"` evaluates to `false`, so `NOT` returns `true`.
4. **Result return:** All `AND` children are `true`, so `RuleBasedStrategy` returns `true` to `FeatureFlagManager`, which returns `true` to the caller. If `smart-feed` were absent or `context` were `null`, `FeatureFlagManager` would return the caller's `defaultValue` (`false`) instead of throwing.

### Cross-Language Percentage Bucketing Trace

For `PercentageRolloutStrategy`, both languages compute the exact same bucket in `[0, 99]`:

```text
digest = SHA-256(UTF-8(flagKey + ":" + userId))
bucket = uint32_big_endian(digest[0..3]) % 100
enabled = (bucket < rolloutPercentage)
```

Verified cross-language test vectors asserted in both suites:

| `flagKey` | `userId` | Expected Bucket | Enabled at 30% |
|---|---|---|---|
| `new-checkout` | `user-1` | `83` | `false` |
| `new-checkout` | `user-42` | `0` | `true` |
| `dark-mode` | `alice@example.com` | `29` | `true` |
| `search-v2` | `user-999` | `60` | `false` |

## Complexity Summary

Let `f` be the number of stored flags, `u` be the size of an allowlist, `n` be the number of nodes in a rule tree of depth `d`, `s` be total observer subscriptions, and `o` be observers registered for a single flag.

| Operation | Time Complexity | Space Complexity | Notes |
|---|---|---|---|
| `evaluate` (`BooleanStrategy`) | `O(1)` | `O(1)` | Lock-free map lookup + field read |
| `evaluate` (`AllowlistStrategy`) | `O(1)` average | `O(1)` per call (`O(u)` stored) | Unmodifiable hash set membership |
| `evaluate` (`PercentageRolloutStrategy`) | `O(L)` (`L = len(flagKey) + len(userId)`) | `O(1)` | Single SHA-256 digest of short key string |
| `evaluate` (`RuleBasedStrategy`) | `O(n)` worst case | `O(d)` stack | Short-circuits `AND`/`OR`; regex is `O(len(attr))` |
| `updateFlag` | `O(1 + o)` | `O(1)` per new immutable flag | Atomic key update + observer broadcast |
| `ConfigurationStore` memory | — | `O(f + s)` | Immutable flag entries + observer lists |

## Running the Demo and Tests

Run all commands from the repository root.

### Java (11+)

```bash
mkdir -p /tmp/dynamic-config-feature-flag-j /tmp/dynamic-config-feature-flag-jt
javac -d /tmp/dynamic-config-feature-flag-j 02-lld-projects/dynamic-config-feature-flag/java/v1-basic/*.java
java -cp /tmp/dynamic-config-feature-flag-j FeatureFlagDemo

# Run JUnit 5 tests (requires junit-platform-console-standalone.jar)
javac -cp /path/to/junit-platform-console-standalone.jar:/tmp/dynamic-config-feature-flag-j \
  -d /tmp/dynamic-config-feature-flag-jt \
  02-lld-projects/dynamic-config-feature-flag/java/tests/*.java
java -jar /path/to/junit-platform-console-standalone.jar \
  --class-path /tmp/dynamic-config-feature-flag-j:/tmp/dynamic-config-feature-flag-jt \
  --scan-class-path
```

### Python (3.8+)

```bash
python3 02-lld-projects/dynamic-config-feature-flag/python/v1-basic/demo.py
python3 -m unittest discover 02-lld-projects/dynamic-config-feature-flag/python/tests -v
python3 -m pytest -q -p no:cacheprovider 02-lld-projects/dynamic-config-feature-flag/python/tests
```

## Planned `v2-extended` and `v3-optimized` Additions

- **`v2-extended`:** Multi-rule prioritized targeting chains (ordered allowlist -> rule segments -> percentage fallback per flag), flag metadata (`owner`, `expirationAt`, audit log of version history), semantic-version comparator (`SemVerCondition` for rules like `appVersion >= "2.0.0"`), and sticky anonymous-to-authenticated identifier fallback (`userId` -> `deviceId`).
- **`v3-optimized`:** Asynchronous non-blocking observer dispatch so slow listeners cannot stall control-plane updates, evaluation telemetry counters for stale-flag detection, snapshot export/import for local file bootstrap fallback, and read-side caching/compiled predicates for high-QPS rule trees.

## `v3-optimized`: Lock-Free Snapshot Reads with a Versioned Watch List

The v3 track (`java/v3-optimized/SnapshotFlagStore.java`, `python/v3-optimized/snapshot_store.py`) replaces per-read locking with copy-on-write snapshots:

- **Lock-free reads.** `snapshot()` is one atomic reference load (the GIL makes the equivalent assignment atomic in Python) that returns an immutable `FlagSet`. Readers evaluate against that point-in-time view; a writer can never block or tear a read, and an in-flight read never sees a half-applied update.
- **Copy-on-write writes.** A writer takes a single writer lock, copies the flag map, applies the change, and publishes a brand-new `FlagSet` with the next version. Old snapshots stay valid for readers still holding them.
- **Versioned watch list.** Every write appends a `FlagChange` carrying the version it produced. Watchers register with a watermark and `poll` for changes above it; the watermark advances on each poll. A slow or disconnected watcher misses nothing - it catches up from its own version instead of stalling the control plane.

Compared with v1's `ConfigurationStore` (lock around every operation) and v2's sync loop, v3 moves all coordination cost to the rare write path, which is the right trade for read-heavy flag evaluation.
