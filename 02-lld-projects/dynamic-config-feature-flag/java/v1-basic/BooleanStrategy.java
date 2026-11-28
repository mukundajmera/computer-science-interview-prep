import java.util.Objects;

/**
 * Simple ON/OFF boolean evaluation strategy.
 *
 * <p>Time Complexity: O(1). Space Complexity: O(1).
 */
public final class BooleanStrategy implements EvaluationStrategy {

    private final boolean enabled;

    public BooleanStrategy(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public Boolean evaluate(EvaluationContext context) {
        return Boolean.valueOf(enabled);
    }

    @Override
    public String getStrategyName() {
        return "BOOLEAN";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BooleanStrategy)) {
            return false;
        }
        BooleanStrategy that = (BooleanStrategy) o;
        return enabled == that.enabled;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled);
    }

    @Override
    public String toString() {
        return "BooleanStrategy{enabled=" + enabled + "}";
    }
}
