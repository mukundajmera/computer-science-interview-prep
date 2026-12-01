import java.time.Clock;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe in-memory store holding immutable {@link FeatureFlag} definitions.
 *
 * <p>Reads are lock-free via {@link ConcurrentHashMap#get(Object)}. Updates atomically
 * replace the immutable {@link FeatureFlag} reference per key using {@code compute} and
 * stamp timestamps from an injectable {@link Clock}.
 *
 * <p>Time Complexity: O(1) average for get, put, and remove.
 * Space Complexity: O(f) where f is the number of stored flags.
 */
public final class ConfigurationStore {

    private final ConcurrentHashMap<String, FeatureFlag> flags = new ConcurrentHashMap<>();
    private volatile Clock clock;

    public ConfigurationStore() {
        this(Clock.systemUTC());
    }

    public ConfigurationStore(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    public void setClock(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null");
    }

    public Clock getClock() {
        return clock;
    }

    public FeatureFlag getFlag(String flagKey) {
        if (flagKey == null) {
            return null;
        }
        return flags.get(flagKey);
    }

    public boolean containsFlag(String flagKey) {
        return flagKey != null && flags.containsKey(flagKey);
    }

    public Set<String> getAllFlagKeys() {
        return Collections.unmodifiableSet(flags.keySet());
    }

    public int size() {
        return flags.size();
    }

    /**
     * Atomically inserts or replaces a flag configuration.
     *
     * <p>If an identical strategy is already stored for {@code flagKey}, the existing
     * record is retained unchanged and {@link UpdateResult#isChanged()} is {@code false}.
     *
     * @param flagKey  unique flag key
     * @param strategy immutable evaluation strategy
     * @return result describing previous state, current state, and whether state changed
     */
    public UpdateResult putFlag(String flagKey, EvaluationStrategy strategy) {
        if (flagKey == null || flagKey.trim().isEmpty()) {
            throw new IllegalArgumentException("Flag key must be non-empty");
        }
        Objects.requireNonNull(strategy, "EvaluationStrategy cannot be null");

        AtomicReference<UpdateResult> outcome = new AtomicReference<>();
        flags.compute(flagKey, (key, existing) -> {
            if (existing != null && Objects.equals(existing.getStrategy(), strategy)) {
                outcome.set(new UpdateResult(existing, existing, false));
                return existing;
            }
            long nextVersion = existing == null ? 1L : existing.getVersion() + 1L;
            long nowMillis = clock.millis();
            FeatureFlag updated = new FeatureFlag(key, strategy, nextVersion, nowMillis);
            outcome.set(new UpdateResult(existing, updated, true));
            return updated;
        });
        return outcome.get();
    }

    public FeatureFlag removeFlag(String flagKey) {
        return flagKey == null ? null : flags.remove(flagKey);
    }

    public void clear() {
        flags.clear();
    }

    /**
     * Value object summarizing a single atomic flag update in {@link ConfigurationStore}.
     */
    public static final class UpdateResult {
        private final FeatureFlag previousFlag;
        private final FeatureFlag currentFlag;
        private final boolean changed;

        public UpdateResult(FeatureFlag previousFlag, FeatureFlag currentFlag, boolean changed) {
            this.previousFlag = previousFlag;
            this.currentFlag = currentFlag;
            this.changed = changed;
        }

        public FeatureFlag getPreviousFlag() {
            return previousFlag;
        }

        public FeatureFlag getCurrentFlag() {
            return currentFlag;
        }

        public boolean isChanged() {
            return changed;
        }
    }
}
