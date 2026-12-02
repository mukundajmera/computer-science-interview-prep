import java.util.Objects;

/**
 * Immutable feature flag configuration record stored in {@link ConfigurationStore}.
 *
 * <p>Because instances are immutable, updating a flag replaces its reference atomically
 * without locking concurrent readers.
 */
public final class FeatureFlag {

    private final String key;
    private final EvaluationStrategy strategy;
    private final long version;
    private final long updatedAtMillis;

    public FeatureFlag(String key, EvaluationStrategy strategy, long version, long updatedAtMillis) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("Flag key must be non-empty");
        }
        this.key = key;
        this.strategy = Objects.requireNonNull(strategy, "EvaluationStrategy cannot be null");
        this.version = version;
        this.updatedAtMillis = updatedAtMillis;
    }

    public String getKey() {
        return key;
    }

    public EvaluationStrategy getStrategy() {
        return strategy;
    }

    public long getVersion() {
        return version;
    }

    public long getUpdatedAtMillis() {
        return updatedAtMillis;
    }

    /**
     * Returns {@code true} if both flags share the same key and equal evaluation strategy.
     */
    public boolean hasSameConfiguration(FeatureFlag other) {
        if (other == null) {
            return false;
        }
        return Objects.equals(key, other.key) && Objects.equals(strategy, other.strategy);
    }

    @Override
    public String toString() {
        return "FeatureFlag{key='" + key + "', strategy=" + strategy.getStrategyName()
                + ", version=" + version + ", updatedAtMillis=" + updatedAtMillis + "}";
    }
}
