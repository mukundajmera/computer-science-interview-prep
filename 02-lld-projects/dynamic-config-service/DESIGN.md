# Design: Dynamic Feature Flag Engine

## Architecture

```mermaid
classDiagram
    class ConfigEngine {
        -Map~String, FeatureFlag~ flags
        -Map~String, List~ConfigListener~~ listeners
        +evaluate(flagKey, context) Variant
        +updateFlag(flag) void
        +registerListener(flagKey, listener) void
    }

    class FeatureFlag {
        -String key
        -Variant defaultVariant
        -List~Rule~ rules
    }

    class Rule {
        -String attribute
        -Operator operator
        -String value
        -Variant result
        -Rollout rollout
        +matches(context) boolean
    }

    class Rollout {
        -List~RolloutBucket~ buckets
        +getVariant(userId, flagKey) Variant
    }

    class UserContext {
        -String userId
        -Map~String, String~ attributes
    }

    class Variant {
        -Object value
    }

    ConfigEngine --> FeatureFlag
    FeatureFlag --> Rule
    Rule --> Rollout
    Rule --> Variant
```

### Components and data flow

`ConfigEngine` stores flags by key and listeners by flag key. `evaluate(flagKey, context)` looks up the flag and calls `FeatureFlag.evaluate`, which checks rules in order and returns the first matching rule's result, or the flag's `defaultVariant` if none match. A rule with a `Rollout` returns the variant for the user's bucket instead of a fixed `result`. `updateFlag` replaces the whole `FeatureFlag` and then notifies the listeners registered for that key.

### Worked rollout numbers

In the v3 Python code (`entities.py`) the bucket is the first 4 bytes of the MD5 digest of `userId:flagKey`, masked to a non-negative number, modulo 100. With buckets of 20 (`on`) and 80 (`off`), bucket 17 gives `on` because 17 is below the running total of 20, and bucket 20 gives `off`. A user whose rule attribute is missing never reaches the rollout: `Rule.matches` returns false when the attribute is `None`, so the default variant is returned.

### Code differences to know

The stale-version check lives in `DynamicConfigService`, not in `ConfigEngine`, in both languages. Java `applySnapshot` (`DynamicConfigService.java` lines 33 to 37) and Python `apply_snapshot` (`dynamic_config_service.py` lines 16 to 22, under an `RLock`) both return false when the new version is not greater than the current one, and both keep a history with a rollback. `ConfigEngine.update_flag` does not compare versions in either language: the Python one (`config_engine.py` lines 12 to 15) just replaces the flag. The v3 Python `ConfigEngine` also takes an `RLock` on reads and calls listeners on the update thread. When asked about stale updates, say which layer owns the check.

### Scaling and trade-offs

Every flag lives in memory, so memory grows with the number and size of rules. `APPROACH.md` names sharding by tenant as the answer. Only `EQUALS` is implemented as an operator in the v3 Python `Rule.matches`; `in` and `matches` are described in the Strategy pattern note above but not in that method.

## Pattern Explanations

1. **Strategy Pattern**: The `Operator` (equals, in, matches) within rules acts as a strategy for evaluating segments.
2. **Observer Pattern**: The engine notifies registered listeners when a `FeatureFlag` is updated.
3. **Immutable Configuration**: Replacing entire `FeatureFlag` objects ensures lock-free evaluations.

## Version-Specific APIs and Exact Fixtures

Version-specific APIs and deterministic fixture inputs/expected outputs are explicitly defined for each version before implementation. Exact testing fixtures are used to guarantee parity across languages for scenarios such as:
- Atomic immutable config snapshots.
- Version rollback and stale updates.
- Missing flags and invalid percentage handling.
- Tenant override precedence.
- Deterministic cross-language rollout evaluation.

No production/security promise is inferred.
