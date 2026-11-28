import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Composite logical condition supporting short-circuit AND, OR, and unary NOT.
 *
 * <p>Time Complexity: O(m) in worst case where m is the number of child conditions;
 * short-circuits on the first deciding branch for AND/OR.
 * Space Complexity: O(d) recursion stack where d is tree depth.
 */
public final class LogicalCondition implements Condition {

    public enum LogicalOperator {
        AND,
        OR,
        NOT
    }

    private final LogicalOperator operator;
    private final List<Condition> conditions;

    public LogicalCondition(LogicalOperator operator, List<Condition> conditions) {
        this.operator = Objects.requireNonNull(operator, "Logical operator cannot be null");
        Objects.requireNonNull(conditions, "Conditions list cannot be null");
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("LogicalCondition requires at least one child condition");
        }
        if (operator == LogicalOperator.NOT && conditions.size() != 1) {
            throw new IllegalArgumentException("NOT operator requires exactly one child condition");
        }
        List<Condition> copy = new ArrayList<>(conditions.size());
        for (Condition c : conditions) {
            copy.add(Objects.requireNonNull(c, "Child condition cannot be null"));
        }
        this.conditions = Collections.unmodifiableList(copy);
    }

    public static LogicalCondition and(Condition... conditions) {
        return new LogicalCondition(LogicalOperator.AND, Arrays.asList(conditions));
    }

    public static LogicalCondition or(Condition... conditions) {
        return new LogicalCondition(LogicalOperator.OR, Arrays.asList(conditions));
    }

    public static LogicalCondition not(Condition condition) {
        return new LogicalCondition(LogicalOperator.NOT, Collections.singletonList(condition));
    }

    public LogicalOperator getOperator() {
        return operator;
    }

    public List<Condition> getConditions() {
        return conditions;
    }

    @Override
    public boolean isMet(EvaluationContext context) {
        switch (operator) {
            case AND:
                for (Condition condition : conditions) {
                    if (!condition.isMet(context)) {
                        return false;
                    }
                }
                return true;
            case OR:
                for (Condition condition : conditions) {
                    if (condition.isMet(context)) {
                        return true;
                    }
                }
                return false;
            case NOT:
                return !conditions.get(0).isMet(context);
            default:
                return false;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LogicalCondition)) {
            return false;
        }
        LogicalCondition that = (LogicalCondition) o;
        return operator == that.operator && Objects.equals(conditions, that.conditions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(operator, conditions);
    }
}
