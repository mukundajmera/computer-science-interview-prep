import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Condition comparing a string attribute from {@link EvaluationContext}.
 *
 * <p>Pre-compiles regex patterns and stores membership lists in a {@link HashSet} so
 * evaluation is O(1) for EQUALS/NOT_EQUALS/IN/NOT_IN and O(n) in attribute length for regex.
 */
public final class StringCondition implements Condition {

    public enum Operator {
        EQUALS,
        NOT_EQUALS,
        IN,
        NOT_IN,
        MATCHES_REGEX
    }

    private final String attributeKey;
    private final Operator operator;
    private final String targetValue;
    private final Set<String> targetValues;
    private final Pattern compiledPattern;

    public StringCondition(String attributeKey, Operator operator, String targetValue) {
        this.attributeKey = Objects.requireNonNull(attributeKey, "Attribute key cannot be null");
        this.operator = Objects.requireNonNull(operator, "Operator cannot be null");
        if (operator == Operator.IN || operator == Operator.NOT_IN) {
            throw new IllegalArgumentException("Use collection constructor for IN / NOT_IN operators");
        }
        this.targetValue = Objects.requireNonNull(targetValue, "Target value cannot be null");
        this.targetValues = Collections.emptySet();
        this.compiledPattern = operator == Operator.MATCHES_REGEX ? Pattern.compile(targetValue) : null;
    }

    public StringCondition(String attributeKey, Operator operator, Collection<String> targetValues) {
        this.attributeKey = Objects.requireNonNull(attributeKey, "Attribute key cannot be null");
        this.operator = Objects.requireNonNull(operator, "Operator cannot be null");
        if (operator != Operator.IN && operator != Operator.NOT_IN) {
            throw new IllegalArgumentException("Collection constructor is only valid for IN / NOT_IN operators");
        }
        Objects.requireNonNull(targetValues, "Target values cannot be null");
        this.targetValue = null;
        this.targetValues = Collections.unmodifiableSet(new HashSet<>(targetValues));
        this.compiledPattern = null;
    }

    @Override
    public boolean isMet(EvaluationContext context) {
        if (context == null) {
            return false;
        }
        String actual = context.getString(attributeKey);
        if (actual == null) {
            return false;
        }
        switch (operator) {
            case EQUALS:
                return actual.equals(targetValue);
            case NOT_EQUALS:
                return !actual.equals(targetValue);
            case IN:
                return targetValues.contains(actual);
            case NOT_IN:
                return !targetValues.contains(actual);
            case MATCHES_REGEX:
                return compiledPattern.matcher(actual).matches();
            default:
                return false;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StringCondition)) {
            return false;
        }
        StringCondition that = (StringCondition) o;
        return Objects.equals(attributeKey, that.attributeKey)
                && operator == that.operator
                && Objects.equals(targetValue, that.targetValue)
                && Objects.equals(targetValues, that.targetValues);
    }

    @Override
    public int hashCode() {
        return Objects.hash(attributeKey, operator, targetValue, targetValues);
    }
}
