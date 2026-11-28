import java.util.Objects;

/**
 * Condition comparing a numeric attribute from {@link EvaluationContext}.
 *
 * <p>Time Complexity: O(1). Space Complexity: O(1).
 */
public final class NumericCondition implements Condition {

    public enum Operator {
        EQUALS,
        NOT_EQUALS,
        GREATER_THAN,
        GREATER_THAN_OR_EQUAL,
        LESS_THAN,
        LESS_THAN_OR_EQUAL
    }

    private final String attributeKey;
    private final Operator operator;
    private final double targetValue;

    public NumericCondition(String attributeKey, Operator operator, double targetValue) {
        this.attributeKey = Objects.requireNonNull(attributeKey, "Attribute key cannot be null");
        this.operator = Objects.requireNonNull(operator, "Operator cannot be null");
        this.targetValue = targetValue;
    }

    @Override
    public boolean isMet(EvaluationContext context) {
        if (context == null) {
            return false;
        }
        Double actual = context.getNumber(attributeKey);
        if (actual == null) {
            return false;
        }
        int cmp = Double.compare(actual.doubleValue(), targetValue);
        switch (operator) {
            case EQUALS:
                return cmp == 0;
            case NOT_EQUALS:
                return cmp != 0;
            case GREATER_THAN:
                return cmp > 0;
            case GREATER_THAN_OR_EQUAL:
                return cmp >= 0;
            case LESS_THAN:
                return cmp < 0;
            case LESS_THAN_OR_EQUAL:
                return cmp <= 0;
            default:
                return false;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof NumericCondition)) {
            return false;
        }
        NumericCondition that = (NumericCondition) o;
        return Double.compare(that.targetValue, targetValue) == 0
                && Objects.equals(attributeKey, that.attributeKey)
                && operator == that.operator;
    }

    @Override
    public int hashCode() {
        return Objects.hash(attributeKey, operator, targetValue);
    }
}
