import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Feature-flag evaluation telemetry and lifecycle metadata (v2, FOLLOW-UPS.md #3).
 *
 * <p>Wraps a v1 {@link FeatureFlagManager} by composition and records per-flag
 * evaluation counters (enabled / disabled / default-fallback / last evaluated) so
 * operators can find stale flags (always on or always off across enough evaluations)
 * and expired flags (lifecycle metadata past their expiresAt timestamp).
 *
 * <p>Cross-language: identical counters and stale/expired definitions as the Python
 * v2-extended InstrumentedFeatureFlagManager.
 */
public final class InstrumentedFeatureFlagManager {

    /** Immutable per-flag evaluation counters. */
    public static final class FlagEvaluationStats {
        private final String flagKey;
        private final long evaluations;
        private final long enabledCount;
        private final long disabledCount;
        private final long defaultCount;
        private final Long lastEvaluatedMillis;

        private FlagEvaluationStats(String flagKey, long evaluations, long enabledCount,
                                    long disabledCount, long defaultCount,
                                    Long lastEvaluatedMillis) {
            this.flagKey = flagKey;
            this.evaluations = evaluations;
            this.enabledCount = enabledCount;
            this.disabledCount = disabledCount;
            this.defaultCount = defaultCount;
            this.lastEvaluatedMillis = lastEvaluatedMillis;
        }

        public String getFlagKey() { return flagKey; }
        public long getEvaluations() { return evaluations; }
        public long getEnabledCount() { return enabledCount; }
        public long getDisabledCount() { return disabledCount; }
        public long getDefaultCount() { return defaultCount; }
        /** Last evaluation timestamp in epoch millis, or {@code null} when never evaluated. */
        public Long getLastEvaluatedMillis() { return lastEvaluatedMillis; }
    }

    /** Lifecycle metadata for a flag. */
    public static final class FlagMetadata {
        private final String flagKey;
        private final String owner;
        private final Long expiresAtMillis;

        private FlagMetadata(String flagKey, String owner, Long expiresAtMillis) {
            this.flagKey = flagKey;
            this.owner = owner;
            this.expiresAtMillis = expiresAtMillis;
        }

        public String getFlagKey() { return flagKey; }
        public String getOwner() { return owner; }
        /** Expiry timestamp in epoch millis, or {@code null} when the flag never expires. */
        public Long getExpiresAtMillis() { return expiresAtMillis; }
    }

    private final FeatureFlagManager manager;
    private final Clock clock;
    private final Object lock = new Object();
    // [evaluations, enabled, disabled, defaults]
    private final Map<String, long[]> stats = new HashMap<>();
    private final Map<String, Long> lastEvaluated = new HashMap<>();
    private final Map<String, FlagMetadata> metadata = new HashMap<>();

    /** Wraps the shared v1 singleton (v1's manager is a singleton by design). */
    public InstrumentedFeatureFlagManager() {
        this(FeatureFlagManager.getInstance(), Clock.systemUTC());
    }

    public InstrumentedFeatureFlagManager(FeatureFlagManager manager, Clock clock) {
        this.manager = Objects.requireNonNull(manager, "manager cannot be null");
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
    }

    /**
     * Evaluates with the v1 manager's semantics and records the outcome.
     * The strategy is consulted directly (round-1 review fix): a flag
     * that EXISTS but whose strategy returns null (e.g. an anonymous
     * user on a percentage rollout) is a DEFAULT fallback, not an
     * enabled/disabled outcome - otherwise the stale-flag report
     * misclassifies it as always-on/always-off.
     */
    public boolean evaluate(String flagKey, EvaluationContext context, boolean defaultValue) {
        FeatureFlag flag = (flagKey == null) ? null : manager.getFlag(flagKey);
        boolean fellBack = true;
        boolean result = defaultValue;
        if (flag != null) {
            Boolean outcome;
            try {
                outcome = flag.getStrategy().evaluate(context);
            } catch (RuntimeException e) {
                outcome = null;
            }
            if (outcome != null) {
                fellBack = false;
                result = outcome;
            }
        }
        String key = (flagKey == null) ? "" : flagKey;
        synchronized (lock) {
            long[] counters = stats.computeIfAbsent(key, k -> new long[4]);
            counters[0]++;
            if (fellBack) {
                counters[3]++;
            } else if (result) {
                counters[1]++;
            } else {
                counters[2]++;
            }
            lastEvaluated.put(key, clock.millis());
        }
        return result;
    }

    /** A snapshot of the recorded counters for flagKey. */
    public FlagEvaluationStats stats(String flagKey) {
        synchronized (lock) {
            long[] counters = stats.getOrDefault(flagKey, new long[4]);
            return new FlagEvaluationStats(flagKey, counters[0], counters[1], counters[2],
                    counters[3], lastEvaluated.get(flagKey));
        }
    }

    /**
     * Flag keys at/above minEvaluations that always resolved the same way (all
     * enabled or all disabled, no default fallbacks), sorted.
     */
    public List<String> staleFlags(long minEvaluations) {
        if (minEvaluations < 1) {
            throw new IllegalArgumentException("minEvaluations must be at least 1");
        }
        List<String> stale = new ArrayList<>();
        synchronized (lock) {
            for (Map.Entry<String, long[]> entry : stats.entrySet()) {
                long[] c = entry.getValue();
                if (c[0] < minEvaluations || c[3] > 0) {
                    continue;
                }
                if (c[1] == c[0] || c[2] == c[0]) {
                    stale.add(entry.getKey());
                }
            }
        }
        Collections.sort(stale);
        return stale;
    }

    /** Attaches lifecycle metadata (owner, optional expiry) to a flag. */
    public void setMetadata(String flagKey, String owner, Long expiresAtMillis) {
        if (flagKey == null || flagKey.isBlank()) {
            throw new IllegalArgumentException("flagKey must be non-empty");
        }
        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException("owner must be non-empty");
        }
        synchronized (lock) {
            metadata.put(flagKey, new FlagMetadata(flagKey, owner, expiresAtMillis));
        }
    }

    /** The lifecycle metadata for flagKey, or {@code null} when none was set. */
    public FlagMetadata metadata(String flagKey) {
        synchronized (lock) {
            return metadata.get(flagKey);
        }
    }

    /** Flag keys whose expiry timestamp is set and not in the future, sorted. */
    public List<String> expiredFlags() {
        return expiredFlags(clock.millis());
    }

    /** Flag keys whose expiry timestamp is set and not after nowMillis, sorted. */
    public List<String> expiredFlags(long nowMillis) {
        List<String> expired = new ArrayList<>();
        synchronized (lock) {
            for (Map.Entry<String, FlagMetadata> entry : metadata.entrySet()) {
                Long expiresAt = entry.getValue().getExpiresAtMillis();
                if (expiresAt != null && expiresAt <= nowMillis) {
                    expired.add(entry.getKey());
                }
            }
        }
        Collections.sort(expired);
        return expired;
    }

    // Delegated manager surface (composition, not inheritance).
    public FeatureFlag updateFlag(String flagKey, EvaluationStrategy strategy) {
        return manager.updateFlag(flagKey, strategy);
    }

    public void subscribe(String flagKey, FlagObserver observer) {
        manager.subscribe(flagKey, observer);
    }

    public void unsubscribe(String flagKey, FlagObserver observer) {
        manager.unsubscribe(flagKey, observer);
    }

    public FeatureFlag getFlag(String flagKey) {
        return manager.getFlag(flagKey);
    }

    /** The wrapped v1 manager. */
    public FeatureFlagManager getManager() {
        return manager;
    }
}
